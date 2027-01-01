package id.zoldy.susui.reminder

import id.zoldy.susui.data.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderPolicyTest {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute, second).atZone(zone).toInstant().toEpochMilli()

    private val now = at(2027, 1, 1, 8, 53)
    private val intervalMs = 150 * 60_000L

    @Test fun computeNextReminder_withoutRecord_countsFromNow() {
        assertEquals(now + intervalMs, ReminderPolicy.computeNextReminder(null, now, 150))
    }

    @Test fun computeNextReminder_recentFeed_countsFromFeedStart() {
        val feed = now - 10 * 60_000L
        assertEquals(feed + intervalMs, ReminderPolicy.computeNextReminder(feed, now, 150))
    }

    @Test fun computeNextReminder_staleFeed_neverSchedulesInPast() {
        val stale = now - 4 * 60 * 60_000L
        assertEquals(now + intervalMs, ReminderPolicy.computeNextReminder(stale, now, 150))
    }

    @Test fun computeNextReminder_exactBoundary_movesToNextInterval() {
        val feed = now - intervalMs
        assertEquals(now + intervalMs, ReminderPolicy.computeNextReminder(feed, now, 150))
    }

    @Test fun computeNextReminder_futureStart_keepsFeedAnchor() {
        val future = now + 20 * 60_000L
        assertEquals(future + intervalMs, ReminderPolicy.computeNextReminder(future, now, 150))
    }

    @Test fun suggestNextSide_autoSwitches() {
        assertEquals(Side.RIGHT, ReminderPolicy.suggestNextSide(true, Side.LEFT, Side.LEFT))
        assertEquals(Side.LEFT, ReminderPolicy.suggestNextSide(true, Side.RIGHT, Side.RIGHT))
        assertEquals(Side.BOTH, ReminderPolicy.suggestNextSide(true, Side.LEFT, Side.BOTH))
        assertEquals(Side.LEFT, ReminderPolicy.suggestNextSide(true, Side.RIGHT, null))
    }

    @Test fun suggestNextSide_manualOverrides() {
        assertEquals(Side.BOTH, ReminderPolicy.suggestNextSide(false, Side.BOTH, Side.LEFT))
        assertEquals(Side.RIGHT, ReminderPolicy.suggestNextSide(false, Side.RIGHT, Side.RIGHT))
    }

    @Test fun oppositeSide_flipsLeftRightAndKeepsBoth() {
        assertEquals(Side.RIGHT, ReminderPolicy.oppositeSide(Side.LEFT))
        assertEquals(Side.LEFT, ReminderPolicy.oppositeSide(Side.RIGHT))
        assertEquals(Side.BOTH, ReminderPolicy.oppositeSide(Side.BOTH))
    }

    @Test fun quietHours_overnightRange() {
        assertTrue(ReminderPolicy.isInQuietHours(23 * 60, 22 * 60, 5 * 60))
        assertTrue(ReminderPolicy.isInQuietHours(4 * 60 + 59, 22 * 60, 5 * 60))
        assertTrue(ReminderPolicy.isInQuietHours(22 * 60, 22 * 60, 5 * 60))
        assertFalse(ReminderPolicy.isInQuietHours(5 * 60, 22 * 60, 5 * 60))
        assertFalse(ReminderPolicy.isInQuietHours(21 * 60 + 59, 22 * 60, 5 * 60))
        assertFalse(ReminderPolicy.isInQuietHours(12 * 60, 22 * 60, 5 * 60))
    }

    @Test fun quietHours_dayRangeAndEqualEndpoints() {
        assertTrue(ReminderPolicy.isInQuietHours(13 * 60, 12 * 60, 14 * 60))
        assertFalse(ReminderPolicy.isInQuietHours(14 * 60, 12 * 60, 14 * 60))
        assertFalse(ReminderPolicy.isInQuietHours(13 * 60, 12 * 60, 12 * 60))
        assertFalse(ReminderPolicy.isInQuietHours(0, 0, 0))
    }

    @Test fun countdownText_formatsSecondsMinutesAndHours() {
        assertEquals("01:42", ReminderPolicy.countdownText(102_000L))
        assertEquals("00:00", ReminderPolicy.countdownText(0L))
        assertEquals("00:00", ReminderPolicy.countdownText(-5_000L))
        assertEquals("01:01", ReminderPolicy.countdownText(61_000L))
        assertEquals("59:59", ReminderPolicy.countdownText(3_599_000L))
        assertEquals("1 j", ReminderPolicy.countdownText(3_600_000L))
        assertEquals("1 j 42 m", ReminderPolicy.countdownText(6_120_000L))
        assertEquals("2 j 30 m", ReminderPolicy.countdownText(150 * 60_000L))
    }

    @Test fun formatDurationMinutes_switchesUnits() {
        assertEquals("45 m", ReminderPolicy.formatDurationMinutes(45))
        assertEquals("2 j 30 m", ReminderPolicy.formatDurationMinutes(150))
        assertEquals("2 j", ReminderPolicy.formatDurationMinutes(120))
        assertEquals("0 m", ReminderPolicy.formatDurationMinutes(0))
        assertEquals("0 m", ReminderPolicy.formatDurationMinutes(-4))
    }

    @Test fun formatClock_usesDotsAnd24Hours() {
        assertEquals("11.23", ReminderPolicy.formatClock(at(2027, 1, 1, 11, 23), zone))
        assertEquals("00.05", ReminderPolicy.formatClock(at(2027, 1, 1, 0, 5), zone))
        assertEquals("22.00", ReminderPolicy.formatMinuteOfDay(22 * 60))
    }

    @Test fun formatFullDate_indonesianWithOptionalYear() {
        val jan1 = at(2027, 1, 1, 9, 0)
        assertEquals(
            "Jumat, 1 Januari 2027",
            ReminderPolicy.formatFullDate(jan1, zone, LocalDate.of(2028, 1, 1))
        )
        assertEquals(
            "Jumat, 1 Januari",
            ReminderPolicy.formatFullDate(jan1, zone, LocalDate.of(2027, 6, 1))
        )
    }

    @Test fun dayLabel_todayYesterdaySameYearAndOtherYear() {
        val today = LocalDate.of(2027, 1, 1)
        assertEquals("Hari ini", ReminderPolicy.dayLabel(today, today))
        assertEquals("Kemarin", ReminderPolicy.dayLabel(LocalDate.of(2026, 12, 31), today))
        assertEquals("30 Des 2026", ReminderPolicy.dayLabel(LocalDate.of(2026, 12, 30), today))
        assertEquals("30 Des", ReminderPolicy.dayLabel(LocalDate.of(2027, 12, 30), today))
        assertEquals("30 Des 2026", ReminderPolicy.dayLabel(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 1)))
    }

    @Test fun resolveRecordTime_lateEveningRollsToYesterday() {
        val justAfterMidnight = at(2027, 1, 1, 0, 30)
        assertEquals(at(2026, 12, 31, 23, 10), ReminderPolicy.resolveRecordTime(justAfterMidnight, 23, 10, zone))
        assertEquals(at(2027, 1, 1, 0, 25), ReminderPolicy.resolveRecordTime(justAfterMidnight, 0, 25, zone))
        assertEquals(at(2026, 12, 31, 0, 32), ReminderPolicy.resolveRecordTime(justAfterMidnight, 0, 32, zone))
        assertEquals(at(2027, 1, 1, 0, 31), ReminderPolicy.resolveRecordTime(justAfterMidnight, 0, 31, zone))
    }

    @Test fun progressTowardNext_isClamped() {
        assertEquals(0.68f, ReminderPolicy.progressTowardNext(0L, 100L, 68L), 0.0001f)
        assertEquals(1f, ReminderPolicy.progressTowardNext(0L, 100L, 250L), 0.0001f)
        assertEquals(0f, ReminderPolicy.progressTowardNext(100L, 100L, 150L), 0.0001f)
        assertEquals(0f, ReminderPolicy.progressTowardNext(100L, 50L, 60L), 0.0001f)
        assertEquals(0f, ReminderPolicy.progressTowardNext(0L, 100L, -10L), 0.0001f)
    }

    @Test fun coerceInterval_roundsToStepAndClamps() {
        assertEquals(30, ReminderPolicy.coerceInterval(5))
        assertEquals(30, ReminderPolicy.coerceInterval(37))
        assertEquals(45, ReminderPolicy.coerceInterval(38))
        assertEquals(150, ReminderPolicy.coerceInterval(150))
        assertEquals(360, ReminderPolicy.coerceInterval(999))
    }

    @Test fun elapsedText_handlesNoRecordFreshAndHours() {
        assertNull(ReminderPolicy.elapsedText(null, now))
        assertEquals("Baru saja", ReminderPolicy.elapsedText(now - 30_000L, now))
        assertEquals("2 j 30 m", ReminderPolicy.elapsedText(now - 150 * 60_000L, now))
        assertEquals("Baru saja", ReminderPolicy.elapsedText(now + 60_000L, now))
    }

    @Test fun notificationCopy_matchesDesign() {
        val feed = now - 150 * 60_000L
        assertEquals(
            "Sudah 2 j 30 m sejak catatan terakhir. Sisi kanan berikutnya.",
            ReminderPolicy.notificationBody(feed, now, Side.RIGHT)
        )
        assertEquals(
            "Sudah waktunya menyusui lagi. Sisi kiri berikutnya.",
            ReminderPolicy.notificationBody(null, now, Side.LEFT)
        )
        assertEquals(
            "Sudah waktunya menyusui lagi. Sisi kiri berikutnya.",
            ReminderPolicy.notificationBody(now - 20_000L, now, Side.LEFT)
        )
        assertEquals("Waktunya menyusui, Bunda", ReminderPolicy.notificationTitle(false))
        assertEquals("Tunda selesai — waktunya menyusui, Bunda", ReminderPolicy.notificationTitle(true))
    }

    @Test fun alarmMode_quietHoursAndFullScreenTruthTable() {
        assertEquals(AlertMode.QUIET, ReminderPolicy.alarmMode(23 * 60, true, 22 * 60, 5 * 60))
        assertEquals(AlertMode.LOUD, ReminderPolicy.alarmMode(23 * 60, false, 22 * 60, 5 * 60))
        assertEquals(AlertMode.LOUD, ReminderPolicy.alarmMode(6 * 60, true, 22 * 60, 5 * 60))
        assertFalse(ReminderPolicy.fullScreenAllowed(AlertMode.QUIET, true))
        assertTrue(ReminderPolicy.fullScreenAllowed(AlertMode.LOUD, true))
        assertFalse(ReminderPolicy.fullScreenAllowed(AlertMode.LOUD, false))
        assertFalse(ReminderPolicy.wakeLockNeeded(AlertMode.QUIET))
        assertTrue(ReminderPolicy.wakeLockNeeded(AlertMode.LOUD))
    }

    @Test fun snoozeOptions_acceptOnlyOfferedDurations() {
        assertEquals(listOf(10, 15, 30, 60), ReminderPolicy.SNOOZE_OPTIONS_MINUTES)
        assertEquals(10, ReminderPolicy.normalizeSnooze(10))
        assertEquals(15, ReminderPolicy.normalizeSnooze(15))
        assertEquals(30, ReminderPolicy.normalizeSnooze(30))
        assertEquals(60, ReminderPolicy.normalizeSnooze(60))
        assertEquals(15, ReminderPolicy.normalizeSnooze(0))
        assertEquals(15, ReminderPolicy.normalizeSnooze(20))
        assertEquals(15, ReminderPolicy.normalizeSnooze(-5))
        assertEquals("Tunda 30 mnt", ReminderPolicy.snoozeLabel(30))
        assertEquals("Tunda 15 mnt", ReminderPolicy.snoozeLabel(999))
    }

    @Test fun minuteOfDay_readsLocalTime() {
        assertEquals(8 * 60 + 53, ReminderPolicy.minuteOfDay(now, zone))
    }
}
