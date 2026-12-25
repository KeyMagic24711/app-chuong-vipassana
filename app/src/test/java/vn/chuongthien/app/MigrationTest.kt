package vn.chuongthien.app

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb

/** Cài đè lên bản 0.1.10–0.1.16 (cơ sở dữ liệu phiên bản 3) phải giữ nguyên chương trình, chuông và lịch khóa. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    @Test fun upgradeFromVersion3KeepsData() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = ctx.getDatabasePath("mig3.db").also { it.parentFile?.mkdirs(); it.delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            listOf(
                "CREATE TABLE ringtone (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL, durationMs INTEGER NOT NULL, builtIn INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE program (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, isCourse INTEGER NOT NULL, dayCount INTEGER NOT NULL, dayLabels TEXT NOT NULL, createdAt INTEGER NOT NULL, runOf INTEGER, forDay INTEGER)",
                "CREATE TABLE bell (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, name TEXT NOT NULL, ringtoneId INTEGER NOT NULL, enabled INTEGER NOT NULL, programId INTEGER NOT NULL DEFAULT 1, day INTEGER NOT NULL DEFAULT 0, parts TEXT)",
                "CREATE INDEX index_bell_programId_day ON bell (programId, day)",
                "CREATE TABLE course_run (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, programId INTEGER NOT NULL, name TEXT NOT NULL, startDay INTEGER NOT NULL, copyId INTEGER NOT NULL, dayCount INTEGER NOT NULL, remind INTEGER NOT NULL, remindSent INTEGER NOT NULL, endedAt INTEGER NOT NULL, endNotified INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bellName TEXT NOT NULL, scheduledAt INTEGER NOT NULL, status TEXT NOT NULL, output TEXT NOT NULL, detail TEXT NOT NULL, at INTEGER NOT NULL)",
                "CREATE INDEX index_history_at ON history (at)",
                "INSERT INTO ringtone VALUES (1, '1 tiếng chuông', 'raw:bell_1', 0, 1, 0)",
                "INSERT INTO program VALUES (1, 'Ngày thường', 0, 1, '', 0, NULL, NULL)",
                "INSERT INTO program VALUES (2, 'Khoá 10 ngày', 1, 12, '', 0, NULL, NULL)",
                "INSERT INTO bell VALUES (1, 5, 0, 'Thức dậy', 1, 1, 1, 0, NULL)",
                "INSERT INTO bell VALUES (2, 4, 0, 'Thức dậy', 1, 1, 2, 3, NULL)",
                "INSERT INTO course_run VALUES (1, 2, 'Khoá 10 ngày', 20000, 0, 0, 1, 0, 0, 0, 0)",
                "INSERT INTO history VALUES (1, 'Thức dậy', 0, 'ok', 'Loa ngoài', '', 0)",
                "PRAGMA user_version = 3",
            ).forEach { db.execSQL(it) }
        }
        val db = Room.databaseBuilder(ctx, AppDb::class.java, "mig3.db")
            .addMigrations(*AppDb.migrations(ctx))
            .allowMainThreadQueries().build()
        val programs = db.programs().all()
        assertEquals(setOf("Ngày không có khóa thiền", "Khoá 10 ngày"), programs.map { it.name }.toSet())
        assertEquals(0, programs.first { it.isCourse }.startIndex)
        assertEquals(2, db.bells().all().size)
        assertEquals(20000L, db.runs().all().single().startDay)
        db.close()
    }

    /** Bản đầu tiên (CSDL phiên bản 1) đi hết mọi lần nâng tới phiên bản 9: chuông hằng ngày vào chương trình mặc định, có thêm khóa 10 ngày mẫu. */
    @Test fun upgradeFromVersion1ToNow() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = ctx.getDatabasePath("mig1.db").also { it.parentFile?.mkdirs(); it.delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            listOf(
                "CREATE TABLE ringtone (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL, durationMs INTEGER NOT NULL, builtIn INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE bell (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, name TEXT NOT NULL, ringtoneId INTEGER NOT NULL, enabled INTEGER NOT NULL)",
                "CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bellName TEXT NOT NULL, scheduledAt INTEGER NOT NULL, status TEXT NOT NULL, output TEXT NOT NULL, detail TEXT NOT NULL, at INTEGER NOT NULL)",
                "CREATE INDEX index_history_at ON history (at)",
                "INSERT INTO ringtone VALUES (1, '1 tiếng chuông', 'raw:bell_1', 0, 1, 0)",
                "INSERT INTO bell VALUES (7, 3, 21, 'Chuông của tôi', 1, 0)",
                "INSERT INTO history VALUES (1, 'Thức dậy', 5, 'missed', 'Loa ngoài', 'Máy tắt nguồn', 0)",
                "PRAGMA user_version = 1",
            ).forEach { db.execSQL(it) }
        }
        val db = Room.databaseBuilder(ctx, AppDb::class.java, "mig1.db").addMigrations(*AppDb.migrations(ctx)).allowMainThreadQueries().build()
        try {
            val mine = db.bells().all().single { it.name == "Chuông của tôi" }
            assertEquals(listOf<Any>(7L, 3, 21, false, 1L, 0), listOf<Any>(mine.id, mine.hour, mine.minute, mine.enabled, mine.programId, mine.day))
            val p = db.programs().all()
            assertEquals("Ngày không có khóa thiền", p.single { it.id == 1L }.name)
            assertTrue(p.any { it.isCourse && it.dayCount == 12 })
            assertTrue(p.all { it.dayGroups.isEmpty() && it.meta.isEmpty() })
            assertEquals(10, db.openHelper.readableDatabase.version)
        } finally { db.close() }
    }

    /**
     * Bản 1.1a (CSDL phiên bản 4) lên 1.2: Thiền chung thành Hiện thanh thời gian khi phát, Bảo vệ bằng mật khẩu lấy
     * theo 2 quyền "Sửa chương trình" cũ, mọi chương trình đánh số ngày; nhãn ngày giữ nguyên.
     */
    @Test fun upgradeFromVersion4SetsSwitches() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        Lang.set(ctx, Lang.VI)
        // Máy cũ: bỏ tích "Sửa chương trình Khóa thiền", tích "Tạo, sửa chương trình thường".
        ctx.dps().getSharedPreferences("chuong", 0).edit().putStringSet("locked", setOf("PROGRAM_EDIT", "DEFAULT_MODE")).commit()
        val file = ctx.getDatabasePath("mig4.db").also { it.parentFile?.mkdirs(); it.delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            listOf(
                "CREATE TABLE ringtone (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL, durationMs INTEGER NOT NULL, builtIn INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE program (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, isCourse INTEGER NOT NULL, dayCount INTEGER NOT NULL, dayLabels TEXT NOT NULL, createdAt INTEGER NOT NULL, runOf INTEGER, forDay INTEGER, startIndex INTEGER NOT NULL DEFAULT 0, startPinned INTEGER NOT NULL DEFAULT 0, groupSit INTEGER NOT NULL DEFAULT 0)",
                "CREATE TABLE bell (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, name TEXT NOT NULL, ringtoneId INTEGER NOT NULL, enabled INTEGER NOT NULL, programId INTEGER NOT NULL DEFAULT 1, day INTEGER NOT NULL DEFAULT 0, parts TEXT)",
                "CREATE INDEX index_bell_programId_day ON bell (programId, day)",
                "CREATE TABLE course_run (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, programId INTEGER NOT NULL, name TEXT NOT NULL, startDay INTEGER NOT NULL, copyId INTEGER NOT NULL, dayCount INTEGER NOT NULL, remind INTEGER NOT NULL, remindSent INTEGER NOT NULL, endedAt INTEGER NOT NULL, endNotified INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bellName TEXT NOT NULL, scheduledAt INTEGER NOT NULL, status TEXT NOT NULL, output TEXT NOT NULL, detail TEXT NOT NULL, at INTEGER NOT NULL)",
                "CREATE INDEX index_history_at ON history (at)",
                "INSERT INTO program VALUES (1, 'Ngày thường', 0, 1, '', 0, NULL, NULL, 0, 0, 0)",
                "INSERT INTO program VALUES (2, 'Khoá 10 ngày', 1, 3, 'Ngày đến\n\nNgày về', 0, NULL, NULL, 1, 1, 0)",
                "INSERT INTO program VALUES (3, 'Thiền nhóm', 0, 1, '', 0, NULL, NULL, 0, 0, 1)",
                "INSERT INTO bell VALUES (1, 5, 0, 'Thức dậy', 1, 1, 2, 2, NULL)",
                "PRAGMA user_version = 4",
            ).forEach { db.execSQL(it) }
        }
        val db = Room.databaseBuilder(ctx, AppDb::class.java, "mig4.db")
            .addMigrations(*AppDb.migrations(ctx))
            .allowMainThreadQueries().build()
        try {
            val p = db.programs().all().associateBy { it.id }
            assertEquals(listOf(false, false, true), listOf(1L, 2L, 3L).map { p.getValue(it).showSeek })
            assertEquals(listOf(true, false, true), listOf(1L, 2L, 3L).map { p.getValue(it).protect })
            assertTrue(p.values.all { it.numbered })
            val k = p.getValue(2)
            assertEquals(1, k.startIndex)
            assertEquals("Ngày đến", k.label(0))
            assertEquals("Ngày -1 · Ngày đến", k.fullDayName(0))
            assertEquals("Ngày 1 · Ngày về", k.fullDayName(2))
            assertEquals(1, db.bells().all().size)
        } finally {
            db.close()
            ctx.dps().getSharedPreferences("chuong", 0).edit().remove("locked").commit()
        }
    }

    /** Bản 1.2 (CSDL phiên bản 6) lên 1.3: nhạc có thêm cột remoteKey (bài kho), mọi nhạc cũ để trống; dữ liệu giữ nguyên. */
    @Test fun upgradeFromVersion6AddsRemoteKey() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = ctx.getDatabasePath("mig6.db").also { it.parentFile?.mkdirs(); it.delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            listOf(
                "CREATE TABLE ringtone (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL, durationMs INTEGER NOT NULL, builtIn INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE program (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, isCourse INTEGER NOT NULL, dayCount INTEGER NOT NULL, dayLabels TEXT NOT NULL, createdAt INTEGER NOT NULL, runOf INTEGER, forDay INTEGER, startIndex INTEGER NOT NULL DEFAULT 0, startPinned INTEGER NOT NULL DEFAULT 0, groupSit INTEGER NOT NULL DEFAULT 0, protect INTEGER NOT NULL DEFAULT 0, numbered INTEGER NOT NULL DEFAULT 1)",
                "CREATE TABLE bell (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, name TEXT NOT NULL, ringtoneId INTEGER NOT NULL, enabled INTEGER NOT NULL, programId INTEGER NOT NULL DEFAULT 1, day INTEGER NOT NULL DEFAULT 0, parts TEXT)",
                "CREATE INDEX index_bell_programId_day ON bell (programId, day)",
                "CREATE TABLE course_run (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, programId INTEGER NOT NULL, name TEXT NOT NULL, startDay INTEGER NOT NULL, copyId INTEGER NOT NULL, dayCount INTEGER NOT NULL, remind INTEGER NOT NULL, remindSent INTEGER NOT NULL, endedAt INTEGER NOT NULL, endNotified INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bellName TEXT NOT NULL, scheduledAt INTEGER NOT NULL, status TEXT NOT NULL, output TEXT NOT NULL, detail TEXT NOT NULL, at INTEGER NOT NULL)",
                "CREATE INDEX index_history_at ON history (at)",
                "INSERT INTO ringtone VALUES (1, '1 tiếng chuông', 'raw:bell_1', 0, 1, 0)",
                "INSERT INTO ringtone VALUES (5, 'Bài tụng', 'file:123_Bai tung.mp3', 60000, 0, 0)",
                "INSERT INTO program VALUES (1, 'Ngày không có khóa thiền', 0, 1, '', 0, NULL, NULL, 0, 0, 0, 0, 1)",
                "INSERT INTO bell VALUES (1, 5, 0, 'Thức dậy', 5, 1, 1, 0, NULL)",
                "PRAGMA user_version = 6",
            ).forEach { db.execSQL(it) }
        }
        val db = Room.databaseBuilder(ctx, AppDb::class.java, "mig6.db")
            .addMigrations(*AppDb.migrations(ctx))
            .allowMainThreadQueries().build()
        try {
            val tones = db.ringtones().all().associateBy { it.id }
            assertEquals(setOf(1L, 5L), tones.keys)
            assertTrue(tones.values.all { it.remoteKey == null })
            assertEquals("Bài tụng", tones.getValue(5).name)
            assertEquals(5L, db.bells().all().single().ringtoneId)
            assertEquals("Ngày không có khóa thiền", db.programs().all().single().name)
        } finally {
            db.close()
        }
    }
}
