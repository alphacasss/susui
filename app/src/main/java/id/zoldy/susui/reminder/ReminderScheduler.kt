package id.zoldy.susui.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

interface AlarmScheduler {
    fun scheduleMain(triggerAt: Long)
    fun scheduleSnooze(triggerAt: Long)
    fun cancelMain()
    fun cancelSnooze()
    fun cancelAll()
}

/** Schedules exact alarms when allowed, otherwise falls back to inexact idle-safe alarms. */
class ReminderScheduler(context: Context) : AlarmScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun scheduleMain(triggerAt: Long) {
        schedule(ReminderIntents.REQUEST_MAIN, ReminderIntents.ACTION_FIRE_MAIN, triggerAt)
    }

    override fun scheduleSnooze(triggerAt: Long) {
        schedule(ReminderIntents.REQUEST_SNOOZE, ReminderIntents.ACTION_FIRE_SNOOZE, triggerAt)
    }

    override fun cancelMain() {
        alarmManager.cancel(pendingIntent(ReminderIntents.REQUEST_MAIN, ReminderIntents.ACTION_FIRE_MAIN))
    }

    override fun cancelSnooze() {
        alarmManager.cancel(pendingIntent(ReminderIntents.REQUEST_SNOOZE, ReminderIntents.ACTION_FIRE_SNOOZE))
    }

    override fun cancelAll() {
        cancelMain()
        cancelSnooze()
    }

    private fun schedule(requestCode: Int, action: String, triggerAt: Long) {
        val safeTrigger = maxOf(triggerAt, System.currentTimeMillis() + ReminderPolicy.ALARM_DELAY_MS)
        val pi = pendingIntent(requestCode, action)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
                return
            } catch (e: SecurityException) {
                // Permission revoked between the check and the call: fall through to an inexact alarm.
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
    }

    private fun pendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(appContext, AlarmReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
