package id.zoldy.susui.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class FeedingMathTest {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2027, 1, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private val records = listOf(
        FeedingRecord(id = 1, startTime = at(1, 8, 0), side = Side.LEFT, durationMinutes = 15),
        FeedingRecord(id = 2, startTime = at(1, 11, 0), side = Side.RIGHT, durationMinutes = null),
        FeedingRecord(id = 3, startTime = at(1, 14, 0), side = Side.BOTH, durationMinutes = 20),
        FeedingRecord(id = 4, startTime = at(2, 1, 0), side = Side.LEFT, durationMinutes = 12),
        FeedingRecord(id = 5, startTime = at(2, 5, 0), side = Side.RIGHT, durationMinutes = 18)
    )

    @Test fun groupByDay_newestFirstWithSummary() {
        val groups = FeedingMath.groupByDay(records.shuffled(), LocalDate.of(2027, 1, 2), zone)
        assertEquals(listOf("Hari ini", "Kemarin"), groups.map { it.label })
        val today = groups[0]
        assertEquals(2, today.summary.count)
        assertEquals(30, today.summary.totalMinutes)
        assertEquals(at(2, 5, 0), today.summary.lastStart)
        assertEquals(listOf(5L, 4L), today.records.map { it.id })
        val yesterday = groups[1]
        assertEquals(3, yesterday.summary.count)
        assertEquals(35, yesterday.summary.totalMinutes)
        assertEquals(at(1, 14, 0), yesterday.summary.lastStart)
        assertEquals(listOf(3L, 2L, 1L), yesterday.records.map { it.id })
    }

    @Test fun groupByDay_emptyGivesEmptyList() {
        assertEquals(emptyList<DayGroup>(), FeedingMath.groupByDay(emptyList(), LocalDate.of(2027, 1, 2), zone))
    }

    @Test fun summaryForDay_withoutRecordsIsZeroAndNullLastStart() {
        val summary = FeedingMath.summaryForDay(emptyList(), at(2, 9), zone)
        assertEquals(0, summary.count)
        assertEquals(0, summary.totalMinutes)
        assertNull(summary.lastStart)
    }

    @Test fun todayRecords_filtersAndSortsNewestFirst() {
        val today = FeedingMath.todayRecords(records, at(2, 9), zone)
        assertEquals(listOf(5L, 4L), today.map { it.id })
    }

    @Test fun dayLabel_forOlderDayUsesShortDate() {
        val groups = FeedingMath.groupByDay(records, LocalDate.of(2027, 1, 10), zone)
        assertEquals(listOf("2 Jan", "1 Jan"), groups.map { it.label })
    }

    @Test fun weekRecap_bucketsLastSevenDaysOldestFirst() {
        val now = at(2, 9)
        val recap = FeedingMath.weekRecap(records, now, zone)
        assertEquals(7, recap.days.size)
        // 2 Jan 2027 is a Saturday, so the window runs Min 27 Dec .. Sab 2 Jan.
        assertEquals(listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"), recap.days.map { it.label })
        assertEquals(LocalDate.of(2026, 12, 27), recap.days.first().day)
        assertEquals(LocalDate.of(2027, 1, 2), recap.days.last().day)
        assertEquals(5, recap.totalCount)
        assertEquals(65, recap.totalMinutes)
        assertEquals(2, recap.activeDays)
        assertEquals(9, recap.averageMinutesPerDay) // 65 / 7 = 9.29 -> 9
        assertEquals(35, recap.maxMinutes)
        val yesterday = recap.days[5]
        assertEquals(3, yesterday.count)
        assertEquals(35, yesterday.totalMinutes)
        val today = recap.days[6]
        assertEquals(2, today.count)
        assertEquals(30, today.totalMinutes)
    }

    @Test fun weekRecap_ignoresRecordsOutsideWindowAndMissingDurations() {
        val now = at(20, 12)
        val outside = records + FeedingRecord(id = 99, startTime = at(3, 8), side = Side.LEFT, durationMinutes = 40)
        val recap = FeedingMath.weekRecap(outside, now, zone)
        assertEquals(0, recap.totalCount)
        assertEquals(0, recap.totalMinutes)
        assertEquals(0, recap.activeDays)
        assertEquals(0, recap.averageMinutesPerDay)
        assertEquals(0, recap.maxMinutes)
        assertTrue(recap.days.all { it.count == 0 && it.totalMinutes == 0 })

        val undated = listOf(FeedingRecord(id = 1, startTime = at(20, 6), side = Side.LEFT, durationMinutes = null))
        val one = FeedingMath.weekRecap(undated, now, zone)
        assertEquals(1, one.totalCount)
        assertEquals(0, one.totalMinutes)
        assertEquals(1, one.activeDays)
    }

    @Test fun recordsInLastDays_keepsWindowInclusiveOfTodayAndOrdersNewestFirst() {
        val now = at(20, 12)
        val old = FeedingRecord(id = 90, startTime = at(1, 9), side = Side.LEFT, durationMinutes = 10)
        val edge = FeedingRecord(id = 91, startTime = at(14, 0), side = Side.RIGHT, durationMinutes = 15) // 6 days before the 20th
        val future = FeedingRecord(id = 92, startTime = at(21, 8), side = Side.LEFT, durationMinutes = 5)
        val todayRec = FeedingRecord(id = 93, startTime = at(20, 9), side = Side.LEFT, durationMinutes = 20)
        val all = records + listOf(old, edge, future, todayRec)

        val week = FeedingMath.recordsInLastDays(all, now, zone, 7)
        assertTrue(week.any { it.id == edge.id })
        assertTrue(week.none { it.id == old.id || it.id == future.id })
        assertEquals(week.map { it.startTime }.sortedDescending(), week.map { it.startTime })

        val month = FeedingMath.recordsInLastDays(all, now, zone, 30)
        assertTrue(month.any { it.id == old.id })
        assertTrue(month.none { it.id == future.id })

        val today = FeedingMath.recordsInLastDays(all, now, zone, 1)
        assertTrue(today.all { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() == LocalDate.of(2027, 1, 20) })
        assertEquals(listOf(93L), today.map { it.id })
    }

    @Test fun weekRecap_sumsPerSideMinutesInsideWindowOnly() {
        val now = at(20, 12)
        val inWindow = FeedingRecord(id = 94, startTime = at(20, 9), side = Side.BOTH, durationMinutes = 20, leftMinutes = 8, rightMinutes = 12)
        val noSplit = FeedingRecord(id = 95, startTime = at(19, 9), side = Side.LEFT, durationMinutes = 10)
        val outside = FeedingRecord(id = 96, startTime = at(1, 9), side = Side.BOTH, durationMinutes = 30, leftMinutes = 30, rightMinutes = 0)
        val recap = FeedingMath.weekRecap(listOf(inWindow, noSplit, outside), now, zone)
        assertEquals(8, recap.leftMinutes)
        assertEquals(12, recap.rightMinutes)
    }
}
