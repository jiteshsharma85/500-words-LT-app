package lt.zodziai.app.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import lt.zodziai.app.ZodziaiApp

/** Fires once a day: posts a reminder if there is something to study. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        try {
            val app = context.applicationContext as? ZodziaiApp ?: return
            if (!app.study.settings().remindersOn) return
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (!nm.areNotificationsEnabled()) return

            val d = app.study.dashboard()
            val newLeft = (d.dailyGoal - d.newToday).coerceAtLeast(0)
            val hasNew = !d.goalMetToday && newLeft > 0 && d.newRemaining > 0
            if (d.dueNow == 0 && !hasNew && d.goalMetToday) return // nothing to nag about

            val parts = mutableListOf<String>()
            if (d.dueNow > 0) parts += if (d.dueNow == 1) "1 word is ready for review" else "${d.dueNow} words are ready for review"
            if (hasNew) parts += "Your ${minOf(newLeft, d.newRemaining)} new words are waiting"
            if (d.streak > 0 && !d.goalMetToday) parts += "🔥 ${d.streak}-day streak"
            if (parts.isEmpty()) parts += "A few minutes of Lithuanian today?"
            val text = parts.joinToString(" · ")

            val open = Intent().setClassName(context, "lt.zodziai.app.ui.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi = PendingIntent.getActivity(
                context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val n = Notification.Builder(context, Reminders.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Laikas mokytis! Time for Lithuanian")
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(Reminders.NOTIFICATION_ID, n)
        } catch (_: Exception) {
            // a reminder must never crash the app
        }
    }
}
