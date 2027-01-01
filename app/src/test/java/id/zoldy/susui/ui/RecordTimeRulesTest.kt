package id.zoldy.susui.ui

import id.zoldy.susui.data.DaySummary
import id.zoldy.susui.data.Side
import id.zoldy.susui.data.SusuiFormat
import id.zoldy.susui.data.TextScale
import id.zoldy.susui.data.ThemeMode
import id.zoldy.susui.encyclopedia.Article
import id.zoldy.susui.encyclopedia.ArticleSection
import id.zoldy.susui.encyclopedia.SourceRef
import id.zoldy.susui.encyclopedia.Step
import id.zoldy.susui.data.EncyclopediaDomain
import id.zoldy.susui.ui.theme.resolveDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class RecordTimeRulesTest {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun millis(y: Int, m: Int, d: Int, h: Int, min: Int): Long =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant().toEpochMilli()

    @Test fun greetingFollowsTheClock() {
        assertEquals("Selamat pagi", SusuiFormat.greeting(5))
        assertEquals("Selamat pagi", SusuiFormat.greeting(10))
        assertEquals("Selamat siang", SusuiFormat.greeting(11))
        assertEquals("Selamat siang", SusuiFormat.greeting(14))
        assertEquals("Selamat sore", SusuiFormat.greeting(15))
        assertEquals("Selamat sore", SusuiFormat.greeting(17))
        assertEquals("Selamat malam", SusuiFormat.greeting(18))
        assertEquals("Selamat malam", SusuiFormat.greeting(4))
        assertEquals("Selamat malam", SusuiFormat.greeting(0))
    }

    @Test fun nextReminderLabelUsesRelativeDays() {
        val now = millis(2027, 1, 1, 8, 53)
        assertEquals("Hari ini, 11.23 · sisi kanan", SusuiFormat.nextReminderLabel(millis(2027, 1, 1, 11, 23), now, Side.RIGHT, zone))
        assertEquals("Besok, 00.15 · sisi kiri", SusuiFormat.nextReminderLabel(millis(2027, 1, 2, 0, 15), now, Side.LEFT, zone))
        assertEquals("3 Feb, 06.05 · kedua sisi", SusuiFormat.nextReminderLabel(millis(2027, 2, 3, 6, 5), now, Side.BOTH, zone))
        assertEquals("—", SusuiFormat.nextReminderLabel(null, now, Side.LEFT, zone))
    }

    @Test fun effectiveNextPrefersEarlierPendingSnooze() {
        val now = 1_000_000L
        assertEquals(1_500_000L, SusuiFormat.effectiveNextAt(2_000_000L, 1_500_000L, now))
        assertEquals(1_500_000L, SusuiFormat.effectiveNextAt(1_200_000L, 1_500_000L, now))
        assertEquals(2_000_000L, SusuiFormat.effectiveNextAt(2_000_000L, null, now))
        assertNull(SusuiFormat.effectiveNextAt(null, null, now))
        assertNull(SusuiFormat.effectiveNextAt(0L, 0L, now))
        // A snooze that already fired is ignored; the main schedule is authoritative again.
        assertEquals(2_000_000L, SusuiFormat.effectiveNextAt(2_000_000L, 999_999L, now))
        assertNull(SusuiFormat.effectiveNextAt(null, 500_000L, now))
    }

    @Test fun sideAndDurationCopy() {
        assertEquals("Sisi kiri", SusuiFormat.sideDurationText(Side.LEFT, null))
        assertEquals("Sisi kanan · 18 menit", SusuiFormat.sideDurationText(Side.RIGHT, 18))
        assertEquals("Kedua sisi · 5 menit", SusuiFormat.sideDurationText(Side.BOTH, 5))
        assertEquals("sisi kiri", SusuiFormat.sideLower(Side.LEFT))
        assertEquals("kedua sisi", SusuiFormat.sideLower(Side.BOTH))
    }

    @Test fun historyHeaderOmitsZeroDuration() {
        assertEquals("Hari ini · 4x · 65 mnt", SusuiFormat.historyHeader("Hari ini", DaySummary(4, 65, 10L)))
        assertEquals("Kemarin · 3x", SusuiFormat.historyHeader("Kemarin", DaySummary(3, 0, 10L)))
    }

    @Test fun formatDateParsesIsoAndKeepsGarbage() {
        assertEquals("1 Jan 2027", SusuiFormat.formatDate("2027-01-01"))
        assertEquals("16 Agu 2026", SusuiFormat.formatDate("2026-08-16"))
        assertEquals("bukan tanggal", SusuiFormat.formatDate("bukan tanggal"))
        assertEquals("", SusuiFormat.formatDate(null))
        assertEquals("", SusuiFormat.formatDate("  "))
    }

    @Test fun featuredArticleRotatesByEpochDay() {
        val a = article("a")
        val b = article("b")
        assertEquals("a", SusuiFormat.featuredForDay(listOf(a, b), 4)?.id)
        assertEquals("b", SusuiFormat.featuredForDay(listOf(a, b), 5)?.id)
        assertEquals("b", SusuiFormat.featuredForDay(listOf(a, b), -1)?.id)
        assertNull(SusuiFormat.featuredForDay(emptyList(), 4))
        assertEquals(LocalDate.of(1970, 1, 2).toEpochDay(), SusuiFormat.epochDay(86_400_000L, ZoneId.of("UTC")))
    }

    @Test fun articleMetaShowsStepCountOrJournalFacts() {
        val withSteps = article("with-steps", listOf(ArticleSection.Steps(listOf(Step("Langkah", "Teks")))))
        assertEquals("1 langkah · 4 mnt baca", SusuiFormat.articleMeta(withSteps))
        val facts = article("facts")
        assertEquals("Fakta jurnal · 4 mnt baca", SusuiFormat.articleMeta(facts))
    }

    @Test fun themeResolution() {
        assertFalse(resolveDark(ThemeMode.LIGHT, systemDark = true))
        assertTrue(resolveDark(ThemeMode.DARK, systemDark = false))
        assertTrue(resolveDark(ThemeMode.SYSTEM, systemDark = true))
        assertFalse(resolveDark(ThemeMode.SYSTEM, systemDark = false))
    }

    @Test fun textScaleFactorsAreOrdered() {
        assertEquals(1.0f, TextScale.NORMAL.factor, 0.0001f)
        assertTrue(TextScale.SMALL.factor < TextScale.NORMAL.factor)
        assertTrue(TextScale.LARGE.factor > TextScale.NORMAL.factor)
        assertTrue(TextScale.XL.factor > TextScale.LARGE.factor)
    }

    private fun article(id: String, sections: List<ArticleSection> = emptyList()): Article = Article(
        id = id,
        domain = EncyclopediaDomain.BREASTFEEDING,
        category = "Perlekatan",
        title = "Judul $id",
        summary = "Ringkasan",
        readMinutes = 4,
        reviewed = "2027-01-01",
        featured = false,
        illustration = null,
        emergency = false,
        searchTerms = listOf("kata"),
        sections = if (sections.isEmpty()) listOf(ArticleSection.Paragraph("Isi")) else sections,
        sources = listOf(SourceRef("AAP 2022", "Rujukan"))
    )
}
