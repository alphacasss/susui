package id.zoldy.susui.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class BackupFormatException(message: String) : Exception(message)

/** Local backup file format: plain JSON, validated strictly before any record is replaced. */
object BackupCodec {
    const val APP_ID = "susui"
    const val FORMAT = 1

    data class BackupRecord(
        val startTime: Long,
        val side: Side,
        val durationMinutes: Int?,
        val leftMinutes: Int? = null,
        val rightMinutes: Int? = null,
        val note: String? = null
    )

    fun encode(records: List<FeedingRecord>, exportedAt: Long): String {
        val root = JSONObject()
        root.put("app", APP_ID)
        root.put("format", FORMAT)
        root.put("exportedAt", DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(exportedAt)))
        val array = JSONArray()
        records.sortedBy { it.startTime }.forEach { record ->
            val item = JSONObject()
            item.put("startTime", record.startTime)
            item.put("side", record.side.name)
            if (record.durationMinutes != null) item.put("durationMinutes", record.durationMinutes)
            else item.put("durationMinutes", JSONObject.NULL)
            if (record.leftMinutes != null) item.put("leftMinutes", record.leftMinutes)
            if (record.rightMinutes != null) item.put("rightMinutes", record.rightMinutes)
            if (!record.note.isNullOrBlank()) item.put("note", record.note)
            array.put(item)
        }
        root.put("records", array)
        return root.toString(2)
    }

    fun decode(json: String): List<BackupRecord> {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw BackupFormatException("Bukan file JSON yang valid.")
        }
        if (root.optString("app") != APP_ID) throw BackupFormatException("File ini bukan cadangan Susui.")
        if (root.optInt("format", -1) != FORMAT) throw BackupFormatException("Versi format cadangan tidak dikenali.")
        val array = root.optJSONArray("records") ?: throw BackupFormatException("Daftar catatan tidak ditemukan.")
        val result = ArrayList<BackupRecord>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: throw BackupFormatException("Catatan ke-${i + 1} tidak valid.")
            if (!item.has("startTime") || item.isNull("startTime")) {
                throw BackupFormatException("Catatan ke-${i + 1} tidak punya waktu mulai.")
            }
            val startTime = item.optLong("startTime", -1L)
            if (startTime <= 0L) throw BackupFormatException("Waktu mulai catatan ke-${i + 1} tidak valid.")
            val sideKey = item.optString("side", "")
            val side = Side.fromKey(sideKey) ?: throw BackupFormatException("Sisi catatan ke-${i + 1} tidak dikenal.")
            val duration: Int? = if (!item.has("durationMinutes") || item.isNull("durationMinutes")) {
                null
            } else {
                val value = item.optInt("durationMinutes", -1)
                if (value !in 1..240) {
                    throw BackupFormatException("Durasi catatan ke-${i + 1} harus 1–240 menit.")
                }
                value
            }
            fun sideMinutes(key: String): Int? {
                if (!item.has(key) || item.isNull(key)) return null
                val value = item.optInt(key, -1)
                if (value !in 0..240) {
                    throw BackupFormatException("Catatan ke-${i + 1} punya $key di luar 0..240 menit.")
                }
                return value
            }
            val noteText = if (!item.has("note") || item.isNull("note")) {
                null
            } else {
                val cleaned = item.optString("note", "").trim()
                if (cleaned.length > 200) {
                    throw BackupFormatException("Catatan ke-${i + 1} punya memo lebih dari 200 karakter.")
                }
                cleaned.takeIf { it.isNotEmpty() }
            }
            result.add(
                BackupRecord(
                    startTime, side, duration,
                    leftMinutes = sideMinutes("leftMinutes"),
                    rightMinutes = sideMinutes("rightMinutes"),
                    note = noteText
                )
            )
        }
        return result
    }

    fun suggestedFileName(exportedAt: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(exportedAt).atZone(zone).toLocalDate()
        return "susui-cadangan-$date.json"
    }

    fun parseFileDate(name: String, zone: ZoneId = ZoneId.systemDefault()): LocalDate? {
        val match = Regex("""susui-cadangan-(\d{4})-(\d{2})-(\d{2})\.json""").matchEntire(name) ?: return null
        return runCatching { LocalDate.of(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt()) }.getOrNull()
    }
}
