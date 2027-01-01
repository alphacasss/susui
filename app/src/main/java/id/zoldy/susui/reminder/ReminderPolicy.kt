package id.zoldy.susui.reminder

import id.zoldy.susui.data.Side
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class AlarmFlavor { MAIN, SNOOZE }

enum class AlertMode { LOUD, QUIET }

/** Pure reminder, formatting, and copy rules. No Android imports so every rule is JVM-testable. */
object ReminderPolicy {
    const val SNOOZE_MINUTES = 15
    val SNOOZE_OPTIONS_MINUTES = listOf(10, 15, 30, 60)
    const val MIN_INTERVAL_MINUTES = 30
    const val MAX_INTERVAL_MINUTES = 360
    const val INTERVAL_STEP_MINUTES = 15
    const val ALARM_DELAY_MS = 3_000L
    const val BOOT_MISSED_DELAY_MS = 15_000L
    const val MINUTE_MS = 60_000L

    private val ID_LOCALE = Locale.forLanguageTag("id-ID")

    fun computeNextReminder(lastFeedingStart: Long?, now: Long, intervalMinutes: Int): Long {
        val intervalMs = intervalMinutes.coerceAtLeast(1) * MINUTE_MS
        val candidate = (lastFeedingStart ?: now) + intervalMs
        return if (candidate > now) candidate else now + intervalMs
    }

    fun oppositeSide(side: Side): Side = when (side) {
        Side.LEFT -> Side.RIGHT
        Side.RIGHT -> Side.LEFT
        Side.BOTH -> Side.BOTH
    }

    fun suggestNextSide(autoSwitch: Boolean, manualSide: Side, latestSide: Side?): Side {
        if (!autoSwitch) return manualSide
        return when (latestSide) {
            null -> Side.LEFT
            Side.LEFT -> Side.RIGHT
            Side.RIGHT -> Side.LEFT
            Side.BOTH -> Side.BOTH
        }
    }

    fun isInQuietHours(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean {
        if (startMinute == endMinute) return false
        val minute = Math.floorMod(minuteOfDay, 24 * 60)
        val start = Math.floorMod(startMinute, 24 * 60)
        val end = Math.floorMod(endMinute, 24 * 60)
        return if (start < end) minute >= start && minute < end
        else minute >= start || minute < end
    }

    fun coerceInterval(minutes: Int): Int {
        val clamped = minutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)
        val rounded = ((clamped + INTERVAL_STEP_MINUTES / 2) / INTERVAL_STEP_MINUTES) * INTERVAL_STEP_MINUTES
        return rounded.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)
    }

    fun progressTowardNext(startedAt: Long, nextAt: Long, now: Long): Float {
        val span = nextAt - startedAt
        if (span <= 0L) return 0f
        return ((now - startedAt).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun countdownText(remainingMs: Long): String {
        if (remainingMs <= 0L) return "00:00"
        if (remainingMs < 3_600_000L) {
            val totalSeconds = remainingMs / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return "%02d:%02d".format(Locale.US, minutes, seconds)
        }
        val totalMinutes = remainingMs / MINUTE_MS
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (minutes == 0L) "$hours j" else "$hours j $minutes m"
    }

    fun formatDurationMinutes(totalMinutes: Long): String {
        val safe = totalMinutes.coerceAtLeast(0L)
        val hours = safe / 60L
        val minutes = safe % 60L
        return when {
            hours == 0L -> "$minutes m"
            minutes == 0L -> "$hours j"
            else -> "$hours j $minutes m"
        }
    }

    fun formatClock(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).format(DateTimeFormatter.ofPattern("HH.mm", ID_LOCALE))

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val minute = Math.floorMod(minuteOfDay, 24 * 60)
        return "%02d.%02d".format(Locale.US, minute / 60, minute % 60)
    }

    fun formatFullDate(
        epochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone)
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val pattern = if (date.year == today.year) "EEEE, d MMMM" else "EEEE, d MMMM yyyy"
        return date.format(DateTimeFormatter.ofPattern(pattern, ID_LOCALE))
    }

    fun dayLabel(day: LocalDate, today: LocalDate, locale: Locale = ID_LOCALE): String = when {
        day == today -> "Hari ini"
        day == today.minusDays(1) -> "Kemarin"
        day.year == today.year -> day.format(DateTimeFormatter.ofPattern("d MMM", locale))
        else -> day.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
    }

    fun resolveRecordTime(now: Long, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        var chosen = today.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
        if (chosen > now + MINUTE_MS) chosen -= 24L * 60L * 60L * 1000L
        return chosen
    }

    /** Whole minutes elapsed since [lastFeedingStart], floored, never negative. Null when there is no record. */
    fun elapsedMinutes(lastFeedingStart: Long?, now: Long): Long? {
        if (lastFeedingStart == null) return null
        return ((now - lastFeedingStart).coerceAtLeast(0L) / MINUTE_MS)
    }

    fun elapsedText(lastFeedingStart: Long?, now: Long): String? {
        val minutes = elapsedMinutes(lastFeedingStart, now) ?: return null
        return if (minutes < 1L) "Baru saja" else formatDurationMinutes(minutes)
    }

    fun sidePhrase(side: Side): String = when (side) {
        Side.LEFT -> "Sisi kiri berikutnya."
        Side.RIGHT -> "Sisi kanan berikutnya."
        Side.BOTH -> "Kedua sisi berikutnya."
    }

    fun notificationTitle(snoozeFired: Boolean): String =
        if (snoozeFired) "Tunda selesai — waktunya menyusui, Bunda" else "Waktunya menyusui, Bunda"

    fun notificationBody(lastFeedingStart: Long?, now: Long, nextSide: Side): String {
        val elapsed = elapsedText(lastFeedingStart, now)
        return if (elapsed == null || elapsed == "Baru saja") {
            "Sudah waktunya menyusui lagi. ${sidePhrase(nextSide)}"
        } else {
            "Sudah $elapsed sejak catatan terakhir. ${sidePhrase(nextSide)}"
        }
    }

    fun alarmMode(minuteOfDay: Int, quietEnabled: Boolean, quietStart: Int, quietEnd: Int): AlertMode =
        if (quietEnabled && isInQuietHours(minuteOfDay, quietStart, quietEnd)) AlertMode.QUIET else AlertMode.LOUD

    fun fullScreenAllowed(mode: AlertMode, canUseFullScreen: Boolean): Boolean =
        mode == AlertMode.LOUD && canUseFullScreen

    fun wakeLockNeeded(mode: AlertMode): Boolean = mode == AlertMode.LOUD

    fun minuteOfDay(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Int {
        val time = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
        return time.hour * 60 + time.minute
    }

    fun intervalLabel(minutes: Int): String = formatDurationMinutes(minutes.toLong())

    /** Only the offered durations (10/15/30/60) are accepted; anything else falls back to 15 minutes. */
    fun normalizeSnooze(minutes: Int): Int =
        if (minutes in SNOOZE_OPTIONS_MINUTES) minutes else SNOOZE_MINUTES

    fun snoozeLabel(minutes: Int): String = "Tunda ${normalizeSnooze(minutes)} mnt"

    fun percent(progress: Float): Int = (progress.coerceIn(0f, 1f) * 100f).roundToInt()
}
