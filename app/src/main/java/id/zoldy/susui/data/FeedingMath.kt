package id.zoldy.susui.data

import id.zoldy.susui.reminder.ReminderPolicy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DaySummary(val count: Int, val totalMinutes: Int, val lastStart: Long?)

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
