package com.styisme.voicevoxwear.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * 延时朗读：到点让手表把一段话念出来。
 *
 * 手表上最实用的场景是「等会儿提醒我一下」——不一定要精确到毫秒，
 * 所以精确闹钟拿不到权限（Android 12+ 需要用户在系统设置里单独授权）时，
 * 自动退回 `setAndAllowWhileIdle`，最多晚几分钟，但一定能响。
 */
object AlarmScheduler {

    const val EXTRA_TEXT = "alarm_text"

    fun schedule(context: Context, minutes: Int, text: String) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val pending = pendingIntent(context, text, PendingIntent.FLAG_UPDATE_CURRENT)
        val canExact = Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
        runCatching {
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { manager.cancel(pendingIntent(context, "", PendingIntent.FLAG_UPDATE_CURRENT)) }
    }

    private fun pendingIntent(context: Context, text: String, flags: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_TEXT, text)
        }
        val baseFlags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, baseFlags)
    }

    private const val REQUEST_CODE = 1001
}
