package id.zoldy.susui.reminder

import id.zoldy.susui.data.FeedingRepository
import id.zoldy.susui.data.SettingsStore

/**
 * Single source of truth for when the next reminder rings. Every state change (enabled, interval,
 * records, snooze, boot) goes through here. Only one snooze can be pending at a time.
 */
class ReminderCoordinator(
    private val settings: SettingsStore,
    private val repository: FeedingRepository,
    private val scheduler: AlarmScheduler,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun refreshNow(now: Long = clock()) {
        val s = settings.state.value
        if (!s.reminderEnabled) {
            scheduler.cancelAll()
            settings.setNextReminderAt(null)
            settings.setSnoozeAt(null)
            return
        }
        val latest = repository.latestStart()
        val next = ReminderPolicy.computeNextReminder(latest, now, s.intervalMinutes)
        settings.setSnoozeAt(null)
        scheduler.cancelSnooze()
        scheduler.scheduleMain(next)
        settings.setNextReminderAt(next)
    }

    suspend fun onMainFired(now: Long = clock()) {
        if (!settings.state.value.reminderEnabled) return
        val latest = repository.latestStart()
        val next = ReminderPolicy.computeNextReminder(latest, now, settings.state.value.intervalMinutes)
        settings.setSnoozeAt(null)
        scheduler.cancelSnooze()
        scheduler.scheduleMain(next)
        settings.setNextReminderAt(next)
    }

    fun onSnoozeRequested(
        minutes: Int = settings.state.value.snoozeMinutes,
        now: Long = clock()
    ) {
        if (!settings.state.value.reminderEnabled) return
        val safeMinutes = ReminderPolicy.normalizeSnooze(minutes)
        val snoozeAt = now + safeMinutes * ReminderPolicy.MINUTE_MS
        settings.setSnoozeAt(snoozeAt)
        scheduler.scheduleSnooze(snoozeAt)
    }

    fun onSnoozeFired(now: Long = clock()) {
        settings.setSnoozeAt(null)
    }

    fun rescheduleAfterBoot(now: Long = clock()) {
        val s = settings.state.value
        if (!s.reminderEnabled) {
            scheduler.cancelAll()
            return
        }
        val stored = s.nextReminderAt
        val next = if (stored != null && stored > now) stored else now + ReminderPolicy.BOOT_MISSED_DELAY_MS
        scheduler.scheduleMain(next)
        settings.setNextReminderAt(next)

        val snooze = s.snoozeAt
        when {
            snooze == null -> scheduler.cancelSnooze()
            snooze > now -> scheduler.scheduleSnooze(snooze)
            else -> {
                settings.setSnoozeAt(null)
                scheduler.cancelSnooze()
            }
        }
    }
}
