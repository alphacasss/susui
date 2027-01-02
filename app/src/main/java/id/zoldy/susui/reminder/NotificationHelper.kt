package id.zoldy.susui.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.zoldy.susui.MainActivity
import id.zoldy.susui.R
import id.zoldy.susui.data.AppSettings
import id.zoldy.susui.data.Side

/** Builds reminder channels and notifications. Channels are recreated when sound/vibration settings change. */
class NotificationHelper(context: Context) {
    private val appContext = context.applicationContext

    fun ensureChannels(settings: AppSettings) {
        val nm = appContext.getSystemService(NotificationManager::class.java) ?: return
        val loudId = channelId(settings.soundTone, settings.vibrationEnabled)
        val keep = setOf(loudId, QUIET_CHANNEL_ID, TIMER_CHANNEL_ID)
        nm.notificationChannels.map { it.id }
            .filter { it.startsWith(CHANNEL_PREFIX) && it !in keep }
            .forEach { nm.deleteNotificationChannel(it) }

        if (nm.getNotificationChannel(loudId) == null) {
            val tone = settings.soundTone
            val name = "Pengingat menyusui · ${tone.label}"
            val soundUri = if (tone.name == "SOFT") {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            }
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(loudId, name, NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alarm pengingat menyusui"
                setSound(soundUri, attrs)
                enableVibration(settings.vibrationEnabled)
                if (settings.vibrationEnabled) vibrationPattern = longArrayOf(0, 400, 250, 400)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
        if (nm.getNotificationChannel(QUIET_CHANNEL_ID) == null) {
            val quiet = NotificationChannel(QUIET_CHANNEL_ID, "Pengingat saat jam tenang", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Senyap, tanpa suara atau getaran, selama jam tenang"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(quiet)
        }
        ensureTimerChannel(nm)
    }

    private fun ensureTimerChannel(nm: NotificationManager? = appContext.getSystemService(NotificationManager::class.java)) {
        if (nm == null || nm.getNotificationChannel(TIMER_CHANNEL_ID) != null) return
        val timer = NotificationChannel(TIMER_CHANNEL_ID, "Timer menyusui berjalan", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Menampilkan timer menyusui yang sedang berjalan di panel notifikasi"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(timer)
    }

    /**
     * Ongoing, silent notification with a live chronometer for the running feeding timer. It keeps
     * updating in the shade even when the app is swiped away, and its actions work without opening
     * the app (handled by [TimerActionReceiver]).
     */
    fun showTimer(startAt: Long, side: Side, both: Boolean) {
        ensureTimerChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val currentSide = if (both) Side.BOTH else side
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(appContext, ReminderIntents.REQUEST_OPEN_TIMER, openIntent, piFlags)
        val switchPi = PendingIntent.getBroadcast(
            appContext,
            ReminderIntents.REQUEST_TIMER_SWITCH,
            Intent(appContext, TimerActionReceiver::class.java).setAction(ReminderIntents.ACTION_TIMER_SWITCH),
            piFlags
        )
        val finishPi = PendingIntent.getBroadcast(
            appContext,
            ReminderIntents.REQUEST_TIMER_FINISH,
            Intent(appContext, TimerActionReceiver::class.java).setAction(ReminderIntents.ACTION_TIMER_FINISH),
            piFlags
        )
        val text = if (currentSide == Side.BOTH) {
            "Kedua sisi · ketuk untuk membuka"
        } else {
            "${currentSide.label} · ketuk untuk membuka"
        }
        val builder = NotificationCompat.Builder(appContext, TIMER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_susui)
            .setContentTitle("Menyusui berlangsung")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setWhen(startAt)
            .setUsesChronometer(true)
            .setContentIntent(openPi)
            .addAction(0, "Selesai", finishPi)
        if (currentSide != Side.BOTH) builder.addAction(0, "Ganti sisi", switchPi)
        runCatching { NotificationManagerCompat.from(appContext).notify(ReminderIntents.NOTIF_ID_TIMER, builder.build()) }
    }

    fun cancelTimer() {
        runCatching { NotificationManagerCompat.from(appContext).cancel(ReminderIntents.NOTIF_ID_TIMER) }
    }

    /** Makes the ongoing notification match the persisted timer state (posts, refreshes, or clears it). */
    fun syncTimer(settings: AppSettings) {
        val start = settings.activeFeedStart
        if (start != null) {
            showTimer(start, settings.activeFeedSide ?: Side.LEFT, settings.activeFeedBoth)
        } else {
            cancelTimer()
        }
    }

    fun showReminder(
        lastFeedingStart: Long?,
        now: Long,
        nextSide: Side,
        mode: AlertMode,
        fullScreen: Boolean,
        tone: id.zoldy.susui.data.SoundTone,
        vibration: Boolean,
        flavor: AlarmFlavor,
        snoozeMinutes: Int = ReminderPolicy.SNOOZE_MINUTES
    ) {
        ensureChannels(AppSettings(soundTone = tone, vibrationEnabled = vibration))
        val body = ReminderPolicy.notificationBody(lastFeedingStart, now, nextSide)
        val channelId = if (mode == AlertMode.QUIET) QUIET_CHANNEL_ID else channelId(tone, vibration)

        val openFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val alarmIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SusuiIntents.EXTRA_OPEN_ALARM, true)
        }
        val alarmPi = PendingIntent.getActivity(appContext, REQUEST_OPEN_ALARM, alarmIntent, openFlags)
        val recordIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SusuiIntents.EXTRA_OPEN_RECORD, true)
        }
        val recordPi = PendingIntent.getActivity(appContext, REQUEST_RECORD_ACTION, recordIntent, openFlags)
        val snoozeIntent = Intent(appContext, AlarmReceiver::class.java).setAction(ReminderIntents.ACTION_SNOOZE_REQUEST)
        val snoozePi = PendingIntent.getBroadcast(appContext, REQUEST_SNOOZE_ACTION, snoozeIntent, openFlags)

        val builder = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_stat_susui)
            .setContentTitle(ReminderPolicy.notificationTitle(flavor == AlarmFlavor.SNOOZE))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setWhen(now)
            .setShowWhen(true)
            .setContentIntent(alarmPi)
            .addAction(0, "Catat", recordPi)
            .addAction(0, ReminderPolicy.snoozeLabel(snoozeMinutes), snoozePi)
        if (mode == AlertMode.QUIET) builder.setSilent(true)
        if (fullScreen) builder.setFullScreenIntent(alarmPi, true)

