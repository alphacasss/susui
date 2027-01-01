package id.zoldy.susui.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter
    fun fromSide(side: Side): String = side.name

    @TypeConverter
    fun toSide(value: String): Side = Side.fromKey(value) ?: Side.LEFT
}

@Database(entities = [FeedingRecord::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class SusuiDatabase : RoomDatabase() {
    abstract fun feedingDao(): FeedingDao

    companion object {
        fun create(context: Context): SusuiDatabase =
            Room.databaseBuilder(context.applicationContext, SusuiDatabase::class.java, "susui.db")
                .build()
    }
}
