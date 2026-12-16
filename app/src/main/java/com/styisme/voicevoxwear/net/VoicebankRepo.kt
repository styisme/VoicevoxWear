package com.styisme.voicevoxwear.net

import android.util.Log
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * 俊达萌之外的音源都走联网下载：直接读 voicevox_vvm 的 release 资产列表，
 * 不下发任何自有服务器，也不校验自建签名——文件本身由 core 在用之前解析 meta，
 * 坏包会在装载那一步失败，不会把引擎带崩。
 */
object VoicebankRepo {

    private const val TAG = "VoicevoxWear"
    const val VVM_VERSION = "0.17.1"
    private const val RELEASE_API =
        "https://api.github.com/repos/VOICEVOX/voicevox_vvm/releases/tags/$VVM_VERSION"

    data class Asset(val name: String, val size: Long, val url: String) {
        val sizeText: String
            get() = if (size <= 0) "未知大小" else "%.1f MB".format(size / 1024.0 / 1024.0)
    }

    /** 列出可下载的音源包（不含唱歌用的 s*.vvm）。阻塞调用，放到后台线程。 */
    fun list(): List<Asset> {
        val body = httpGet(RELEASE_API)
        val assets = JSONObject(body).getJSONArray("assets")
        val out = mutableListOf<Asset>()
        for (index in 0 until assets.length()) {
            val item = assets.getJSONObject(index)
            val name = item.getString("name")
            // s0.vvm 是歌声合成用的，表上不出现
            if (!name.endsWith(".vvm") || name.startsWith("s")) continue
            out += Asset(
                name = name,
                size = item.optLong("size", 0L),
                url = item.getString("browser_download_url"),
            )
        }
        return out.sortedBy { it.name }
    }

    /**
     * 下载到 dest（先写 .part 再改名）。进度按字节回调 0..100。
     */
    fun download(asset: Asset, dest: File, onProgress: (Int) -> Unit) {
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, dest.name + ".part")
        val connection = (URL(asset.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "VoicevoxWear")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: asset.size
            var copied = 0L
            connection.inputStream.use { input ->
                FileOutputStream(tmp).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        if (total > 0) {
                            val percent = (copied * 100 / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) throw IOException("rename failed")
            onProgress(100)
        } catch (error: Throwable) {
            Log.w(TAG, "download ${asset.name} failed", error)
            tmp.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "VoicevoxWear")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
