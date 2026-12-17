package com.styisme.voicevoxwear.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import com.styisme.voicevoxwear.R
import com.styisme.voicevoxwear.audio.Player
import com.styisme.voicevoxwear.engine.Engine
import com.styisme.voicevoxwear.engine.Prefs
import com.styisme.voicevoxwear.ui.MainActivity

/**
 * 到点朗读的前台服务。
 *
 * 为什么要服务：手表息屏后进程随时会被冻，AlarmManager 把广播叫起来只是短短一瞬间，
 * 合成一句 20 字的话要一两秒，必须在带通知的前台进程里做完，否则播到一半就被干掉。
 */
class SpeakAlarmService : Service() {

    private val timeout = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val text = intent?.getStringExtra(AlarmScheduler.EXTRA_TEXT).orEmpty().trim()
        startForeground(NOTIFICATION_ID, notification(text.ifBlank { getString(R.string.app_name) }))
        if (text.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        // 兜底：万一合成/播放卡住，60 秒后自己收摊，不让通知留在表盘上
        timeout.postDelayed({ stopSelf() }, 60_000)

        Thread {
            try {
                Engine.ensure(this)
                val prefs = Prefs(this)
                val styleId = prefs.styleId
                val wav = Engine.synthesize(text, styleId, prefs)
                Player.play(wav) { playing -> if (!playing) stopSelf() }
            } catch (error: Throwable) {
                Log.w("VoicevoxWear", "alarm speak failed", error)
                stopSelf()
            }
        }.start()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        timeout.removeCallbacksAndMessages(null)
        if (Player.isPlaying()) Player.stop()
        super.onDestroy()
    }

    private fun notification(text: String): Notification {
        ensureChannel()
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID)
        else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder
            .setSmallIcon(R.drawable.ic_stat_speak)
            .setContentTitle(getString(R.string.alarm_speaking))
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.alarm_speaking),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }

    private companion object {
        const val CHANNEL_ID = "speak_alarm"
        const val NOTIFICATION_ID = 2001
    }
}
