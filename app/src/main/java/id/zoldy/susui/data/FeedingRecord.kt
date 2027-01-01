package id.zoldy.susui.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feeding_records")
data class FeedingRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTime: Long,
    val side: Side,
    val durationMinutes: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)
