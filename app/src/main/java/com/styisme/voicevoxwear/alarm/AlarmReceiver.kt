package com.styisme.voicevoxwear.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/** 闹钟到点只做一件事：把前台服务叫起来，合成和播放都在服务里做。 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra(AlarmScheduler.EXTRA_TEXT).orEmpty()
        val service = Intent(context, SpeakAlarmService::class.java).putExtra(AlarmScheduler.EXTRA_TEXT, text)
        runCatching {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service)
            else context.startService(service)
        }
    }
}
