package id.zoldy.susui.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Local-only settings backed by SharedPreferences, exposed as an observable snapshot. */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    @Synchronized
    private fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value)
        write(next)
        _state.value = next
    }

    private fun read(): AppSettings = AppSettings(
        reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true),
        intervalMinutes = prefs.getInt(KEY_INTERVAL, 150),
        autoSwitchSide = prefs.getBoolean(KEY_AUTO_SIDE, true),
        manualNextSide = Side.fromKey(prefs.getString(KEY_MANUAL_SIDE, Side.LEFT.name)) ?: Side.LEFT,
        soundTone = SoundTone.entries.firstOrNull { it.name == prefs.getString(KEY_TONE, SoundTone.SOFT.name) } ?: SoundTone.SOFT,
        vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
        quietHoursEnabled = prefs.getBoolean(KEY_QUIET_ENABLED, true),
        quietStartMinute = prefs.getInt(KEY_QUIET_START, 22 * 60),
        quietEndMinute = prefs.getInt(KEY_QUIET_END, 5 * 60),
        nextReminderAt = prefs.getLong(KEY_NEXT_REMINDER, -1L).takeIf { it > 0L },
        snoozeAt = prefs.getLong(KEY_SNOOZE_AT, -1L).takeIf { it > 0L },
        snoozeMinutes = prefs.getInt(KEY_SNOOZE_MINUTES, 15),
        reminderAnchor = prefs.getLong(KEY_ANCHOR, -1L).takeIf { it > 0L },
        themeMode = ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) } ?: ThemeMode.SYSTEM,
        textScale = TextScale.entries.firstOrNull { it.name == prefs.getString(KEY_TEXT_SCALE, TextScale.NORMAL.name) } ?: TextScale.NORMAL,
        encyclopediaDomain = EncyclopediaDomain.entries.firstOrNull { it.name == prefs.getString(KEY_DOMAIN, EncyclopediaDomain.BREASTFEEDING.name) } ?: EncyclopediaDomain.BREASTFEEDING,
        contentAutoUpdate = prefs.getBoolean(KEY_CONTENT_AUTO, true),
        contentWifiOnly = prefs.getBoolean(KEY_CONTENT_WIFI_ONLY, true),
        contentVersion = prefs.getInt(KEY_CONTENT_VERSION, 0),
        contentUpdated = prefs.getString(KEY_CONTENT_UPDATED, null),
        contentLastChecked = prefs.getLong(KEY_CONTENT_CHECKED, 0L),
        appAutoUpdate = prefs.getBoolean(KEY_APP_AUTO, true),
        appLastChecked = prefs.getLong(KEY_APP_CHECKED, 0L),
        appCheckedVersion = prefs.getInt(KEY_APP_CHECKED_VERSION, 0),
        appSnoozeVersion = prefs.getInt(KEY_APP_SNOOZE_VERSION, 0),
        appSnoozeUntil = prefs.getLong(KEY_APP_SNOOZE_UNTIL, 0L),
        activeFeedStart = prefs.getLong(KEY_ACTIVE_FEED_START, -1L).takeIf { it > 0L },
        activeFeedSide = Side.fromKey(prefs.getString(KEY_ACTIVE_FEED_SIDE, null)),
        activeFeedBoth = prefs.getBoolean(KEY_ACTIVE_FEED_BOTH, false),
        activeFeedSwitchAt = prefs.getLong(KEY_ACTIVE_FEED_SWITCH_AT, -1L).takeIf { it > 0L },
        activeFeedFirstSide = Side.fromKey(prefs.getString(KEY_ACTIVE_FEED_FIRST_SIDE, null)),
        // Fresh installs (empty prefs) see onboarding once; existing users who already have data skip it.
        onboardingDone = prefs.getBoolean(KEY_ONBOARDING_DONE, prefs.all.isNotEmpty())
    )

    private fun write(s: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, s.reminderEnabled)
            .putInt(KEY_INTERVAL, s.intervalMinutes)
            .putBoolean(KEY_AUTO_SIDE, s.autoSwitchSide)
            .putString(KEY_MANUAL_SIDE, s.manualNextSide.name)
            .putString(KEY_TONE, s.soundTone.name)
            .putBoolean(KEY_VIBRATION, s.vibrationEnabled)
            .putBoolean(KEY_QUIET_ENABLED, s.quietHoursEnabled)
            .putInt(KEY_QUIET_START, s.quietStartMinute)
            .putInt(KEY_QUIET_END, s.quietEndMinute)
            .putLong(KEY_NEXT_REMINDER, s.nextReminderAt ?: -1L)
            .putLong(KEY_SNOOZE_AT, s.snoozeAt ?: -1L)
            .putInt(KEY_SNOOZE_MINUTES, s.snoozeMinutes)
            .putLong(KEY_ANCHOR, s.reminderAnchor ?: -1L)
            .putString(KEY_THEME, s.themeMode.name)
            .putString(KEY_TEXT_SCALE, s.textScale.name)
            .putString(KEY_DOMAIN, s.encyclopediaDomain.name)
            .putBoolean(KEY_CONTENT_AUTO, s.contentAutoUpdate)
            .putBoolean(KEY_CONTENT_WIFI_ONLY, s.contentWifiOnly)
            .putInt(KEY_CONTENT_VERSION, s.contentVersion)
            .putString(KEY_CONTENT_UPDATED, s.contentUpdated)
            .putLong(KEY_CONTENT_CHECKED, s.contentLastChecked)
            .putBoolean(KEY_APP_AUTO, s.appAutoUpdate)
            .putLong(KEY_APP_CHECKED, s.appLastChecked)
            .putInt(KEY_APP_CHECKED_VERSION, s.appCheckedVersion)
            .putInt(KEY_APP_SNOOZE_VERSION, s.appSnoozeVersion)
            .putLong(KEY_APP_SNOOZE_UNTIL, s.appSnoozeUntil)
            .putLong(KEY_ACTIVE_FEED_START, s.activeFeedStart ?: -1L)
            .putString(KEY_ACTIVE_FEED_SIDE, s.activeFeedSide?.name)
            .putBoolean(KEY_ACTIVE_FEED_BOTH, s.activeFeedBoth)
            .putLong(KEY_ACTIVE_FEED_SWITCH_AT, s.activeFeedSwitchAt ?: -1L)
            .putString(KEY_ACTIVE_FEED_FIRST_SIDE, s.activeFeedFirstSide?.name)
            .putBoolean(KEY_ONBOARDING_DONE, s.onboardingDone)
            .apply()
    }

    fun setReminderEnabled(value: Boolean) = update { it.copy(reminderEnabled = value) }
    fun setIntervalMinutes(value: Int) = update { it.copy(intervalMinutes = value.coerceIn(30, 360)) }
    fun setAutoSwitchSide(value: Boolean) = update { it.copy(autoSwitchSide = value) }
    fun setManualNextSide(value: Side) = update { it.copy(manualNextSide = value) }
    fun setSoundTone(value: SoundTone) = update { it.copy(soundTone = value) }
    fun setVibrationEnabled(value: Boolean) = update { it.copy(vibrationEnabled = value) }
    fun setQuietHoursEnabled(value: Boolean) = update { it.copy(quietHoursEnabled = value) }
    fun setQuietHours(startMinute: Int, endMinute: Int) = update {
        it.copy(quietStartMinute = startMinute.coerceIn(0, 1439), quietEndMinute = endMinute.coerceIn(0, 1439))
    }
    fun setNextReminderAt(value: Long?) = update { it.copy(nextReminderAt = value) }
    fun setSnoozeAt(value: Long?) = update { it.copy(snoozeAt = value) }
    fun setSnoozeMinutes(value: Int) = update { it.copy(snoozeMinutes = value) }
    fun setReminderAnchor(value: Long?) = update { it.copy(reminderAnchor = value) }
    fun setThemeMode(value: ThemeMode) = update { it.copy(themeMode = value) }
    fun setTextScale(value: TextScale) = update { it.copy(textScale = value) }
    fun setEncyclopediaDomain(value: EncyclopediaDomain) = update { it.copy(encyclopediaDomain = value) }
    fun setContentAutoUpdate(value: Boolean) = update { it.copy(contentAutoUpdate = value) }
    fun setContentWifiOnly(value: Boolean) = update { it.copy(contentWifiOnly = value) }
    fun setContentCheck(version: Int, updated: String?, checkedAt: Long) = update {
        it.copy(contentVersion = version, contentUpdated = updated, contentLastChecked = checkedAt)
    }
    fun setContentLastChecked(value: Long) = update { it.copy(contentLastChecked = value) }
    fun setAppAutoUpdate(value: Boolean) = update { it.copy(appAutoUpdate = value) }
    fun setAppLastChecked(value: Long, versionCode: Int) = update {
        it.copy(appLastChecked = value, appCheckedVersion = versionCode)
    }
    fun snoozeAppVersion(versionCode: Int, until: Long) = update {
        it.copy(appSnoozeVersion = versionCode, appSnoozeUntil = until)
    }
    fun isAppVersionSnoozed(versionCode: Int, now: Long): Boolean {
        val s = _state.value
        return s.appSnoozeVersion == versionCode && s.appSnoozeUntil > now
    }

    // ---- Live feeding timer (persisted so it survives process death and reboot) ----

    fun startFeeding(at: Long, side: Side) = update {
        it.copy(
            activeFeedStart = at,
            activeFeedSide = side,
            activeFeedBoth = side == Side.BOTH,
            activeFeedSwitchAt = null,
            activeFeedFirstSide = side.takeIf { it != Side.BOTH }
        )
    }

    fun switchFeedingSide(at: Long = System.currentTimeMillis()) = update { s ->
        val current = s.activeFeedSide
        if (s.activeFeedStart == null || current == null || current == Side.BOTH) {
            s
        } else {
            s.copy(
                activeFeedSide = FeedingTimer.otherSide(current),
                activeFeedBoth = true,
                // Keep the first switch time: it separates the first side's minutes from the rest.
                activeFeedSwitchAt = s.activeFeedSwitchAt ?: at
            )
        }
    }

    fun clearFeeding() = update {
        it.copy(
            activeFeedStart = null, activeFeedSide = null, activeFeedBoth = false,
            activeFeedSwitchAt = null, activeFeedFirstSide = null
        )
    }

    fun setOnboardingDone(value: Boolean) = update { it.copy(onboardingDone = value) }

    companion object {
        const val PREFS_NAME = "susui_prefs"
        private const val KEY_REMINDER_ENABLED = "reminderEnabled"
        private const val KEY_INTERVAL = "intervalMinutes"
        private const val KEY_AUTO_SIDE = "autoSwitchSide"
        private const val KEY_MANUAL_SIDE = "manualNextSide"
        private const val KEY_TONE = "soundTone"
        private const val KEY_VIBRATION = "vibrationEnabled"
        private const val KEY_QUIET_ENABLED = "quietHoursEnabled"
        private const val KEY_QUIET_START = "quietStartMinute"
        private const val KEY_QUIET_END = "quietEndMinute"
        private const val KEY_NEXT_REMINDER = "nextReminderAt"
        private const val KEY_SNOOZE_AT = "snoozeAt"
        private const val KEY_SNOOZE_MINUTES = "snoozeMinutes"
        private const val KEY_ANCHOR = "reminderAnchor"
        private const val KEY_THEME = "themeMode"
        private const val KEY_TEXT_SCALE = "textScale"
        private const val KEY_DOMAIN = "encyclopediaDomain"
        private const val KEY_CONTENT_AUTO = "contentAutoUpdate"
        private const val KEY_CONTENT_WIFI_ONLY = "contentWifiOnly"
        private const val KEY_CONTENT_VERSION = "contentVersion"
        private const val KEY_CONTENT_UPDATED = "contentUpdated"
        private const val KEY_CONTENT_CHECKED = "contentLastChecked"
        private const val KEY_APP_AUTO = "appAutoUpdate"
        private const val KEY_APP_CHECKED = "appLastChecked"
        private const val KEY_APP_CHECKED_VERSION = "appCheckedVersion"
        private const val KEY_APP_SNOOZE_VERSION = "appSnoozeVersion"
        private const val KEY_APP_SNOOZE_UNTIL = "appSnoozeUntil"
        private const val KEY_ACTIVE_FEED_START = "activeFeedStart"
        private const val KEY_ACTIVE_FEED_SIDE = "activeFeedSide"
        private const val KEY_ACTIVE_FEED_BOTH = "activeFeedBoth"
        private const val KEY_ACTIVE_FEED_SWITCH_AT = "activeFeedSwitchAt"
        private const val KEY_ACTIVE_FEED_FIRST_SIDE = "activeFeedFirstSide"
        private const val KEY_ONBOARDING_DONE = "onboardingDone"
    }
}
