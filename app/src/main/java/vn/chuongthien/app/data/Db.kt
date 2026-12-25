package vn.chuongthien.app.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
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
    /**
     * Bài tải từ kho âm thanh trên mạng (bản 1.3, việc 12): đường dẫn của bài trong kho, vd "audio/dohas/01 Hindi Dohas 1.mp3".
     * Trống là nhạc có sẵn hoặc nhạc tự thêm. Nhóm của nhạc xem [Library.groupOf].
     */
    val remoteKey: String? = null,
) {
    /** Tên hiển thị: 4 nhạc có sẵn đổi tên theo ngôn ngữ. */
    val label: String
        get() = if (builtIn && uri.startsWith("raw:bell_")) uri.removePrefix("raw:bell_").let { n ->
            vn.chuongthien.app.tr("$n tiếng chuông", if (n == "1") "1 bell strike" else "$n bell strikes")
        } else if (remoteKey == OpenGs.KEY && name == OpenGs.item.title) OpenGs.title else name
}

/** Chương trình chuông: một khóa thiền nhiều ngày, hoặc một ngày lặp lại (chế độ mặc định). */
@Entity(tableName = "program")
data class Program(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isCourse: Boolean,
    val dayCount: Int,
    /** Tên riêng của từng ngày (Ngày đến, Ngày Vipassana...), cách nhau bằng xuống dòng. */
    val dayLabels: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** Bản chạy riêng của một khóa đang chạy: id chương trình gốc. Không hiện trong danh sách. */
    val runOf: Long? = null,
    /** Chuông riêng của một ngày (epochDay) thay cho Chế độ mặc định. Không hiện trong danh sách. */
    val forDay: Long? = null,
    /**
     * Khóa thiền: ngày thứ mấy trong danh sách (tính từ 0) là ngày bắt đầu khóa, tức Ngày 0 (ngày khai giảng).
     * Các ngày đứng trước đánh số âm: Ngày -1, Ngày -2 (Lucas chốt 13/12/2026).
     */
    @ColumnInfo(defaultValue = "0") val startIndex: Int = 0,
    /** Đã chọn tay ngày bắt đầu (giữ lâu một ngày). Chưa chọn thì ngày bắt đầu luôn là ngày đầu tiên. */
    @ColumnInfo(defaultValue = "0") val startPinned: Boolean = false,
    /**
     * Công tắc "Hiện thanh thời gian khi phát": khi chuông kêu có thanh kéo để tua như nghe nhạc (bản 1.2).
     * Cột giữ tên cũ `groupSit` (loại Thiền chung của bản 1.1 đã có thanh tua), nên không phải đổi cột.
     */
    @ColumnInfo(name = "groupSit", defaultValue = "0") val showSeek: Boolean = false,
    /** Công tắc "Bảo vệ bằng mật khẩu": sửa chương trình này phải nhập mật khẩu quản trị (bản 1.2, thay 2 quyền Sửa chương trình). */
    @ColumnInfo(defaultValue = "0") val protect: Boolean = false,
    /**
     * Công tắc "Đánh số ngày tự động" (mặc định bật): tên ngày là Ngày 1, Ngày 2 (khóa thiền: Ngày 0 là ngày khai giảng),
     * [dayLabels] là nhãn đi kèm. Tắt thì [dayLabels] là tên tự đặt của từng ngày. Đổi qua lại không mất chữ (Q10).
     */
    @ColumnInfo(defaultValue = "1") val numbered: Boolean = true,
    /**
     * Bản 1.6: nhóm "kiểu ngày" của các ngày đã tách riêng hoặc gộp tay, xem [DayGroups]. Trống: app tự gom các ngày có chuông giống nhau.
     */
    @ColumnInfo(defaultValue = "") val dayGroups: String = "",
    /**
     * Bản 1.6b: JSON thông tin mở rộng của mẫu (vd giờ về ngày thường ngày cuối, tùy chọn nhanh của mẫu, giờ mở khóa 1 ngày, nhóm ngày mặc định).
     */
    @ColumnInfo(defaultValue = "") val meta: String = "",
) {
    val hidden get() = runOf != null || forDay != null

    /** Số ngày hiện cho người dùng của ngày thứ [index] trong danh sách. */
    fun num(index: Int): Int = if (isCourse) index - startIndex else index + 1
    /** Tên ngày: "Ngày 3", hoặc tên tự đặt khi tắt đánh số (chưa đặt tên thì vẫn là "Ngày 3"). */
    fun dayName(index: Int): String =
        if (numbered) vn.chuongthien.app.Lang.dayName(num(index)) else shownLabel(index).ifEmpty { vn.chuongthien.app.Lang.dayName(num(index)) }
    /** Tên ngày kèm nhãn khi đánh số: "Ngày 2 · Vipassana"; tự đặt tên thì chỉ là tên. */
    fun fullDayName(index: Int): String =
        if (numbered) dayName(index) + shownLabel(index).let { if (it.isEmpty()) "" else " · $it" } else dayName(index)
    val firstNum get() = num(0)
    val lastNum get() = num(dayCount - 1)

    /** Tên hiển thị: chương trình có sẵn chưa đổi tên thì đổi theo ngôn ngữ (giữ đuôi "(2)", "(bản sao)"). */
    val label: String get() = Names.program(name)

    fun labels(): List<String> = List(dayCount) { dayLabels.split("\n").getOrNull(it).orEmpty() }
    fun label(day: Int): String = labels().getOrNull(day).orEmpty()
    /** Tên ngày để hiện: nhãn có sẵn đổi theo ngôn ngữ (bản 1.6b: "Ngày về" → "Last day"). */
    fun shownLabel(day: Int): String = Names.dayLabel(label(day))
    fun withLabels(l: List<String>) = copy(dayLabels = joinLabels(l))

    companion object {
        fun joinLabels(l: List<String>) = l.joinToString("\n") { it.replace("\n", " ").trim() }
    }
}

