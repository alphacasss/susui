package id.zoldy.susui.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertThrows
import java.time.LocalDate
import java.time.ZoneId

class BackupCodecTest {
    private val records = listOf(
        FeedingRecord(id = 3, startTime = 1_767_225_600_000, side = Side.LEFT, durationMinutes = 18, createdAt = 1),
        FeedingRecord(id = 5, startTime = 1_767_300_000_000, side = Side.BOTH, durationMinutes = null, createdAt = 2),
        FeedingRecord(id = 9, startTime = 1_767_400_000_000, side = Side.RIGHT, durationMinutes = 240, createdAt = 3)
    )

    @Test fun encode_hasExpectedEnvelope() {
        val json = BackupCodec.encode(records, 1_767_225_600_000)
        assertTrue(json.contains("\"app\": \"susui\"") || json.contains("\"app\":\"susui\""))
        assertTrue(json.contains("\"format\": 1") || json.contains("\"format\":1"))
        assertTrue(json.contains("2026-01-01T00:00:00Z"))
    }

    @Test fun roundTrip_preservesRecordsWithoutIds() {
        val decoded = BackupCodec.decode(BackupCodec.encode(records, 1_767_225_600_000))
        assertEquals(
            listOf(
                BackupCodec.BackupRecord(1_767_225_600_000, Side.LEFT, 18),
                BackupCodec.BackupRecord(1_767_300_000_000, Side.BOTH, null),
                BackupCodec.BackupRecord(1_767_400_000_000, Side.RIGHT, 240)
            ),
            decoded
        )
    }

    @Test fun emptyList_roundTrips() {
        assertEquals(emptyList<BackupCodec.BackupRecord>(), BackupCodec.decode(BackupCodec.encode(emptyList(), 1L)))
    }

    @Test fun rejectsInvalidInput() {
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("not json") }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode("""{"app":"other","format":1,"records":[]}""")
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode("""{"app":"susui","format":2,"records":[]}""")
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode("""{"app":"susui","format":1}""")
        }
    }

    @Test fun rejectsBadRecords() {
        fun doc(record: String) = """{"app":"susui","format":1,"records":[$record]}"""
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(doc("""{"startTime":1000,"side":"TOP"}"""))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(doc("""{"side":"LEFT"}"""))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(doc("""{"startTime":-5,"side":"LEFT"}"""))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(doc("""{"startTime":1000,"side":"LEFT","durationMinutes":0}"""))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(doc("""{"startTime":1000,"side":"LEFT","durationMinutes":241}"""))
        }
    }

    @Test fun roundTrip_preservesNoteAndPerSideMinutes() {
        val withExtra = listOf(
            FeedingRecord(
                id = 11, startTime = 1_767_225_600_000, side = Side.BOTH, durationMinutes = 20,
                leftMinutes = 8, rightMinutes = 12, note = "memo, dengan koma", createdAt = 7
            )
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(withExtra, 1_767_225_600_000))
        assertEquals(
            listOf(BackupCodec.BackupRecord(1_767_225_600_000, Side.BOTH, 20, leftMinutes = 8, rightMinutes = 12, note = "memo, dengan koma")),
            decoded
        )
    }

    @Test fun oldBackupWithoutNewFields_decodesAsNull() {
        val decoded = BackupCodec.decode(
            """{"app":"susui","format":1,"records":[{"startTime":1000,"side":"BOTH","durationMinutes":20}]}"""
        )
        assertNull(decoded[0].leftMinutes)
        assertNull(decoded[0].rightMinutes)
        assertNull(decoded[0].note)
    }

    @Test fun rejectsOutOfRangePerSideMinutes() {
        fun doc(record: String) = """{"app":"susui","format":1,"records":[$record]}"""
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(doc("""{"startTime":1000,"side":"BOTH","durationMinutes":20,"leftMinutes":241}"""))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(doc("""{"startTime":1000,"side":"BOTH","durationMinutes":20,"rightMinutes":-1}"""))
        }
    }

    @Test fun missingDuration_isAcceptedAsNull() {
        val decoded = BackupCodec.decode("""{"app":"susui","format":1,"records":[{"startTime":1000,"side":"LEFT"}]}""")
        assertEquals(1, decoded.size)
        assertNull(decoded[0].durationMinutes)
    }

    @Test fun suggestedFileName_usesLocalDate() {
        val name = BackupCodec.suggestedFileName(1_767_225_600_000, ZoneId.of("Asia/Jakarta"))
        assertEquals("susui-cadangan-2026-01-01.json", name)
        assertEquals(LocalDate.of(2026, 1, 1), BackupCodec.parseFileDate(name))
    }

    @Test fun parseFileDate_rejectsOtherNames() {
        assertNull(BackupCodec.parseFileDate("random.json"))
        assertFalse(BackupCodec.suggestedFileName(0L).contains(" "))
    }
}
