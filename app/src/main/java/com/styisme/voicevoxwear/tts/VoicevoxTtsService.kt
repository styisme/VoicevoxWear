package com.styisme.voicevoxwear.tts

import android.media.AudioFormat
import android.os.Build
import android.speech.tts.SynthesisCallback
import android.speech.tts.SynthesisRequest
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeechService
import android.speech.tts.Voice
import android.util.Log
import com.styisme.voicevoxwear.audio.Wav
import com.styisme.voicevoxwear.engine.Engine
import com.styisme.voicevoxwear.engine.Prefs
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.log2

/**
 * 安卓系统 TTS 引擎入口（`android.intent.action.TTS_SERVICE`）。
 *
 * 装上本应用并在「文字转语音」里选中它之后，任何应用调 `TextToSpeech.speak()`
 * 都会走到这里：文本 → VOICEVOX CORE → WAV → PCM → SynthesisCallback。
 *
 * 与手机版同样的四条纪律：
 * 1. 合成必须离开 Binder 回调线程，否则 onSynthesizeText 阻塞会让调用方超时判「没声音」；
 * 2. onCreate 就预热（解包资产 + 载词典/模型要几秒到十几秒），首次 speak 才不用等；
 * 3. 系统的语速/音高要真的生效：语速 → speedScale，音高 → pitchScale；
 * 4. 长文本按句切块，边合成边送 PCM，把「首字出声」的延迟从整段降到一句。
 *
 * 手表上没做的事：中文→假名的音素器（手机版有 2.7 万字表，见 README「已知差异」），
 * 所以中文/英文只会按日语汉字音读出来。语言仍如实上报，免得国产朗读类应用直接判引擎不可用。
 */
class VoicevoxTtsService : TextToSpeechService() {

