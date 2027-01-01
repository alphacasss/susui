package id.zoldy.susui.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class FeedingRepository(private val dao: FeedingDao) {
    val records: Flow<List<FeedingRecord>> = dao.observeAll()

    suspend fun getAll(): List<FeedingRecord> = dao.getAllOnce()

    suspend fun add(record: FeedingRecord): Long = dao.insert(record)

    suspend fun update(record: FeedingRecord) = dao.update(record)

    suspend fun delete(record: FeedingRecord) = dao.delete(record)

    suspend fun replaceAll(records: List<FeedingRecord>) = dao.replaceAll(records)

    suspend fun deleteAll() = dao.deleteAll()

    suspend fun latestStart(): Long? = dao.getAllOnce().maxOfOrNull { it.startTime }
}
