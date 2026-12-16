package vn.chuongthien.app

import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Seed
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Bản 1.2 (anh đổi 16/12/2026): chương trình mặc định tên "Ngày không có khóa thiền" thay cho "Ngày thường".
 * Cài mới, cài đè lên bản thử cũ (CSDL 5) và nhập file sao lưu cũ đều ra tên mới; chuông giữ nguyên.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DefaultNameTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    // Lang.set và TextSize.load ghi vào state của Compose. Không có rule Compose thì thay đổi đó treo lại
    // và các test giao diện chạy sau (EditTimeTest, HomeModeTest, LockUiTest…) không bao giờ rảnh (Lần 28).
    @get:Rule val rule = createComposeRule()

    @After fun flush() {
        Lang.set(ctx, Lang.VI)
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    @Test fun freshInstallUsesNewNameInBothLanguages() = runBlocking<Unit> {
        val p = AppDb.get(ctx).programs().get(Seed.DEFAULT_ID)!!
        assertEquals("Ngày không có khóa thiền", p.name)
        try {
            Lang.set(ctx, Lang.VI)
            assertEquals("Ngày không có khóa thiền", p.label)
            Lang.set(ctx, Lang.EN)
            assertEquals("Between courses", p.label)
        } finally {
            Lang.set(ctx, Lang.VI)
        }
    }

    @Test fun upgradeFromVersion5RenamesOldDefault() = runBlocking<Unit> {
        val file = ctx.getDatabasePath("mig5.db").also { it.parentFile?.mkdirs(); it.delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            listOf(
                "CREATE TABLE ringtone (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL, durationMs INTEGER NOT NULL, builtIn INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE program (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, isCourse INTEGER NOT NULL, dayCount INTEGER NOT NULL, dayLabels TEXT NOT NULL, createdAt INTEGER NOT NULL, runOf INTEGER, forDay INTEGER, startIndex INTEGER NOT NULL DEFAULT 0, startPinned INTEGER NOT NULL DEFAULT 0, groupSit INTEGER NOT NULL DEFAULT 0, protect INTEGER NOT NULL DEFAULT 0, numbered INTEGER NOT NULL DEFAULT 1)",
                "CREATE TABLE bell (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, name TEXT NOT NULL, ringtoneId INTEGER NOT NULL, enabled INTEGER NOT NULL, programId INTEGER NOT NULL DEFAULT 1, day INTEGER NOT NULL DEFAULT 0, parts TEXT)",
                "CREATE INDEX index_bell_programId_day ON bell (programId, day)",
                "CREATE TABLE course_run (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, programId INTEGER NOT NULL, name TEXT NOT NULL, startDay INTEGER NOT NULL, copyId INTEGER NOT NULL, dayCount INTEGER NOT NULL, remind INTEGER NOT NULL, remindSent INTEGER NOT NULL, endedAt INTEGER NOT NULL, endNotified INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bellName TEXT NOT NULL, scheduledAt INTEGER NOT NULL, status TEXT NOT NULL, output TEXT NOT NULL, detail TEXT NOT NULL, at INTEGER NOT NULL)",
                "CREATE INDEX index_history_at ON history (at)",
                "INSERT INTO program VALUES (1, 'Ngày thường', 0, 1, '', 0, NULL, NULL, 0, 0, 0, 0, 1)",
                "INSERT INTO program VALUES (2, 'Khoá 10 ngày', 1, 12, '', 0, NULL, NULL, 1, 1, 0, 1, 1)",
                "INSERT INTO program VALUES (3, 'Thiền nhóm', 0, 1, '', 0, NULL, NULL, 0, 0, 1, 0, 1)",
                "INSERT INTO bell VALUES (1, 5, 0, 'Thức dậy 5.00', 1, 1, 1, 0, NULL)",
                "INSERT INTO bell VALUES (2, 7, 0, 'Ăn sáng 7.00', 1, 1, 1, 0, NULL)",
                "PRAGMA user_version = 5",
            ).forEach { db.execSQL(it) }
        }
        val db = Room.databaseBuilder(ctx, AppDb::class.java, "mig5.db")
            .addMigrations(*AppDb.migrations(ctx))
            .allowMainThreadQueries().build()
        try {
            val p = db.programs().all().associateBy { it.id }
            assertEquals("Ngày không có khóa thiền", p.getValue(1).name)
            assertEquals("Khoá 10 ngày", p.getValue(2).name)
            assertEquals("Thiền nhóm", p.getValue(3).name)
            assertEquals(true, p.getValue(2).protect)
            assertEquals(listOf("Thức dậy 5.00", "Ăn sáng 7.00"), db.bells().all().filter { it.programId == 1L }.map { it.name })
        } finally {
            db.close()
        }
    }

    @Test fun importingOldBackupRenamesOldDefault() = runBlocking<Unit> {
        val db = AppDb.get(ctx)
        val bellsBefore = db.bells().all().size
        // File sao lưu từ bản thử cũ: schema 5, chương trình mặc định còn tên "Ngày thường".
        val out = ByteArrayOutputStream().also { Backup.write(ctx, it) }
        val old = ByteArrayOutputStream()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zin ->
            ZipOutputStream(old).use { zout ->
                while (true) {
                    val e = zin.nextEntry ?: break
                    var bytes = zin.readBytes()
                    if (e.name == "data.json") {
                        val d = JSONObject(bytes.toString(Charsets.UTF_8)).put("schema", 5)
                        val progs = d.getJSONArray("program")
                        for (i in 0 until progs.length()) {
                            val o = progs.getJSONObject(i)
                            if (o.getLong("id") == Seed.DEFAULT_ID) o.put("name", "Ngày thường")
                        }
                        bytes = d.toString().toByteArray(Charsets.UTF_8)
                    }
                    zout.putNextEntry(ZipEntry(e.name)); zout.write(bytes); zout.closeEntry()
                }
            }
        }
        val f = File(ctx.cacheDir, "sao-luu-cu.zip").apply { writeBytes(old.toByteArray()) }
        Backup.importFrom(ctx, Uri.fromFile(f))
        assertEquals("Ngày không có khóa thiền", db.programs().get(Seed.DEFAULT_ID)!!.name)
        assertEquals(bellsBefore, db.bells().all().size)
        f.delete()
    }
}