    private companion object {
        const val TAG = "VoicevoxWearTts"

        /** 单块最大字数；超过就按句末标点攒批，减少第一块出声的等待。 */
        const val CHUNK_CHARS = 60

        /** 一次请求最多切几块，防止超长文本把服务拖死。 */
        const val MAX_CHUNKS = 64

        /**
         * 上报给系统的三种语言。顺序固定：0 日语、1 华语、2 英语。
         * `suffix` 会拼进音色名（`voicevox-ja` / `voicevox-ja-zh` / `voicevox-ja-en`），
         * 之所以不是 `voicevox-3-ja` 这种写法，是因为占位名必须与 style 无关、恒定可 load。
         */
        val LANGUAGES = listOf(
            TtsLanguage("ja", "JP", Locale.JAPAN, ""),
            TtsLanguage("zh", "CN", Locale.SIMPLIFIED_CHINESE, "-zh"),
            TtsLanguage("en", "US", Locale.US, "-en"),
        )
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val stopRequested = AtomicBoolean(false)

    @Volatile private var generation = 0
    @Volatile private var styleIds: List<Int> = emptyList()
    @Volatile private var lastLanguage = "jpn"
    @Volatile private var loadedVoiceName: String? = null

    override fun onCreate() {
        super.onCreate()
        // 系统一绑定就预热；不做这一步，「聆听示例」往往等不到音频就放弃了
        worker.execute {
            val started = System.currentTimeMillis()
            runCatching {
                Engine.ensure(this)
                styleIds = Engine.styles().map { it.styleId }
                Log.i(TAG, "engine warm ${System.currentTimeMillis() - started}ms, ${styleIds.size} styles")
            }.onFailure { Log.e(TAG, "warm up failed", it) }
        }
    }

    // ------------------------------------------------------------------
    // 语言 / 音色
    // ------------------------------------------------------------------

    override fun onGetLanguage(): Array<String> = arrayOf(lastLanguage, "", "")

    /** 每个 style 按三种语言各报一条；占位名始终在列表里，保证默认音色回查得到。 */
    override fun onGetVoices(): MutableList<Voice> {
        val list = mutableListOf<Voice>()
        val ids = styleIds
        val ordered = LANGUAGES.sortedBy { spec ->
            when {
                spec.matches(systemLanguage()) -> 0
                spec.lang == "ja" -> 1
                else -> 2
            }
        }
        ordered.forEach { spec ->
            list += newVoice(TtsCompat.placeholderVoiceName(spec.suffix), spec.locale, null)
        }
        ordered.forEach { spec ->
            ids.forEach { id -> list += newVoice("voicevox-$id${spec.suffix}", spec.locale, "style $id") }
        }
        return list
    }

    private fun newVoice(name: String, locale: Locale, label: String?): Voice =
        Voice(
            name,
            locale,
            400,      // quality
            400,      // latency：本地推理，按高延迟如实上报
            false,    // requiresNetwork
            setOf(TextToSpeech.Engine.KEY_FEATURE_EMBEDDED_SYNTHESIS, label ?: name),
        )

    override fun onIsLanguageAvailable(lang: String?, country: String?, variant: String?): Int {
        val spec = specOf(lang) ?: return TextToSpeech.LANG_NOT_SUPPORTED
        return TtsCompat.availability(
            languageMatched = true,
            country = country,
            expectedCountry = spec.country,
        )
    }

    override fun onLoadLanguage(lang: String?, country: String?, variant: String?): Int {
        val result = onIsLanguageAvailable(lang, country, variant)
        if (result != TextToSpeech.LANG_NOT_SUPPORTED && !lang.isNullOrEmpty()) lastLanguage = lang
        return result
    }

    override fun onGetDefaultVoiceNameFor(lang: String?, country: String?, variant: String?): String? {
        val spec = specOf(lang) ?: return null
        return TtsCompat.defaultVoiceName(spec.suffix)
    }

    override fun onIsValidVoiceName(voiceName: String?): Int =
        if (TtsCompat.styleIdOf(voiceName, styleIds) != null) TextToSpeech.SUCCESS else TextToSpeech.ERROR

    override fun onLoadVoice(voiceName: String?): Int {
        if (TtsCompat.styleIdOf(voiceName, styleIds) == null) return TextToSpeech.ERROR
        loadedVoiceName = voiceName
        return TextToSpeech.SUCCESS
    }

    override fun onStop() {
        stopRequested.set(true)
        generation++
    }

    // ------------------------------------------------------------------
    // 合成
    // ------------------------------------------------------------------

    override fun onSynthesizeText(request: SynthesisRequest?, callback: SynthesisCallback?) {
        val text = request?.text?.toString().orEmpty()
        if (callback == null) return
        if (text.isBlank()) {
            callback.error(TextToSpeech.ERROR_SYNTHESIS)
            return
        }
        stopRequested.set(false)
        val myGeneration = ++generation
        val rate = clamp(request?.speechRate ?: 100, 10, 400, 100)
        val pitch = clamp(request?.pitch ?: 100, 25, 400, 100)

        // Binder 线程立刻返回，真正的合成在 worker 上排队
        worker.execute {
            runCatching { synthesize(text, rate, pitch, myGeneration, callback) }
                .onFailure {
                    Log.e(TAG, "synthesize failed", it)
                    runCatching { callback.error(TextToSpeech.ERROR_SYNTHESIS) }
                }
        }
    }

    private fun synthesize(
        text: String,
        rate: Int,
        pitch: Int,
        myGeneration: Int,
        callback: SynthesisCallback,
    ) {
        val prefs = Prefs(this)
        Engine.ensure(this)
        val available = Engine.styles().map { it.styleId }
        if (available.isEmpty()) {
            Log.w(TAG, "no style available")
            runCatching { callback.error(TextToSpeech.ERROR_SYNTHESIS) }
            return
        }

        // 优先级：系统里选的 Voice > 应用设置里选的音色 > 第一个 style
        val styleId = TtsCompat.styleIdOf(loadedVoiceName, available)?.takeIf { it >= 0 }
            ?: prefs.styleId.takeIf { it in available }
            ?: available.first()

        val speedMul = (rate / 100.0).coerceIn(0.3, 2.0)
        val pitchScale = if (pitch == 100) 0.0 else log2(pitch / 100.0).coerceIn(-1.0, 1.0)

        var started = false
        var framesSoFar = 0L
        var charOffset = 0

        for (chunk in splitForEngine(text, CHUNK_CHARS, MAX_CHUNKS)) {
            if (cancelled(myGeneration)) return

            val wav = Engine.synthesize(
                text = chunk,
                styleId = styleId,
                // 系统语速/音高乘上应用里设的基线，两边都能生效
                speed = (prefs.speed * speedMul).toFloat().coerceIn(0.3f, 2.0f),
                pitch = (prefs.pitch + pitchScale).toFloat().coerceIn(-1.0f, 1.0f),
                intonation = prefs.intonation,
            )
            val info = Wav.parse(wav) ?: continue

            if (!started) {
                val ok = callback.start(info.sampleRate, AudioFormat.ENCODING_PCM_16BIT, info.channels)
                if (ok != TextToSpeech.SUCCESS) return
                started = true
            }

            rangeStart(callback, charOffset, charOffset + chunk.length, framesSoFar, text.length)
            streamPcm(wav, info, callback, myGeneration)
            framesSoFar += info.dataLength / (info.channels * 2)
            charOffset += chunk.length
        }

        if (!started) {
            runCatching { callback.error(TextToSpeech.ERROR_SYNTHESIS) }
            return
        }
        callback.done()
    }

    private fun cancelled(myGeneration: Int) = stopRequested.get() || myGeneration != generation

    private fun clamp(value: Int, min: Int, max: Int, fallback: Int): Int =
        if (value <= 0) fallback else value.coerceIn(min, max)

    private fun splitForEngine(text: String, maxChars: Int, maxChunks: Int): List<String> {
        val out = mutableListOf<String>()
        val builder = StringBuilder()
        text.split(Regex("(?<=[。！？!?；;\\n，,])")).forEach { sentence ->
            if (sentence.isEmpty()) return@forEach
            if (sentence.length > maxChars) {
                if (builder.isNotEmpty()) {
                    out += builder.toString()
                    builder.setLength(0)
                }
                var offset = 0
                while (offset < sentence.length) {
                    val end = minOf(offset + maxChars, sentence.length)
                    out += sentence.substring(offset, end)
                    offset = end
                }
                return@forEach
            }
            if (builder.isNotEmpty() && builder.length + sentence.length > maxChars) {
                out += builder.toString()
                builder.setLength(0)
            }
            builder.append(sentence)
        }
        if (builder.isNotEmpty()) out += builder.toString()
        return if (out.size > maxChunks) out.subList(0, maxChunks).toList() else out
    }

    // ------------------------------------------------------------------
    // WAV(内存) → PCM 回调
    // ------------------------------------------------------------------

    private fun streamPcm(
        bytes: ByteArray,
        info: Wav.Info,
        callback: SynthesisCallback,
        myGeneration: Int,
    ) {
        val frameSize = info.channels * 2
        val step = maxOf(frameSize, 4096 / frameSize * frameSize)
        var cursor = info.dataOffset
        val end = info.dataOffset + info.dataLength
        while (cursor < end) {
            if (cancelled(myGeneration)) return
            val want = minOf(step, end - cursor)
            val aligned = want - (want % frameSize)
            if (aligned <= 0) break
            if (callback.audioAvailable(bytes, cursor, aligned) != TextToSpeech.SUCCESS) return
            cursor += aligned
        }
    }

    private fun rangeStart(
        callback: SynthesisCallback,
        from: Int,
        to: Int,
        frames: Long,
        total: Int,
    ) {
        if (Build.VERSION.SDK_INT < 26) return
        runCatching { callback.rangeStart(maxOf(0, from), minOf(to, total), frames.toInt()) }
    }

    private fun systemLanguage(): String {
        val locales = resources.configuration.locales
        return if (locales.isEmpty) "ja" else locales.get(0).language
    }

    private fun specOf(lang: String?): TtsLanguage? = when (lang?.lowercase(Locale.ROOT).orEmpty()) {
        "jpn", "ja" -> LANGUAGES[0]
        "zho", "zh", "cmn" -> LANGUAGES[1]
        "eng", "en" -> LANGUAGES[2]
        else -> null
    }

    private data class TtsLanguage(
        val lang: String,
        val country: String,
        val locale: Locale,
        val suffix: String,
    ) {
        fun matches(other: String) = other == lang || other.startsWith(lang)
    }

    override fun onDestroy() {
        stopRequested.set(true)
        generation++
        worker.shutdownNow()
        super.onDestroy()
    }
}
