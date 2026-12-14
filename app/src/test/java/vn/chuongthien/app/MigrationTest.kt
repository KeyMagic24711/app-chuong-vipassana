package vn.chuongthien.app

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
            .addMigrations(AppDb.MIGRATION_1_2, AppDb.MIGRATION_2_3, AppDb.MIGRATION_3_4)
            .allowMainThreadQueries().build()
        val programs = db.programs().all()
        assertEquals(setOf("Ngày thường", "Khoá 10 ngày"), programs.map { it.name }.toSet())
        assertEquals(0, programs.first { it.isCourse }.startIndex)
        assertEquals(2, db.bells().all().size)
        assertEquals(20000L, db.runs().all().single().startDay)
        db.close()
    }
}
