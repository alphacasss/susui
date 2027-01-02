package id.zoldy.susui.data

import id.zoldy.susui.reminder.ReminderPolicy
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class DaySummary(val count: Int, val totalMinutes: Int, val lastStart: Long?)

/** One bar of the 7-day recap: totals for a single calendar day. */
data class DayRecap(
    val day: LocalDate,
    val label: String,
    val count: Int,
    val totalMinutes: Int
)

/** Seven calendar days ending today, oldest first, for the History recap card. */
data class WeekRecap(
    val days: List<DayRecap>,
    val totalCount: Int,
    val totalMinutes: Int,
    val activeDays: Int,
    val averageMinutesPerDay: Int,
    val maxMinutes: Int,
    /** Sum of per-side minutes over records that have a timer side split. */
    val leftMinutes: Int = 0,
    val rightMinutes: Int = 0
)

data class DayGroup(
    val day: LocalDate,
    val label: String,
    val summary: DaySummary,
    val records: List<FeedingRecord>
)

object FeedingMath {
    fun localDate(epochMillis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    fun sortedNewestFirst(records: List<FeedingRecord>): List<FeedingRecord> =
        records.sortedWith(compareByDescending<FeedingRecord> { it.startTime }.thenByDescending { it.id })

    fun todayRecords(records: List<FeedingRecord>, now: Long, zone: ZoneId = ZoneId.systemDefault()): List<FeedingRecord> {
        val today = localDate(now, zone)
        return sortedNewestFirst(records.filter { localDate(it.startTime, zone) == today })
    }

    fun summaryForDay(records: List<FeedingRecord>, now: Long, zone: ZoneId = ZoneId.systemDefault()): DaySummary {
        val today = localDate(now, zone)
        return summarize(records.filter { localDate(it.startTime, zone) == today })
    }

    fun summarize(records: List<FeedingRecord>): DaySummary = DaySummary(
        count = records.size,
        totalMinutes = records.sumOf { it.durationMinutes ?: 0 },
        lastStart = records.maxOfOrNull { it.startTime }
    )

    fun dayOfWeekShort(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Sen"
        DayOfWeek.TUESDAY -> "Sel"
        DayOfWeek.WEDNESDAY -> "Rab"
        DayOfWeek.THURSDAY -> "Kam"
        DayOfWeek.FRIDAY -> "Jum"
        DayOfWeek.SATURDAY -> "Sab"
        DayOfWeek.SUNDAY -> "Min"
    }

    /**
     * Last [days] days ending on the day of [now] (oldest first). Records outside the window are
     * ignored; records without a duration count toward sessions but add 0 minutes.
     */
    fun weekRecap(
        records: List<FeedingRecord>,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        days: Int = 7
    ): WeekRecap {
        val span = days.coerceAtLeast(1)
        val today = localDate(now, zone)
        val first = today.minusDays((span - 1).toLong())
        val byDay = records.groupBy { localDate(it.startTime, zone) }
        val dayRecaps = (0 until span).map { offset ->
            val day = first.plusDays(offset.toLong())
            val dayRecords = byDay[day].orEmpty()
            DayRecap(
                day = day,
                label = dayOfWeekShort(day.dayOfWeek),
                count = dayRecords.size,
                totalMinutes = dayRecords.sumOf { it.durationMinutes ?: 0 }
            )
        }
        val totalMinutes = dayRecaps.sumOf { it.totalMinutes }
        val inWindow = dayRecaps.flatMap { byDay[it.day].orEmpty() }
        return WeekRecap(
            days = dayRecaps,
            totalCount = dayRecaps.sumOf { it.count },
            totalMinutes = totalMinutes,
            activeDays = dayRecaps.count { it.count > 0 },
            averageMinutesPerDay = (totalMinutes.toDouble() / span).roundToInt(),
            maxMinutes = dayRecaps.maxOfOrNull { it.totalMinutes } ?: 0,
            leftMinutes = inWindow.sumOf { it.leftMinutes ?: 0 },
            rightMinutes = inWindow.sumOf { it.rightMinutes ?: 0 }
        )
    }

    /**
     * Records whose local date falls within the last [days] days ending today (inclusive), newest
     * first. Used by the History date-range filter.
     */
    fun recordsInLastDays(
        records: List<FeedingRecord>,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        days: Int = 7
    ): List<FeedingRecord> {
        val span = days.coerceAtLeast(1)
        val today = localDate(now, zone)
        val first = today.minusDays((span - 1).toLong())
        return sortedNewestFirst(
            records.filter {
                val day = localDate(it.startTime, zone)
                !day.isBefore(first) && !day.isAfter(today)
            }
        )
    }

    fun groupByDay(
        records: List<FeedingRecord>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<DayGroup> {
        val grouped = records.groupBy { localDate(it.startTime, zone) }
        return grouped.keys.sortedDescending().map { day ->
            val dayRecords = sortedNewestFirst(grouped.getValue(day))
            DayGroup(
                day = day,
                label = ReminderPolicy.dayLabel(day, today),
                summary = summarize(dayRecords),
                records = dayRecords
            )
        }
    }
}
