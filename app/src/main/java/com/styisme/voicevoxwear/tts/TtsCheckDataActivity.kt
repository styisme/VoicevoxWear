package com.styisme.voicevoxwear.tts

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log

/**
 * 应答老式 `CHECK_TTS_DATA` 探测。
 *
 * 部分 ROM（华为 EMUI / HarmonyOS 的「文字转语音」页最典型）沿用 Android 1.x～2.x 的协议：
 * 把引擎设为首选之前先问「你的语音数据装好了没」，没人应答就当数据不完整，
 * 于是不写 `tts_default_synth` —— 用户看到的现象是「选完退出去又变回讯飞」。
 *
 * 本应用的语音数据（模型、词典）全在 APK 里，不需要下载，但协议上必须明确回一句。
 * 无界面：系统探测时拉起，回完立刻 finish。
 */
class TtsCheckDataActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val result = Intent().apply {
            putExtra(TextToSpeech.Engine.EXTRA_VOICE_DATA_ROOT_DIRECTORY, filesDir.absolutePath)
            putExtra(
                TextToSpeech.Engine.EXTRA_AVAILABLE_VOICES,
                arrayOf("jpn-JPN", "zho-CHN", "eng-USA"),
            )
            putExtra(TextToSpeech.Engine.EXTRA_UNAVAILABLE_VOICES, emptyArray<String>())
        }
        Log.i("VoicevoxWearTts", "CHECK_TTS_DATA answered")
        setResult(TextToSpeech.Engine.CHECK_VOICE_DATA_PASS, result)
        finish()
    }
}
