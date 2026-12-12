package vn.chuongthien.app.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import vn.chuongthien.app.dps

@Entity(tableName = "ringtone")
data class Ringtone(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** "raw:bell_1" cho nhạc có sẵn, "file:<tên file>" cho nhạc thêm vào */
    val uri: String,
    val durationMs: Long = 0,
    val builtIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bell")
data class Bell(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val name: String,
    val ringtoneId: Long,
    val enabled: Boolean = true,
)

@Entity(tableName = "history", indices = [Index("at")])
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bellName: String,
    val scheduledAt: Long,
    /** played, stopped, missed, replaced, failed, test */
    val status: String,
    val output: String = "",
    val detail: String = "",
    val at: Long = System.currentTimeMillis(),
)

@Dao
interface RingtoneDao {
    @Query("SELECT * FROM ringtone ORDER BY builtIn DESC, id ASC")
    fun observeAll(): Flow<List<Ringtone>>

    @Query("SELECT * FROM ringtone ORDER BY builtIn DESC, id ASC")
    suspend fun all(): List<Ringtone>

    @Query("SELECT * FROM ringtone WHERE id = :id")
    suspend fun get(id: Long): Ringtone?

    @Insert
    suspend fun insert(r: Ringtone): Long

    @Update
    suspend fun update(r: Ringtone)

    @Delete
    suspend fun delete(r: Ringtone)
}

@Dao
interface BellDao {
    @Query("SELECT * FROM bell ORDER BY hour, minute, id")
    fun observeAll(): Flow<List<Bell>>

    @Query("SELECT * FROM bell ORDER BY hour, minute, id")
    suspend fun all(): List<Bell>

    @Query("SELECT * FROM bell WHERE id = :id")
    suspend fun get(id: Long): Bell?

    @Query("SELECT COUNT(*) FROM bell WHERE ringtoneId = :ringtoneId")
    suspend fun countUsing(ringtoneId: Long): Int

    @Insert
    suspend fun insert(b: Bell): Long

    @Update
    suspend fun update(b: Bell)

    @Delete
    suspend fun delete(b: Bell)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY at DESC LIMIT 500")
    fun observeRecent(): Flow<List<HistoryEntry>>

    @Insert
    suspend fun insert(h: HistoryEntry): Long

    @Query("DELETE FROM history WHERE at < :before")
    suspend fun deleteBefore(before: Long)
}

@Database(entities = [Ringtone::class, Bell::class, HistoryEntry::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun ringtones(): RingtoneDao
    abstract fun bells(): BellDao
    abstract fun history(): HistoryDao

    companion object {
        /** Bốn nhạc chuông có sẵn (file tạm cho tới khi có file thật). */
        val BUILT_IN = listOf(
            "1 tiếng chuông" to "raw:bell_1",
            "3 tiếng chuông" to "raw:bell_3",
            "6 tiếng chuông" to "raw:bell_6",
            "9 tiếng chuông" to "raw:bell_9",
        )

        @Volatile private var inst: AppDb? = null

        fun get(ctx: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext.dps(), AppDb::class.java, "chuong.db")
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        val now = System.currentTimeMillis()
                        BUILT_IN.forEach { (name, uri) ->
                            db.execSQL(
                                "INSERT INTO ringtone(name, uri, durationMs, builtIn, createdAt) VALUES(?, ?, 0, 1, ?)",
                                arrayOf<Any>(name, uri, now)
                            )
                        }
                    }
                })
                .build().also { inst = it }
        }
    }
}
