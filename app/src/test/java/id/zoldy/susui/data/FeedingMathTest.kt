package id.zoldy.susui.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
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
}
