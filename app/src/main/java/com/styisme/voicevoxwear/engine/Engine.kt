package com.styisme.voicevoxwear.engine

import android.content.Context
import android.util.Log
import android.util.LruCache
import jp.hiroshiba.voicevoxcore.AccelerationMode
import jp.hiroshiba.voicevoxcore.StyleType
import jp.hiroshiba.voicevoxcore.blocking.Onnxruntime
import jp.hiroshiba.voicevoxcore.blocking.OpenJtalk
import jp.hiroshiba.voicevoxcore.blocking.Synthesizer
import jp.hiroshiba.voicevoxcore.blocking.VoiceModelFile
import com.styisme.voicevoxwear.zh.ZhJa
import java.io.File

/**
 * VOICEVOX CORE 的进程内单例。手机版里有缓存、有多音源热插拔、有加速模式切换，
 * 手表上这些都不需要：一次初始化，之后只做「文本 → WAV」。
 *
 * 三件事在这里收口：
 * 1. 资产解包（Installer）与 ONNX Runtime 的 dlopen 路径；
 * 2. .vvm 音源的装载/卸载与 style 列表（只剔掉唱歌要用的三种 style，其余全部展示）；
 * 3. 合成参数的落点（语速/音调/抑扬）。
 */
object Engine {

    private const val TAG = "VoicevoxWear"

    data class Style(
        val styleId: Int,
        val character: String,
        val name: String,
        val model: File,
        val builtin: Boolean,
    ) {
        val label: String get() = "$character・$name"
    }

    private val lock = Any()

    @Volatile private var synthesizer: Synthesizer? = null
    @Volatile private var openJtalk: OpenJtalk? = null
    @Volatile private var lowPower = false
    @Volatile private var sampleRate = 24000
    @Volatile private var lastWav: ByteArray? = null

    /** 缓存上限：8MB 大约能放十几句短句。 */
    private const val CACHE_BYTES = 8 * 1024 * 1024

