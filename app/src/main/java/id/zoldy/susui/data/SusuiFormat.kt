package id.zoldy.susui.data

import id.zoldy.susui.encyclopedia.Article
import id.zoldy.susui.encyclopedia.ArticleSection
import id.zoldy.susui.reminder.ReminderPolicy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pure copy/format helpers shared by the Compose screens. Kept free of Android imports so they are JVM-testable. */
object SusuiFormat {
    private val ID_LOCALE = Locale.forLanguageTag("id-ID")

    fun greeting(hour: Int): String = when (hour.coerceIn(0, 23)) {
        in 5..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..17 -> "Selamat sore"
        else -> "Selamat malam"
    }

    fun sideLower(side: Side): String = when (side) {
        Side.LEFT -> "sisi kiri"
        Side.RIGHT -> "sisi kanan"
        Side.BOTH -> "kedua sisi"
    }

    fun sideDurationText(side: Side, durationMinutes: Int?): String =
        if (durationMinutes == null || durationMinutes <= 0) side.label else "${side.label} · $durationMinutes menit"

    fun historyHeader(label: String, summary: DaySummary): String =
        if (summary.totalMinutes > 0) "$label · ${summary.count}x · ${summary.totalMinutes} mnt" else "$label · ${summary.count}x"

    /**
     * The next moment the alarm should ring: a still-pending snooze takes priority over the regular
     * schedule. Expired snoozes are ignored because the main alarm has taken over again.
     */
    fun effectiveNextAt(nextReminderAt: Long?, snoozeAt: Long?, now: Long): Long? =
        snoozeAt?.takeIf { it > now } ?: nextReminderAt?.takeIf { it > 0L }

    fun nextReminderLabel(nextAt: Long?, now: Long, side: Side, zone: ZoneId = ZoneId.systemDefault()): String {
        if (nextAt == null) return "—"
        val nextDate = Instant.ofEpochMilli(nextAt).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val day = when (nextDate) {
            today -> "Hari ini"
            today.plusDays(1) -> "Besok"
            else -> nextDate.format(DateTimeFormatter.ofPattern("d MMM", ID_LOCALE))
        }
        return "$day, ${ReminderPolicy.formatClock(nextAt, zone)} · ${sideLower(side)}"
    }

    fun articleMeta(article: Article): String {
        val steps = article.sections.filterIsInstance<ArticleSection.Steps>().firstOrNull()?.items?.size
        val prefix = if (steps != null && steps > 0) "$steps langkah" else "Fakta jurnal"
        return "$prefix · ${article.readMinutes} mnt baca"
    }

    /** "2027-01-01" → "1 Jan 2027". Invalid or blank input is returned trimmed. */
    fun formatDate(isoDate: String?): String {
        val raw = isoDate?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        return runCatching {
            LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("d MMM yyyy", ID_LOCALE))
        }.getOrDefault(raw)
    }

    fun epochDay(now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toEpochDay()

    /** Picks the featured article for the day, rotating by epoch day. */
    fun featuredForDay(featured: List<Article>, epochDay: Long): Article? {
        if (featured.isEmpty()) return null
        val index = ((epochDay % featured.size) + featured.size) % featured.size
        return featured[index.toInt()]
    }
}
