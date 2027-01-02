package id.zoldy.susui

import android.content.Context
import id.zoldy.susui.data.FeedingRepository
import id.zoldy.susui.data.SettingsStore
import id.zoldy.susui.data.SusuiDatabase
import id.zoldy.susui.encyclopedia.ContentUpdateManager
import id.zoldy.susui.encyclopedia.EncyclopediaRepository
import id.zoldy.susui.reminder.AlarmScheduler
import id.zoldy.susui.reminder.NotificationHelper
import id.zoldy.susui.reminder.ReminderCoordinator
import id.zoldy.susui.reminder.ReminderScheduler
import id.zoldy.susui.update.AppUpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/** Manual dependency container shared by the activity, view model, and broadcast receivers. */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database: SusuiDatabase = SusuiDatabase.create(context)
    val feedingRepository: FeedingRepository = FeedingRepository(database.feedingDao())
    val settings: SettingsStore = SettingsStore(context)
    val scheduler: AlarmScheduler = ReminderScheduler(context)
    val notificationHelper: NotificationHelper = NotificationHelper(context)
    val coordinator: ReminderCoordinator = ReminderCoordinator(settings, feedingRepository, scheduler)
    val encyclopediaRepository: EncyclopediaRepository = EncyclopediaRepository(context)
    val contentUpdateManager: ContentUpdateManager =
        ContentUpdateManager(context, BuildConfig.CONTENT_BASE_URL, settings, encyclopediaRepository)
    val appUpdateManager: AppUpdateManager =
        AppUpdateManager(context, settings, appScope, BuildConfig.UPDATE_REPO, BuildConfig.GITHUB_TOKEN)

    private val oneTimeSetupStarted = AtomicBoolean(false)

    /**
     * Called every time the UI comes to the foreground. One-time setup runs once per process
     * (notification channels, re-arm the alarm if it was lost); the daily app and content update
     * checks are re-evaluated on each foreground and only hit the network when actually due.
     */
    fun scheduleAutoChecks() {
        appScope.launch {
            if (oneTimeSetupStarted.compareAndSet(false, true)) {
                val snapshot = settings.state.value
                runCatching { notificationHelper.ensureChannels(snapshot) }
                runCatching { notificationHelper.syncTimer(snapshot) }
                runCatching { id.zoldy.susui.tile.TimerTileService.requestUpdate(appContext) }
                runCatching {
                    if (snapshot.reminderEnabled) {
                        if (snapshot.nextReminderAt == null) coordinator.refreshNow() else coordinator.rescheduleAfterBoot()
                    } else {
                        coordinator.refreshNow()
                    }
                }
            }
            runCatching { appUpdateManager.onForeground() }
            runCatching { contentUpdateManager.autoCheckIfDue() }
        }
    }
}