    /**
     * 合成结果缓存：同一句话、同一组参数直接复用。
     * 手表 CPU 弱，一句 20 字的合成要一两秒，重复朗读（通知、TTS 例句）命中率不低。
     */
    private val cache = object : LruCache<String, ByteArray>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }
    @Volatile private var modelDir: File? = null
    @Volatile private var installed: List<Style> = emptyList()
    @Volatile private var builtinNames: Set<String> = emptySet()

    fun isReady(): Boolean = synthesizer != null

    fun styles(): List<Style> = installed

    /**
     * 界面上要显示的 style = 已装载的全部 style。
     *
     * 内置的 0.vvm 里除了 ずんだもん 还躺着 四国めたん / 春日部つむぎ / 雨晴はう，
     * 它们跟俊达萌共用同一套模型权重（同一个 ras.bin），删文件省不了体积，
     * 所以干脆全放出来给用户选：内置的 10 条 + 联网下载音源的所有 style。
     */
    fun visibleStyles(): List<Style> = installed

    const val ZUNDAMON = "ずんだもん"

    fun modelsDir(): File? = modelDir

    fun builtinModelNames(): Set<String> = builtinNames

    /**
     * 阻塞初始化，必须在后台线程调用。已经就绪时直接返回。
     *
     * @param onProgress 文本 + 0..100 进度，直接拿来刷 UI
     */
    fun ensure(context: Context, onProgress: (String, Int) -> Unit = { _, _ -> }) {
        if (isReady()) return
        synchronized(lock) {
            if (isReady()) return

            val paths = Installer.ensureInstalled(context, onProgress)
            builtinNames = Installer.builtinModelNames()
            modelDir = paths.modelDir

            // OpenJtalk.useUserDict() 在 Android 上要写临时目录，先给个可写路径
            runCatching { android.system.Os.setenv("TMPDIR", context.cacheDir.absolutePath, true) }

            onProgress("载入 ONNX Runtime", 74)
            val ort = loadOnnxruntime(context)

            onProgress("载入词典", 80)
            val openJtalk = OpenJtalk(paths.dictDir.absolutePath)
            this.openJtalk = openJtalk
            // 用户词典要在建合成器之前挂上，后面改词条走 [applyUserDict]
            runCatching { UserDictStore.toCore(context)?.let { openJtalk.useUserDict(it) } }
                .onFailure { Log.w(TAG, "user dict load failed", it) }

            // 手表 CPU 弱，线程数给到核心数一半、最多 2：再多只是抢内存带宽；
            // 省电档直接压到 1 线程，并把输出采样率降到 16kHz
            val prefs = Prefs(context)
            lowPower = prefs.lowPower
            sampleRate = if (lowPower) 16000 else 24000
            val threads = if (lowPower) 1
            else (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 2)
            onProgress("建立合成器（$threads 线程）", 84)
            val synth = Synthesizer.builder(ort, openJtalk)
                .accelerationMode(AccelerationMode.CPU)
                .cpuNumThreads(threads)
                .build()

            val models = paths.modelDir.listFiles { f -> f.extension.equals("vvm", true) }
                .orEmpty()
                .sortedBy { it.name }
            models.forEachIndexed { index, file ->
                onProgress("载入音源 ${file.name}", 86 + (index + 1) * 12 / models.size.coerceAtLeast(1))
                runCatching { loadLocked(synth, file) }
                    .onFailure { Log.e(TAG, "load ${file.name} failed", it) }
            }

            synthesizer = synth
            refreshStyles()
            onProgress("引擎就绪", 100)
        }
    }

    /**
     * 文本 → WAV 字节。styleId 必须是 [styles] 里的一个。
     *
     * 进 core 之前先过一遍 [ZhJa]：中文按普通话音节转成片假名（跨语种），
     * 日语 / 纯英文 / 纯数字原样透传。界面上说话和系统 TTS 都走这一个口子。
     */
    fun synthesize(text: String, styleId: Int, speed: Float, pitch: Float, intonation: Float): ByteArray {
        val synth = synthesizer ?: error("引擎尚未就绪")
        val spoken = ZhJa.engine(text).ifBlank { text }
        val key = "%d|%.3f|%.3f|%.3f|%d|%s".format(
            styleId, speed, pitch, intonation, sampleRate, spoken,
        )
        cache.get(key)?.let { return it }
        synchronized(lock) {
            cache.get(key)?.let { return it }
            val query = synth.createAudioQuery(spoken, styleId)
            query.speedScale = speed.toDouble()
            query.pitchScale = pitch.toDouble()
            query.intonationScale = intonation.toDouble()
            query.volumeScale = 1.0
            query.outputSamplingRate = sampleRate
            val wav = synth.synthesis(query, styleId).perform()
            cache.put(key, wav)
            lastWav = wav
            return wav
        }
    }

    /** 最近一次合成出来的 WAV，给「保存音频」用；引擎没跑过就返回 null。 */
    fun lastWav(): ByteArray? = lastWav

    /** 词典改过之后重新挂一次；不用重建合成器，core 的 useUserDict 是就地生效的。 */
    fun applyUserDict(context: android.content.Context): Boolean {
        val jtalk = openJtalk ?: return false
        val dict = UserDictStore.toCore(context) ?: return false
        return runCatching { jtalk.useUserDict(dict) }.isSuccess
    }

    fun isLowPower(): Boolean = lowPower

    /** 手机侧设置里的默认参数，直接拿 [Prefs] 合成。 */
    fun synthesize(text: String, styleId: Int, prefs: Prefs): ByteArray =
        synthesize(text, styleId, prefs.speed, prefs.pitch, prefs.intonation)

    /** 热装载一个 .vvm（联网下载完之后调）。 */
    fun loadModel(file: File): Boolean = synchronized(lock) {
        val synth = synthesizer ?: return false
        val ok = runCatching { loadLocked(synth, file) }
            .onFailure { Log.e(TAG, "load ${file.name} failed", it) }
            .isSuccess
        if (ok) refreshStyles()
        ok
    }

    /** 卸载并删掉一个 .vvm。内置的不许删。 */
    fun removeModel(file: File): Boolean = synchronized(lock) {
        val synth = synthesizer ?: return false
        runCatching {
            VoiceModelFile(file.absolutePath).use { model ->
                if (synth.isLoadedVoiceModel(model.id)) synth.unloadVoiceModel(model.id)
            }
        }
        refreshStyles()
        file.delete()
    }

    private fun loadLocked(synth: Synthesizer, file: File) {
        // VoiceModelFile 只解析文件头，loadVoiceModel 之后就能关
        VoiceModelFile(file.absolutePath).use { model ->
            if (synth.isLoadedVoiceModel(model.id)) synth.unloadVoiceModel(model.id)
            synth.loadVoiceModel(model).perform()
        }
    }

    /** 重新读一遍模型里的 meta，拼出「角色 × style」列表；唱歌类 style 一律不进列表。 */
    private fun refreshStyles() {
        val list = mutableListOf<Style>()
        models().forEach { file ->
            runCatching {
                VoiceModelFile(file.absolutePath).use { model ->
                    model.metas.forEach { character ->
                        character.styles.forEach { style ->
                            // 只做说话：sing / singing_teacher / frame_decode 三个域直接跳过，
                            // talk 与 streaming_talk 都能用来合成普通语音（与手机版判定一致）
                            if (style.type != StyleType.SING &&
                                style.type != StyleType.SINGING_TEACHER &&
                                style.type != StyleType.FRAME_DECODE
                            ) {
                                list += Style(
                                    styleId = style.id,
                                    character = character.name,
                                    name = style.name,
                                    model = file,
                                    builtin = file.name in builtinNames,
                                )
                            }
                        }
                    }
                }
            }.onFailure { Log.e(TAG, "meta of ${file.name} failed", it) }
        }
        // 先把同一个角色的 style 排在一起，角色内按 styleId 升序
        installed = list.sortedWith(compareBy({ it.character }, { it.styleId }))
        Log.i(TAG, "styles=${installed.size} models=${models().size}")
    }

    private fun models(): List<File> =
        modelDir?.listFiles { f -> f.extension.equals("vvm", true) }?.sortedBy { it.name }.orEmpty()

    /**
     * ONNX Runtime 的加载。
     *
     * 这里要的是 **voicevox_onnxruntime**（VOICEVOX 自建，认得 vv-bin 量化模型），
     * 不是微软的 libonnxruntime.so，用错会报
     * `This ONNX Runtime does not support "vv-bin" format`。
     *
     * core 内部用 dlopen，所以交给它一个能找到的绝对路径最稳；
     * manifest 里 extractNativeLibs=true 保证 .so 真的落在 nativeLibraryDir。
     */
    private fun loadOnnxruntime(context: Context): Onnxruntime {
        Onnxruntime.get().let { if (it.isPresent) return it.get() }

        val libName = "libvoicevox_onnxruntime.so"
        val fromNativeDir = context.applicationInfo.nativeLibraryDir?.let { File(it, libName) }
        val fromFiles = File(context.filesDir, libName)

        val existing = listOfNotNull(fromNativeDir, fromFiles).firstOrNull { it.isFile }
        if (existing != null) {
            Log.i(TAG, "dlopen by path: ${existing.absolutePath}")
            return Onnxruntime.loadOnce().filename(existing.absolutePath).perform()
        }

        // 兜底：先让系统把库映射进来，再用 soname 让 dlopen 命中已加载的句柄
        System.loadLibrary("voicevox_onnxruntime")
        Log.i(TAG, "dlopen by soname: $libName")
        return Onnxruntime.loadOnce().filename(libName).perform()
    }
}
