package id.zoldy.susui.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feeding_records")
data class FeedingRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTime: Long,
    val side: Side,
    val durationMinutes: Int? = null,
    /** Minutes on the left/right side from the live timer's side split; null for manual or old records. */
    val leftMinutes: Int? = null,
    val rightMinutes: Int? = null,
    /** Optional free-text note for this session (max 200 chars at the UI layer); null when blank. */
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
