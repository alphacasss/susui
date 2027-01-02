package id.zoldy.susui.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class FeedingCsvTest {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test fun emptyListProducesHeaderOnly() {
        assertEquals(FeedingCsv.HEADER + "\r\n", FeedingCsv.encode(emptyList(), zone))
    }

    @Test fun rowsAreSortedOldestFirstAndFormattedInLocalTime() {
        val later = FeedingRecord(id = 1L, startTime = at(2027, 1, 1, 10, 5), side = Side.RIGHT, durationMinutes = 15)
        val earlier = FeedingRecord(id = 2L, startTime = at(2027, 1, 1, 6, 30), side = Side.LEFT, durationMinutes = 20)
        val csv = FeedingCsv.encode(listOf(later, earlier), zone)
        assertEquals(
            FeedingCsv.HEADER + "\r\n" +
                "2027-01-01,06:30,Sisi kiri,20,06:50,,,\r\n" +
                "2027-01-01,10:05,Sisi kanan,15,10:20,,,\r\n",
            csv
        )
    }

    @Test fun missingDurationLeavesCellsEmptyAndEndCrossesMidnight() {
        val noDuration = FeedingRecord(id = 1L, startTime = at(2027, 1, 2, 0, 15), side = Side.BOTH, durationMinutes = null)
        val late = FeedingRecord(id = 2L, startTime = at(2027, 1, 1, 23, 50), side = Side.LEFT, durationMinutes = 25)
        val csv = FeedingCsv.encode(listOf(noDuration, late), zone)
        assertEquals(
            FeedingCsv.HEADER + "\r\n" +
                "2027-01-01,23:50,Sisi kiri,25,00:15,,,\r\n" +
                "2027-01-02,00:15,Kedua sisi,,,,,\r\n",
            csv
        )
    }

    @Test fun escapeQuotesOnlyWhenNeeded() {
        assertEquals("Sisi kiri", FeedingCsv.escape("Sisi kiri"))
        assertEquals("\"a,b\"", FeedingCsv.escape("a,b"))
        assertEquals("\"say \"\"hai\"\"\"", FeedingCsv.escape("say \"hai\""))
        assertEquals("\"line1\nline2\"", FeedingCsv.escape("line1\nline2"))
        assertEquals("\"line1\rline2\"", FeedingCsv.escape("line1\rline2"))
    }

    @Test fun rowsIncludePerSideMinutesAndEscapedMemo() {
        val record = FeedingRecord(
            id = 7L, startTime = at(2027, 1, 1, 8, 0), side = Side.BOTH, durationMinutes = 20,
            leftMinutes = 8, rightMinutes = 12, note = "nyeri, \"laki\" di kiri"
        )
        val csv = FeedingCsv.encode(listOf(record), zone)
        assertEquals(
            FeedingCsv.HEADER + "\r\n" +
                "2027-01-01,08:00,Kedua sisi,20,08:20,8,12,\"nyeri, \"\"laki\"\" di kiri\"\r\n",
            csv
        )
    }

    @Test fun rowsWithoutSplitOrMemoLeaveNewCellsEmpty() {
        val record = FeedingRecord(id = 8L, startTime = at(2027, 1, 1, 8, 0), side = Side.LEFT, durationMinutes = 15)
        assertEquals(
            FeedingCsv.HEADER + "\r\n" + "2027-01-01,08:00,Sisi kiri,15,08:15,,,\r\n",
            FeedingCsv.encode(listOf(record), zone)
        )
    }

    @Test fun bomIsUtf8ByteOrderMarkAndSuggestedNameHasNoColon() {
        assertEquals("\uFEFF", FeedingCsv.BOM)
        assertEquals("susui-catatan-2027-01-01-1430.csv", FeedingCsv.suggestedFileName(at(2027, 1, 1, 14, 30), zone))
    }
}
