package com.styisme.voicevoxwear.engine

import android.content.Context
import java.io.File
import java.io.FileOutputStream

/**
 * 把 APK 里的两份二进制资产铺到应用私有目录。
 *
 * 为什么要铺：`OpenJtalk` 与 `VoiceModelFile` 只接受**文件系统真实路径**，
 * 而 assets 在 APK 里是压缩包条目，没有真实路径。
 *
 * 铺一次就够，用一个 marker 文件记住「哪一版资产已经解好了」。
 * 手表存储不宽裕，重复拷贝 100MB 词典会卡十几秒，所以能跳就跳。
 */
object Installer {

    private const val ASSET_DICT = "dict"
    private const val ASSET_MODELS = "models"

    /** 内置资产换版本时改这里，老用户下次启动会重新解包。 */
    private const val BUNDLE_VERSION = "0.17.1-w1"

    data class Paths(val dictDir: File, val modelDir: File)

    /** 内置音源的文件名集合（用来区分「内置」与「联网下载」）。 */
    fun builtinModelNames(): Set<String> =
        setOf("0.vvm")

    fun ensureInstalled(context: Context, onProgress: (String, Int) -> Unit): Paths {
        val root = File(context.filesDir, "voicevox")
        val dictDir = File(root, "open_jtalk_dic")
        val modelDir = File(root, "models")
        val marker = File(root, "bundle.txt")

        if (marker.isFile && marker.readText().trim() == BUNDLE_VERSION && dictDir.isDirectory) {
            onProgress("资产已就绪", 70)
            return Paths(dictDir, modelDir)
        }

        root.mkdirs()
        modelDir.mkdirs()

        onProgress("解压词典", 0)
        copyAssetDir(context, ASSET_DICT, dictDir) { done, total ->
            onProgress("解压词典", (done * 60) / total.coerceAtLeast(1))
        }

        val models = context.assets.list(ASSET_MODELS).orEmpty().filter { it.endsWith(".vvm") }
        models.forEachIndexed { index, name ->
            val assetPath = "$ASSET_MODELS/$name"
            val dest = File(modelDir, name)
            onProgress("解压音源 $name", 60 + index * 10 / models.size.coerceAtLeast(1))
            // .vvm 是 noCompress 存的，能拿到真实长度；长度一致说明上次已经解开
            if (!(dest.isFile && dest.length() == storedLength(context, assetPath))) {
                copyAssetFile(context, assetPath, dest)
            }
        }

        marker.writeText(BUNDLE_VERSION)
        onProgress("资产已就绪", 70)
        return Paths(dictDir, modelDir)
    }

    private fun copyAssetDir(
        context: Context,
        assetDir: String,
        destDir: File,
        onFile: (done: Int, total: Int) -> Unit,
    ) {
        val names = context.assets.list(assetDir).orEmpty()
        destDir.mkdirs()
        names.forEachIndexed { index, name ->
            val child = "$assetDir/$name"
            val dest = File(destDir, name)
            val grandchildren = context.assets.list(child).orEmpty()
            if (grandchildren.isNotEmpty()) {
                copyAssetDir(context, child, dest, onFile)
            } else {
                copyAssetFile(context, child, dest)
            }
            onFile(index + 1, names.size)
        }
    }

    private fun copyAssetFile(context: Context, assetPath: String, dest: File) {
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, dest.name + ".part")
        context.assets.open(assetPath).use { input ->
            FileOutputStream(tmp).use { output ->
                input.copyTo(output, DEFAULT_BUFFER_SIZE * 8)
            }
        }
        if (dest.exists()) dest.delete()
        tmp.renameTo(dest)
    }

    /** assets 里条目的存储长度（未压缩时等于真实长度）；拿不到就返回 -1，强制重拷。 */
    private fun storedLength(context: Context, assetPath: String): Long = runCatching {
        context.assets.openFd(assetPath).use { it.length }
    }.getOrDefault(-1L)
}
