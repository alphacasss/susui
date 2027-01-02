package id.zoldy.susui.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.zoldy.susui.SusuiApplication
import id.zoldy.susui.widget.SusuiWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Re-arms alarms after reboot, app update, or manual clock/timezone changes. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return
        val pending = goAsync()
        val app = context.applicationContext as? SusuiApplication
        if (app == null) {
            pending.finish()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.coordinator.rescheduleAfterBoot()
                // The notification shade is cleared on reboot; restore the running-timer notification.
                app.container.notificationHelper.syncTimer(app.container.settings.state.value)
                SusuiWidget.requestUpdate(app)
                id.zoldy.susui.tile.TimerTileService.requestUpdate(app)
            } finally {
                pending.finish()
            }
        }
    }
}
