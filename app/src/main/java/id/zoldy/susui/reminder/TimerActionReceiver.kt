package id.zoldy.susui.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.zoldy.susui.SusuiApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Handles "Mulai", "Ganti sisi", and "Selesai" from the ongoing notification and the widget. */
class TimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ReminderIntents.ACTION_TIMER_START &&
            action != ReminderIntents.ACTION_TIMER_SWITCH &&
            action != ReminderIntents.ACTION_TIMER_FINISH
        ) return
        val pending = goAsync()
        val app = context.applicationContext as? SusuiApplication
        if (app == null) {
            pending.finish()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                TimerActions.handle(app, action)
            } finally {
                pending.finish()
            }
        }
    }
}