@Entity(tableName = "bell", indices = [Index(value = ["programId", "day"])])
data class Bell(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val name: String,
    val ringtoneId: Long,
    val enabled: Boolean = true,
    @ColumnInfo(defaultValue = "1") val programId: Long = Seed.DEFAULT_ID,
    /** Ngày trong chương trình, tính từ 0 */
    @ColumnInfo(defaultValue = "0") val day: Int = 0,
    /** Cài đặt mở rộng (JSON, xem Ext); null là phát một nhạc chuông lúc giờ chuông. Vị trí phát "Đổi theo ngày" nằm ở [PlayPos]. */
    val parts: String? = null,
    /**
     * Bản 1.3.1 (mục 7): chuông của bản riêng Hôm nay trỏ về chuông gốc để dùng chung vị trí phát ([PlayPos.key]).
     * Chuông khác để trống.
     */
    val originId: Long? = null,
) {
    /** Tên chuông hiện cho người dùng: tên có sẵn đổi theo ngôn ngữ, giữ nguyên giờ đứng cuối. */
    val shownName: String get() = vn.chuongthien.app.Hours.text(Names.bell(name))

    /** Tên để sửa: như [shownName] nhưng giờ trong tên luôn là 24 giờ, để lưu lại không đổi. */
    val editName: String get() = Names.bell(name)
}

/** Một lần khai giảng: khóa thiền [programId] bắt đầu (Ngày 0) vào ngày [startDay]. */
@Entity(tableName = "course_run")
data class CourseRun(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    /** Tên chương trình lúc đặt lịch, để còn hiện khi chương trình gốc đã đổi tên hoặc bị xóa */
    val name: String,
    /** epochDay của Ngày 0 */
    val startDay: Long,
    /** Chương trình bản chạy riêng (0: chưa tạo, -1: đã dọn sau khi khóa xong) */
    val copyId: Long = 0,
    /** Số ngày của khóa, chốt lúc tạo bản chạy riêng (0: lấy theo chương trình gốc) */
    val dayCount: Int = 0,
    val remind: Boolean = true,
    val remindSent: Boolean = false,
    /** Thời điểm dừng tay; 0 là chưa dừng */
    val endedAt: Long = 0,
    val endNotified: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Bản 1.6b: JSON tùy chọn riêng của lần xếp khóa (vd chọn nhanh Ngày 1, Doha, giờ cắt nối ngày). */
    @ColumnInfo(defaultValue = "") val meta: String = "",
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
    /** Bản 1.6: chuông nào (để Đánh bù đúng nhạc, để màn ngày đã qua ghi đúng dòng); trống với dòng cũ và việc không phải chuông. */
    val bellId: Long? = null,
    /** Bản 1.6: chuông lỡ đã Đánh bù hoặc Bỏ qua thì không nhắc nữa. */
    @ColumnInfo(defaultValue = "0") val handled: Boolean = false,
)

@Dao
interface ProgramDao {
    @Query("SELECT * FROM program WHERE runOf IS NULL AND forDay IS NULL ORDER BY isCourse DESC, createdAt ASC, id ASC")
    fun observeAll(): Flow<List<Program>>

