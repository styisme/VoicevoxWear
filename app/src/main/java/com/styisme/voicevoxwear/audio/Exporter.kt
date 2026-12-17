package com.styisme.voicevoxwear.audio

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * 把合成出来的 WAV 落到「音乐」里，方便手表上直接用别的播放器回放 / 拿去当铃声。
 *
 * Android 10 及以上走 MediaStore（不用权限）；更老的系统写应用自己的外部目录，
 * 同样不需要运行时权限，代价是卸载应用会一起删掉。
 */
object Exporter {

    /** @return 面向用户的路径（MediaStore 给相对路径，老系统给绝对路径） */
    fun save(context: Context, wav: ByteArray, baseName: String): String {
        val fileName = if (baseName.endsWith(".wav", true)) baseName else "$baseName.wav"
        return if (Build.VERSION.SDK_INT >= 29) {
            saveToMediaStore(context, wav, fileName)
        } else {
            saveToAppDir(context, wav, fileName)
        }
    }

    private fun saveToMediaStore(context: Context, wav: ByteArray, fileName: String): String {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
            put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/VOICEVOX")
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore 拒绝了写入")
        resolver.openOutputStream(uri)?.use { it.write(wav) } ?: error("打不开输出流")
        values.clear()
        values.put(MediaStore.Audio.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return "${Environment.DIRECTORY_MUSIC}/VOICEVOX/$fileName"
    }

    private fun saveToAppDir(context: Context, wav: ByteArray, fileName: String): String {
        val root = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(context.filesDir, "music")
        root.mkdirs()
        val file = File(root, fileName)
        file.writeBytes(wav)
        return file.absolutePath
    }
}
