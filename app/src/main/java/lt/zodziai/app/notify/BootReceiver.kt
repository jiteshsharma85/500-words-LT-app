package lt.zodziai.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import lt.zodziai.app.ZodziaiApp

/** Alarms are cleared on reboot; re-arm the daily reminder. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? ZodziaiApp ?: return
        runCatching {
            Reminders.createChannel(context)
            Reminders.schedule(context, app.study.settings())
        }
    }
}