    @Query("SELECT * FROM program WHERE runOf IS NULL AND forDay IS NULL ORDER BY isCourse DESC, createdAt ASC, id ASC")
    suspend fun all(): List<Program>

    /** Bản chép riêng theo ngày lịch của bản cũ (không dùng nữa, dọn khi cập nhật). */
    @Query("SELECT * FROM program WHERE forDay IS NOT NULL")
    suspend fun overrides(): List<Program>

    /** Bản riêng của ngày [day] (epochDay) cho Chế độ mặc định [src]. */
    @Query("SELECT * FROM program WHERE forDay = :day AND runOf = :src LIMIT 1")
    suspend fun overrideOf(src: Long, day: Long): Program?

    @Query("SELECT id FROM program")
    fun observeIds(): Flow<List<Long>>

    @Query("SELECT * FROM program WHERE id = :id")
    fun observe(id: Long): Flow<Program?>

    @Query("SELECT * FROM program WHERE id = :id")
    suspend fun get(id: Long): Program?

    @Insert
    suspend fun insert(p: Program): Long

    @Update
    suspend fun update(p: Program)

    @Delete
    suspend fun delete(p: Program)
}

@Dao
interface RingtoneDao {
    @Query("SELECT * FROM ringtone ORDER BY builtIn DESC, id ASC")
    fun observeAll(): Flow<List<Ringtone>>

    @Query("SELECT * FROM ringtone ORDER BY builtIn DESC, id ASC")
    suspend fun all(): List<Ringtone>

    @Query("SELECT * FROM ringtone WHERE id = :id")
    suspend fun get(id: Long): Ringtone?

    @Query("SELECT * FROM ringtone WHERE remoteKey = :key LIMIT 1")
    suspend fun byKey(key: String): Ringtone?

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

    @Query("SELECT * FROM bell WHERE programId = :programId AND day = :day ORDER BY hour, minute, id")
    fun observeDay(programId: Long, day: Int): Flow<List<Bell>>

    @Query("SELECT * FROM bell WHERE programId = :programId AND day = :day ORDER BY hour, minute, id")
    suspend fun day(programId: Long, day: Int): List<Bell>

    @Query("SELECT * FROM bell WHERE programId = :programId ORDER BY day, hour, minute, id")
    fun observeProgram(programId: Long): Flow<List<Bell>>

    @Query("SELECT * FROM bell WHERE programId = :programId ORDER BY day, hour, minute, id")
    suspend fun program(programId: Long): List<Bell>

    @Insert
    suspend fun insertAll(b: List<Bell>)

    @Query("DELETE FROM bell WHERE programId = :programId AND day = :day")
    suspend fun deleteDay(programId: Long, day: Int)

    /** Các ngày từ [fromDay] trở đi lùi xuống một số, dùng khi chèn một ngày vào chỗ [fromDay]. */
    @Query("UPDATE bell SET day = day + 1 WHERE programId = :programId AND day >= :fromDay")
    suspend fun shiftFrom(programId: Long, fromDay: Int)

    /** Các ngày sau [day] lùi lên một số, dùng sau khi xóa một ngày. */
    @Query("UPDATE bell SET day = day - 1 WHERE programId = :programId AND day > :day")
    suspend fun shiftAfter(programId: Long, day: Int)

    @Query("DELETE FROM bell WHERE programId = :programId")
    suspend fun deleteProgram(programId: Long)

    @Query("SELECT * FROM bell WHERE parts IS NOT NULL")
    suspend fun withParts(): List<Bell>

}

@Dao
interface CourseRunDao {
    @Query("SELECT * FROM course_run ORDER BY startDay ASC, id ASC")
    fun observeAll(): Flow<List<CourseRun>>

    @Query("SELECT * FROM course_run ORDER BY startDay ASC, id ASC")
    suspend fun all(): List<CourseRun>

    @Query("SELECT * FROM course_run WHERE id = :id")
    suspend fun get(id: Long): CourseRun?

    @Insert
    suspend fun insert(r: CourseRun): Long

    @Update
    suspend fun update(r: CourseRun)

    @Delete
    suspend fun delete(r: CourseRun)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY at DESC LIMIT 500")
    fun observeRecent(): Flow<List<HistoryEntry>>

    @Insert
    suspend fun insert(h: HistoryEntry): Long

    @Query("SELECT * FROM history WHERE id = :id")
    suspend fun get(id: Long): HistoryEntry?

    /** Chuông lỡ từ [from] chưa Đánh bù, chưa Bỏ qua. */
    @Query("SELECT * FROM history WHERE status = 'missed' AND handled = 0 AND bellId IS NOT NULL AND scheduledAt >= :from ORDER BY scheduledAt")
    fun observeMissed(from: Long): Flow<List<HistoryEntry>>

