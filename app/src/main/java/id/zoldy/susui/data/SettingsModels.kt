package id.zoldy.susui.data

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class TextScale(val label: String, val description: String, val factor: Float) {
    SMALL("Kecil", "0,9×", 0.9f),
    NORMAL("Normal", "1,0×", 1.0f),
    LARGE("Besar", "1,15×", 1.15f),
    XL("Sangat besar", "1,3×", 1.3f)
}

enum class SoundTone(val label: String) {
    SOFT("Lembut"),
    BRIGHT("Nyaring")
}

enum class EncyclopediaDomain(val key: String, val label: String) {
    BREASTFEEDING("breastfeeding", "Menyusui"),
    NEWBORN("newborn", "Newborn")
}

data class AppSettings(
    val reminderEnabled: Boolean = true,
    val intervalMinutes: Int = 150,
    val autoSwitchSide: Boolean = true,
    val manualNextSide: Side = Side.LEFT,
    val soundTone: SoundTone = SoundTone.SOFT,
    val vibrationEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinute: Int = 22 * 60,
    val quietEndMinute: Int = 5 * 60,
    val nextReminderAt: Long? = null,
    val snoozeAt: Long? = null,
    val snoozeMinutes: Int = 15,
    val reminderAnchor: Long? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScale: TextScale = TextScale.NORMAL,
    val encyclopediaDomain: EncyclopediaDomain = EncyclopediaDomain.BREASTFEEDING,
    val contentAutoUpdate: Boolean = true,
    val contentWifiOnly: Boolean = true,
    val contentVersion: Int = 0,
    val contentUpdated: String? = null,
    val contentLastChecked: Long = 0L,
    val appAutoUpdate: Boolean = true,
    val appLastChecked: Long = 0L,
    /** Version code that performed [appLastChecked]; a newly installed version checks immediately. */
    val appCheckedVersion: Int = 0,
    val appSnoozeVersion: Int = 0,
    val appSnoozeUntil: Long = 0L,
    val activeFeedStart: Long? = null,
    val activeFeedSide: Side? = null,
    val activeFeedBoth: Boolean = false,
    /** First moment the running timer switched sides, used to split minutes into left/right. */
    val activeFeedSwitchAt: Long? = null,
    /** Side the running timer started on (null when it started on BOTH or no timer is running). */
    val activeFeedFirstSide: Side? = null,
    val onboardingDone: Boolean = true
)