        // Without POST_NOTIFICATIONS (Android 13+) the system drops the notification anyway; checking
        // explicitly keeps the alarm scheduler from throwing or posting silently in the background.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        runCatching { NotificationManagerCompat.from(appContext).notify(ReminderIntents.NOTIF_ID, builder.build()) }
    }

    fun cancelReminder() {
        runCatching { NotificationManagerCompat.from(appContext).cancel(ReminderIntents.NOTIF_ID) }
    }

    /**
     * Posts a sample notification on the real alarm channel so the user can hear the tone, feel the
     * vibration, and check how it looks in the notification shade. Never opens the alarm screen.
     * Returns false when notifications are not permitted or posting fails.
     */
    fun showTestAlarm(tone: id.zoldy.susui.data.SoundTone, vibration: Boolean): Boolean {
        ensureChannels(AppSettings(soundTone = tone, vibrationEnabled = vibration))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val openFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(appContext, REQUEST_OPEN_APP, openIntent, openFlags)
        val body = "Beginilah alarm pengingat menyusui akan berbunyi. Nada ${tone.label}" +
            (if (vibration) " dengan getaran." else " tanpa getaran.")
        val notification = NotificationCompat.Builder(appContext, channelId(tone, vibration))
            .setSmallIcon(R.drawable.ic_stat_susui)
            .setContentTitle("Tes notifikasi alarm")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        return runCatching {
            NotificationManagerCompat.from(appContext).notify(TEST_NOTIF_ID, notification)
            true
        }.getOrDefault(false)
    }

    companion object {
        const val CHANNEL_PREFIX = "reminder_"
        const val QUIET_CHANNEL_ID = "reminder_quiet"
        const val TIMER_CHANNEL_ID = "timer_berjalan"
        const val REQUEST_OPEN_ALARM = 3001
        const val REQUEST_RECORD_ACTION = 3003
        const val REQUEST_SNOOZE_ACTION = 3004
        const val REQUEST_OPEN_APP = 3005
        const val TEST_NOTIF_ID = 2002

        fun channelId(tone: id.zoldy.susui.data.SoundTone, vibration: Boolean): String {
            val sound = if (tone.name == "SOFT") "soft" else "bright"
            val vib = if (vibration) "vibrate" else "silent"
            return "reminder_${sound}_${vib}"
        }
    }
}