    @Query("SELECT * FROM history WHERE status = 'missed' AND handled = 0 AND bellId IS NOT NULL AND scheduledAt >= :from ORDER BY scheduledAt")
    suspend fun missed(from: Long): List<HistoryEntry>

    @Query("SELECT COUNT(*) FROM history WHERE status IN ('played', 'stopped', 'replaced') AND bellId IS NOT NULL AND scheduledAt >= :from")
    suspend fun rungSince(from: Long): Int

    @Query("UPDATE history SET handled = 1 WHERE id = :id")
    suspend fun markHandled(id: Long)

    @Query("UPDATE history SET handled = 0 WHERE id = :id")
    suspend fun unhandle(id: Long)

    /** Mọi dòng có giờ chuông trong [from, to). */
    @Query("SELECT * FROM history WHERE scheduledAt >= :from AND scheduledAt < :to ORDER BY scheduledAt, id")
    suspend fun range(from: Long, to: Long): List<HistoryEntry>

    @Query("DELETE FROM history WHERE at < :before")
    suspend fun deleteBefore(before: Long)

    @Query("SELECT MAX(id) FROM history")
    suspend fun maxId(): Long?

    /** Bỏ dòng "khóa kết thúc" ghi sau [after] (hoàn tác xóa khóa đang chạy). */
    @Query("DELETE FROM history WHERE id > :after AND status = 'course'")
    suspend fun deleteCourseLogsAfter(after: Long)
}

