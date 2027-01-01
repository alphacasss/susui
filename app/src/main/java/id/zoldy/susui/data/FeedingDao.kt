package id.zoldy.susui.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedingDao {
    @Query("SELECT * FROM feeding_records ORDER BY startTime DESC, id DESC")
    fun observeAll(): Flow<List<FeedingRecord>>

    @Query("SELECT * FROM feeding_records ORDER BY startTime DESC, id DESC")
    suspend fun getAllOnce(): List<FeedingRecord>

    @Insert
    suspend fun insert(record: FeedingRecord): Long

    @Update
    suspend fun update(record: FeedingRecord)

    @Delete
    suspend fun delete(record: FeedingRecord)

    @Query("DELETE FROM feeding_records")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(records: List<FeedingRecord>)

    /** Restoring a backup either replaces everything or leaves the old records untouched. */
    @Transaction
    suspend fun replaceAll(records: List<FeedingRecord>) {
        deleteAll()
        insertAll(records)
    }
}
