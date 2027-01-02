package id.zoldy.susui.reminder

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import id.zoldy.susui.SusuiApplication
import id.zoldy.susui.data.Side
import id.zoldy.susui.widget.SusuiWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Receives alarm fires and notification snooze requests, so the app process can stay dead until needed. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ReminderIntents.ACTION_FIRE_MAIN &&
            action != ReminderIntents.ACTION_FIRE_SNOOZE &&
            action != ReminderIntents.ACTION_SNOOZE_REQUEST
        ) return
        val pending = goAsync()
        val app = context.applicationContext as? SusuiApplication
        if (app == null) {
            pending.finish()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(app, action)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(app: SusuiApplication, action: String) {
        val container = app.container
        val settings = container.settings.state.value
        if (action == ReminderIntents.ACTION_SNOOZE_REQUEST) {
            container.coordinator.onSnoozeRequested()
            container.notificationHelper.cancelReminder()
            SusuiWidget.requestUpdate(app)
            return
        }
        if (!settings.reminderEnabled) {
            container.notificationHelper.cancelReminder()
            return
        }
        val now = System.currentTimeMillis()
        val mode = ReminderPolicy.alarmMode(
            ReminderPolicy.minuteOfDay(now),
            settings.quietHoursEnabled,
            settings.quietStartMinute,
            settings.quietEndMinute
        )
        val latest = container.feedingRepository.getAll().firstOrNull()
        val nextSide = ReminderPolicy.suggestNextSide(settings.autoSwitchSide, settings.manualNextSide, latest?.side)
        val notificationsOn = NotificationManagerCompat.from(app).areNotificationsEnabled()
        val canFullScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = app.getSystemService(NotificationManager::class.java)
            nm?.canUseFullScreenIntent() ?: false
        } else {
            true
        }
        val fullScreen = ReminderPolicy.fullScreenAllowed(mode, notificationsOn && canFullScreen)
        val flavor = if (action == ReminderIntents.ACTION_FIRE_SNOOZE) AlarmFlavor.SNOOZE else AlarmFlavor.MAIN

        var wakeLock: PowerManager.WakeLock? = null
        if (ReminderPolicy.wakeLockNeeded(mode)) {
            val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = runCatching {
                pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Susui:alarm")?.apply { acquire(10_000L) }
            }.getOrNull()
        }
        try {
            container.notificationHelper.showReminder(
                lastFeedingStart = latest?.startTime,
                now = now,
                nextSide = nextSide,
                mode = mode,
                fullScreen = fullScreen,
                tone = settings.soundTone,
                vibration = settings.vibrationEnabled,
                flavor = flavor,
                snoozeMinutes = settings.snoozeMinutes
            )
            if (flavor == AlarmFlavor.MAIN) {
                container.coordinator.onMainFired(now)
            } else {
                container.coordinator.onSnoozeFired(now)
            }
            SusuiWidget.requestUpdate(app)
        } finally {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
        }
    }
}