@Database(entities = [Ringtone::class, Program::class, Bell::class, CourseRun::class, HistoryEntry::class, PlayPosRow::class], version = 10, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun programs(): ProgramDao
    abstract fun runs(): CourseRunDao
    abstract fun ringtones(): RingtoneDao
    abstract fun bells(): BellDao
    abstract fun history(): HistoryDao
    abstract fun playPos(): PlayPosDao

    companion object {
        /** Bốn nhạc chuông có sẵn (file tạm cho tới khi có file thật). */
        val BUILT_IN = listOf(
            "1 tiếng chuông" to "raw:bell_1",
            "3 tiếng chuông" to "raw:bell_3",
            "6 tiếng chuông" to "raw:bell_6",
            "9 tiếng chuông" to "raw:bell_9",
        )

        @Volatile private var inst: AppDb? = null

        private const val CREATE_PROGRAM =
            "CREATE TABLE IF NOT EXISTS `program` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `isCourse` INTEGER NOT NULL, `dayCount` INTEGER NOT NULL, " +
                "`dayLabels` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"

        /** Bản 0.1.x chỉ có một danh sách chuông hằng ngày: chuyển hết vào chương trình mặc định ([Seed.DEFAULT_NAME]). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                db.execSQL(CREATE_PROGRAM)
                db.execSQL("ALTER TABLE `bell` ADD COLUMN `programId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `bell` ADD COLUMN `day` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bell_programId_day` ON `bell` (`programId`, `day`)")
                Seed.defaultProgram(db, now)
                Seed.course10(db, now)
            }
        }

        /** Bước 2–4: lịch khai giảng, bản chạy riêng của khóa, chuông riêng một ngày, cài đặt mở rộng của chuông. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `program` ADD COLUMN `runOf` INTEGER")
                db.execSQL("ALTER TABLE `program` ADD COLUMN `forDay` INTEGER")
                db.execSQL("ALTER TABLE `bell` ADD COLUMN `parts` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `course_run` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`programId` INTEGER NOT NULL, `name` TEXT NOT NULL, `startDay` INTEGER NOT NULL, " +
                        "`copyId` INTEGER NOT NULL, `dayCount` INTEGER NOT NULL, `remind` INTEGER NOT NULL, " +
                        "`remindSent` INTEGER NOT NULL, `endedAt` INTEGER NOT NULL, `endNotified` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        /** Ngày bắt đầu khóa (Ngày -1, Ngày 0) và loại Thiền chung. Dữ liệu cũ: ngày bắt đầu là ngày đầu tiên. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `program` ADD COLUMN `startIndex` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `program` ADD COLUMN `startPinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `program` ADD COLUMN `groupSit` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Bản 1.2: công tắc Bảo vệ bằng mật khẩu và Đánh số ngày tự động. Bảo vệ lấy đúng như 2 quyền "Sửa chương trình"
         * cũ trong danh sách thao tác cần mật khẩu (xem [Lock.oldProgramLocks]); mọi chương trình cũ đều đánh số.
         */
        fun migration45(ctx: Context) = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `program` ADD COLUMN `protect` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `program` ADD COLUMN `numbered` INTEGER NOT NULL DEFAULT 1")
                setProtect(db, Prefs(ctx).oldProgramLocks())
            }
        }

        /** Đặt Bảo vệ bằng mật khẩu theo 2 quyền cũ: ([course] khóa thiền, [normal] chương trình thường). */
        fun setProtect(db: SupportSQLiteDatabase, locks: Pair<Boolean, Boolean>) {
            val (course, normal) = locks
            db.execSQL("UPDATE `program` SET `protect` = CASE WHEN `isCourse` = 1 THEN ${if (course) 1 else 0} ELSE ${if (normal) 1 else 0} END")
        }

        /** Bản 1.2 (anh đổi 16/12/2026): chương trình tên "Ngày thường" đổi thành "Ngày không có khóa thiền". Chỉ đổi tên, không đổi cột. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) = renameOldDefault(db)
        }

        /** Đổi tên chương trình [Seed.OLD_DEFAULT_NAME] (kể cả bản sao hôm nay) thành [Seed.DEFAULT_NAME]; chuông và dữ liệu khác giữ nguyên. */
        fun renameOldDefault(db: SupportSQLiteDatabase) {
            db.execSQL("UPDATE `program` SET `name` = ? WHERE `name` = ?", arrayOf<Any>(Seed.DEFAULT_NAME, Seed.OLD_DEFAULT_NAME))
        }

        /** Bản 1.3: nhạc tải từ kho âm thanh ghi đường dẫn trong kho (cột mới, trống với mọi nhạc cũ). Không đổi dữ liệu cũ. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ringtone` ADD COLUMN `remoteKey` TEXT")
            }
        }

        const val CREATE_PLAY_POS =
            "CREATE TABLE IF NOT EXISTS `play_pos` (`bellId` INTEGER NOT NULL, `part` INTEGER NOT NULL, `idx` INTEGER NOT NULL, " +
                "`played` INTEGER NOT NULL, PRIMARY KEY(`bellId`, `part`))"

        /**
         * Bản 1.3.1 (mục 7): bảng vị trí phát "Đổi theo ngày" và cột chuông gốc. Vị trí đang có trong JSON chuyển sang bảng,
         * bản riêng Hôm nay nối với chuông gốc ([PlayPos.convert]). Không xóa chuông hay chương trình nào.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_PLAY_POS)
                db.execSQL("ALTER TABLE `bell` ADD COLUMN `originId` INTEGER")
                PlayPos.convert(db)
            }
        }

        /** Bản 1.6: kiểu ngày của mẫu khóa, chuông nào lỡ và đã xử lý chưa. Chỉ thêm cột, không đổi dữ liệu cũ. */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `program` ADD COLUMN `dayGroups` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `history` ADD COLUMN `bellId` INTEGER")
                db.execSQL("ALTER TABLE `history` ADD COLUMN `handled` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Bản 1.6b: thêm cột meta (JSON thông tin mở rộng của mẫu khóa và lịch khóa). Không ghi đè dữ liệu cũ. */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `program` ADD COLUMN `meta` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `course_run` ADD COLUMN `meta` TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Bản 1.4: Bell Remote đổi máy đang chọn thì đóng bản đang mở; lần gọi [get] sau mở bản của máy mới. */
        @Synchronized fun closeCurrent() {
            inst?.close()
            inst = null
        }

        fun migrations(ctx: Context): Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, migration45(ctx), MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)

        fun get(ctx: Context): AppDb = inst ?: synchronized(this) {
            // Bản 1.4: app chuông luôn "chuong.db"; Bell Remote mở bản của máy đang chọn (Store).
            val appCtx = ctx.applicationContext
            inst ?: Room.databaseBuilder(appCtx.dps(), AppDb::class.java, Store.dbName())
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        val now = System.currentTimeMillis()
                        BUILT_IN.forEach { (name, uri) ->
                            db.execSQL(
                                "INSERT INTO ringtone(name, uri, durationMs, builtIn, createdAt) VALUES(?, ?, 0, 1, ?)",
                                arrayOf<Any>(name, uri, now)
                            )
                        }
                        Presets.seedFresh(appCtx, db, now)
                        // Máy cài mới: khóa thiền có sẵn bật Bảo vệ bằng mật khẩu.
                        setProtect(db, true to false)
                    }
                })
                .addMigrations(*migrations(ctx))
                .build().also { inst = it }
        }
    }
}
