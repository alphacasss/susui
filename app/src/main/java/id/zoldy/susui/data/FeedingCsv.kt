package id.zoldy.susui.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Exports feeding records as CSV for a midwife or doctor. Pure JVM so it is unit-testable. */
object FeedingCsv {
    const val HEADER = "Tanggal,Waktu mulai,Sisi,Durasi (menit),Waktu selesai,Menit kiri,Menit kanan,Memo"
    const val BOM = "\uFEFF"

    private val DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)
    private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    /** RFC 4180 field escaping: quote the field when it contains a comma, quote, or line break. */
    fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    /**
     * CSV text (without BOM), oldest record first, CRLF line endings, trailing CRLF after the last
     * row. Durasi and Waktu selesai are left empty when the record has no duration.
     */
    fun encode(records: List<FeedingRecord>, zone: ZoneId = ZoneId.systemDefault()): String {
        val builder = StringBuilder()
        builder.append(HEADER).append("\r\n")
        records.sortedWith(compareBy<FeedingRecord> { it.startTime }.thenBy { it.id }).forEach { record ->
            val start = Instant.ofEpochMilli(record.startTime).atZone(zone)
            val duration = record.durationMinutes
            val end = duration?.let { TIME.format(start.plusMinutes(it.toLong())) }.orEmpty()
            builder.append(escape(DATE.format(start))).append(',')
                .append(TIME.format(start)).append(',')
                .append(escape(record.side.label)).append(',')
                .append(duration?.toString().orEmpty()).append(',')
                .append(end).append(',')
                .append(record.leftMinutes?.toString().orEmpty()).append(',')
                .append(record.rightMinutes?.toString().orEmpty()).append(',')
                .append(escape(record.note.orEmpty())).append("\r\n")
        }
        return builder.toString()
    }

    /** File name offered by the system document picker, e.g. susui-catatan-2027-01-01-1430.csv. */
    fun suggestedFileName(exportedAt: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val stamp = Instant.ofEpochMilli(exportedAt).atZone(zone)
        return "susui-catatan-${DATE.format(stamp)}-${TIME.format(stamp).replace(":", "")}.csv"
    }
}
