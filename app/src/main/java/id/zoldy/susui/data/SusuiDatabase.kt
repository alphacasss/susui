package id.zoldy.susui.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter
    fun fromSide(side: Side): String = side.name

    @TypeConverter
    fun toSide(value: String): Side = Side.fromKey(value) ?: Side.LEFT
}

@Database(entities = [FeedingRecord::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class SusuiDatabase : RoomDatabase() {
    abstract fun feedingDao(): FeedingDao

    companion object {
        /** Adds per-side minutes (left/right) recorded by the live timer; existing rows stay null. */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE feeding_records ADD COLUMN leftMinutes INTEGER")
                db.execSQL("ALTER TABLE feeding_records ADD COLUMN rightMinutes INTEGER")
                db.execSQL("ALTER TABLE feeding_records ADD COLUMN note TEXT")
            }
        }

        fun create(context: Context): SusuiDatabase =
            Room.databaseBuilder(context.applicationContext, SusuiDatabase::class.java, "susui.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
