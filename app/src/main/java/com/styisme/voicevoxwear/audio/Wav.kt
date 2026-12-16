package com.styisme.voicevoxwear.audio

/**
 * 只解析 VOICEVOX 会产出的 RIFF / PCM16 WAV。
 *
 * 手表上不需要通用 WAV 解析器：core 的输出固定是 16bit、单声道 24kHz，
 * 这里仍然按块遍历，是为了兼容 fmt 块里的扩展字段（cbSize / fact 之类）。
 */
object Wav {

    data class Info(
        val sampleRate: Int,
        val channels: Int,
        val dataOffset: Int,
        val dataLength: Int,
    ) {
        /** 这段 PCM 的时长（毫秒）。 */
        val durationMs: Long
            get() = dataLength * 1000L / (sampleRate * channels * 2).coerceAtLeast(1)
    }

    fun parse(bytes: ByteArray): Info? {
        if (bytes.size < 44) return null
        if (String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF") return null
        if (String(bytes, 8, 4, Charsets.US_ASCII) != "WAVE") return null

        var offset = 12
        var sampleRate = 0
        var channels = 0
        var bits = 0
        while (offset + 8 <= bytes.size) {
            val id = String(bytes, offset, 4, Charsets.US_ASCII)
            val size = intLE(bytes, offset + 4)
            val body = offset + 8
            when (id) {
                "fmt " -> {
                    channels = shortLE(bytes, body + 2)
                    sampleRate = intLE(bytes, body + 4)
                    bits = shortLE(bytes, body + 14)
                }
                "data" -> {
                    val len = if (size <= 0 || body + size > bytes.size) bytes.size - body else size
                    if (sampleRate <= 0 || channels <= 0 || bits != 16) return null
                    return Info(sampleRate, channels, body, len)
                }
            }
            if (size <= 0) break
            offset = body + size + (size and 1)
        }
        return null
    }

    private fun intLE(b: ByteArray, i: Int): Int =
        (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8) or
            ((b[i + 2].toInt() and 0xFF) shl 16) or ((b[i + 3].toInt() and 0xFF) shl 24)

    private fun shortLE(b: ByteArray, i: Int): Int =
        (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8)
}
