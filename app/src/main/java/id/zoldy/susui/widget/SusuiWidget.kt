package id.zoldy.susui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import id.zoldy.susui.MainActivity
import id.zoldy.susui.R
import id.zoldy.susui.SusuiApplication
import id.zoldy.susui.data.AppSettings
import id.zoldy.susui.data.FeedingMath
import id.zoldy.susui.data.FeedingRecord
import id.zoldy.susui.data.Side
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.reminder.ReminderIntents
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.reminder.TimerActionReceiver
import kotlinx.coroutines.launch

/** Renders and refreshes the home-screen widget from the same local state the app uses. */
object SusuiWidget {
    /** Fire-and-forget refresh; safe to call from the view model, receivers, and providers. */
    fun requestUpdate(context: Context) {
        val app = context.applicationContext as? SusuiApplication ?: return
        runCatching { app.container.appScope.launch { runCatching { updateAll(app) } } }
    }

    suspend fun updateAll(app: SusuiApplication) {
        val manager = AppWidgetManager.getInstance(app) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(app, SusuiWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val settings = app.container.settings.state.value
        val records = runCatching { app.container.feedingRepository.getAll() }.getOrDefault(emptyList())
        val views = buildViews(app, settings, records, System.currentTimeMillis())
        ids.forEach { id -> runCatching { manager.updateAppWidget(id, views) } }
    }

    private fun broadcast(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, TimerActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildViews(
        context: Context,
        settings: AppSettings,
        records: List<FeedingRecord>,
        now: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_susui)
        val openFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(context, 4200, openIntent, openFlags)
        )

        val nextAt = SusuiFormat.effectiveNextAt(settings.nextReminderAt, settings.snoozeAt, now)
        val nextText = when {
            !settings.reminderEnabled -> "Pengingat nonaktif"
            nextAt != null -> "Pengingat ${ReminderPolicy.formatClock(nextAt)}"
            else -> "Pengingat —"
        }
        views.setTextViewText(R.id.widget_next, nextText)

        val start = settings.activeFeedStart
        if (start != null) {
            val both = settings.activeFeedBoth
            val side = if (both) Side.BOTH else (settings.activeFeedSide ?: Side.LEFT)
            views.setViewVisibility(R.id.widget_active, View.VISIBLE)
            views.setViewVisibility(R.id.widget_idle, View.GONE)
            views.setChronometer(R.id.widget_chronometer, start, null, true)
            views.setTextViewText(R.id.widget_side, side.label)
            views.setViewVisibility(R.id.widget_switch, if (side == Side.BOTH) View.GONE else View.VISIBLE)
            views.setOnClickPendingIntent(
                R.id.widget_switch,
                broadcast(context, ReminderIntents.ACTION_TIMER_SWITCH, 4201)
            )
            views.setOnClickPendingIntent(
                R.id.widget_finish,
                broadcast(context, ReminderIntents.ACTION_TIMER_FINISH, 4202)
            )
        } else {
            views.setViewVisibility(R.id.widget_active, View.GONE)
            views.setViewVisibility(R.id.widget_idle, View.VISIBLE)
            val summary = FeedingMath.summarize(FeedingMath.todayRecords(records, now))
            val summaryText = if (summary.count > 0) {
                "Hari ini ${summary.count}x · ${summary.totalMinutes} mnt"
            } else {
                "Belum ada catatan hari ini"
            }
            views.setTextViewText(R.id.widget_summary, summaryText)
            views.setOnClickPendingIntent(
                R.id.widget_start,
                broadcast(context, ReminderIntents.ACTION_TIMER_START, 4203)
            )
        }
        return views
    }
}
