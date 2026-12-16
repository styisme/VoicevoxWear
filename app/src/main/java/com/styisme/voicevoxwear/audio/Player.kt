package com.styisme.voicevoxwear.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import android.util.Log

/**
 * 一段 PCM 的播放器。手表上没有媒体会话的必要，说一句话就完事，
 * 所以只用 AudioTrack 的流模式边写边播，播完/被打断都通过 [onState] 通知 UI。
 */
object Player {

    private const val TAG = "VoicevoxWear"

    @Volatile private var playing = false
    @Volatile private var track: AudioTrack? = null
    private var worker: Thread? = null

    fun isPlaying(): Boolean = playing

    @Synchronized
    fun play(wav: ByteArray, onState: (Boolean) -> Unit = {}) {
        stop()
        val info = Wav.parse(wav) ?: run {
            Log.w(TAG, "bad wav, ${wav.size} bytes")
            return
        }

        val channelMask =
            if (info.channels == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
        val minBuffer = AudioTrack.getMinBufferSize(
            info.sampleRate,
            channelMask,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(info.sampleRate)
                    .setChannelMask(channelMask)
                    .build(),
            )
            .setBufferSizeInBytes(minBuffer * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            Log.w(TAG, "AudioTrack init failed")
            audioTrack.release()
            return
        }

        track = audioTrack
        playing = true
        onState(true)

        worker = Thread({
            try {
                audioTrack.play()
                var cursor = info.dataOffset
                val end = info.dataOffset + info.dataLength
                val step = 4096
                while (cursor < end && playing) {
                    val want = minOf(step, end - cursor)
                    val written = audioTrack.write(wav, cursor, want, AudioTrack.WRITE_BLOCKING)
                    if (written <= 0) break
                    cursor += written
                }
                // 缓冲里还有不到一个缓冲区的尾巴，等它放完再收摊，否则最后半个字会被切掉
                val frameBytes = (info.sampleRate * info.channels * 2).coerceAtLeast(1)
                val tailMs = (minBuffer * 2L * 1000 / frameBytes) + 120
                val deadline = SystemClock.elapsedRealtime() + tailMs
                while (playing && SystemClock.elapsedRealtime() < deadline) Thread.sleep(20)
            } catch (error: Throwable) {
                Log.w(TAG, "playback aborted", error)
            } finally {
                runCatching { audioTrack.pause() }
                runCatching { audioTrack.flush() }
                runCatching { audioTrack.release() }
                if (track === audioTrack) track = null
                playing = false
                onState(false)
            }
        }, "voicevox-player").apply { start() }
    }

    @Synchronized
    fun stop() {
        playing = false
        runCatching { track?.pause() }
        runCatching { track?.flush() }
        worker?.interrupt()
        worker = null
    }
}
