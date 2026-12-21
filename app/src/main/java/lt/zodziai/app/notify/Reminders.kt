package lt.zodziai.app.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import lt.zodziai.app.data.Settings
import java.util.Calendar

/** Daily study reminder: one inexact repeating alarm at the user's chosen time (no exact-alarm permission needed). */
object Reminders {
    const val CHANNEL_ID = "reminders"
    const val NOTIFICATION_ID = 1001
    private const val REQUEST_CODE = 42

    fun createChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(CHANNEL_ID, "Daily reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "A daily nudge to review your Lithuanian words"
        }
        nm.createNotificationChannel(channel)
    }

    fun schedule(ctx: Context, s: Settings) {
        cancel(ctx)
        if (!s.remindersOn) return
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, s.reminderHour.coerceIn(0, 23))
            set(Calendar.MINUTE, s.reminderMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        try {
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, next.timeInMillis, AlarmManager.INTERVAL_DAY, pendingIntent(ctx))
        } catch (_: Exception) {
            // never crash the app over a reminder
        }
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pendingIntent(ctx))
    }

    private fun pendingIntent(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, REQUEST_CODE,
            Intent(ctx, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
