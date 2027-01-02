package id.zoldy.susui.reminder

import id.zoldy.susui.AppContainer
import id.zoldy.susui.SusuiApplication
import id.zoldy.susui.data.FeedingRecord
import id.zoldy.susui.data.FeedingTimer
import id.zoldy.susui.data.Side
import id.zoldy.susui.tile.TimerTileService
import id.zoldy.susui.widget.SusuiWidget

/**
 * Timer actions shared by the ongoing notification and the home-screen widget. They run without
 * the UI, so the timer can be switched or finished from the notification shade or the launcher.
 */
object TimerActions {
    suspend fun handle(app: SusuiApplication, action: String) {
        val container = app.container
        val settings = container.settings
        val snapshot = settings.state.value
        when (action) {
            ReminderIntents.ACTION_TIMER_START -> {
                if (snapshot.activeFeedStart == null) {
                    val latest = runCatching { container.feedingRepository.getAll().maxByOrNull { it.startTime } }.getOrNull()
                    val side = ReminderPolicy.suggestNextSide(snapshot.autoSwitchSide, snapshot.manualNextSide, latest?.side)
                    settings.startFeeding(System.currentTimeMillis(), side)
                    container.notificationHelper.syncTimer(settings.state.value)
                }
            }
            ReminderIntents.ACTION_TIMER_SWITCH -> {
                if (snapshot.activeFeedStart != null) {
                    settings.switchFeedingSide()
                    container.notificationHelper.syncTimer(settings.state.value)
                }
            }
            ReminderIntents.ACTION_TIMER_FINISH -> finish(container)
        }
        SusuiWidget.requestUpdate(app)
        TimerTileService.requestUpdate(app)
    }

    /** Stops the running timer, clears the notification, saves the session, and reschedules the reminder. */
    suspend fun finish(container: AppContainer) {
        val snapshot = container.settings.state.value
        val start = snapshot.activeFeedStart ?: return
        val side = FeedingTimer.finalSide(snapshot.activeFeedSide ?: Side.LEFT, snapshot.activeFeedBoth)
        val end = System.currentTimeMillis()
        val minutes = FeedingTimer.durationMinutes(start, end)
        val split = snapshot.activeFeedFirstSide?.let {
            FeedingTimer.sideSplit(start, end, it, snapshot.activeFeedSwitchAt)
        }
        container.settings.clearFeeding()
        container.notificationHelper.cancelTimer()
        runCatching {
            container.feedingRepository.add(
                FeedingRecord(
                    startTime = start, side = side, durationMinutes = minutes,
                    leftMinutes = split?.leftMinutes, rightMinutes = split?.rightMinutes
                )
            )
            container.coordinator.refreshNow()
        }
    }
}
