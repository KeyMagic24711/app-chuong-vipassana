package vn.chuongthien.app

import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.AutoBackup
import vn.chuongthien.app.data.AutoBackupWorker
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.PlayPos
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.TodayEdit
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Bản 1.3.1, Bước 4: mục 7 (vị trí phát "Đổi theo ngày" lưu một chỗ, bảng play_pos, Room v8), mục 13 (tự sao lưu giữ 30
 * bản, chuông kêu không sinh bản mới), mục 23 (tự sao lưu chạy bằng WorkManager).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ViTriPhatTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val made = mutableListOf<Long>()
    private val files = mutableListOf<File>()
    private val day = 20_000L

    @Before fun vi() = Lang.set(ctx, Lang.VI)

    @After fun clean() = runBlocking<Unit> {
        // Lần 4e: dọn thẳng trong cơ sở dữ liệu, không qua hẹn lại chuông (test này không cần báo thức).
        db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
        made.forEach { id -> Courses.dropProgram(db, id) }
        db.playPos().deleteOrphans()
        files.forEach { it.deleteRecursively() }
        Prefs(ctx).autoBackup = false
    }

    /** Chuông "Đổi theo ngày" 3 bài (nhạc có sẵn 1, 2, 3). */
    private fun rotate(idx: Int = 0, played: Long = -1) =
        Ext(Ext.ROTATE, listOf(Part(items = listOf(listOf(1L), listOf(2L), listOf(3L)), rotate = true, idx = idx, played = played))).toJson()

    private suspend fun program(name: String, course: Boolean = false): Long =
        db.programs().insert(vn.chuongthien.app.data.Program(name = name, isCourse = course, dayCount = 1, protect = course)).also { made += it }

    private suspend fun bell(programId: Long, name: String = "Chuông đổi bài", parts: String = rotate()): Bell {
        val id = db.bells().insert(Bell(hour = 5, minute = 0, name = name, ringtoneId = 1, programId = programId, parts = parts))
        return db.bells().get(id)!!
    }

    /** Bài phát vào ngày [d] của chuông [id] (đọc vị trí như lúc chuông kêu). */
    private suspend fun itemOn(id: Long, d: Long) = Ext.parse(PlayPos.withPos(db, db.bells().get(id)!!).parts)!!.parts[0].itemOn(d)

    private suspend fun ring(id: Long, d: Long) = PlayPos.markPlayed(db, PlayPos.withPos(db, db.bells().get(id)!!), d)

    @Test fun ringingKeepsBellDataAndBackupFingerprint() = runBlocking<Unit> {
        val b = bell(program("Vị trí phát 1"))
        val before = Backup.fingerprint(ctx)
        ring(b.id, day)
        ring(b.id, day + 1)
        assertEquals(b, db.bells().get(b.id))
        assertEquals(before, Backup.fingerprint(ctx))
        assertEquals(2, itemOn(b.id, day + 2))
    }

    /** Sửa ở Hôm nay (bản riêng của ngày) rồi chuông kêu: hôm sau chuông gốc đi tiếp, không lặp bài. */
    @Test fun editingTodayThenNextDayDoesNotRepeat() = runBlocking<Unit> {
        val src = db.programs().get(program("Vị trí phát 2"))!!
        val b = bell(src.id)
        val shown = PlayPos.withPos(db, b)
        val (o, n) = TodayEdit.toToday(ctx, src, day, shown, shown.copy(name = "Đổi tên hôm nay"))
        BellOps.direct(ctx, o, n)
        val copy = db.programs().overrideOf(src.id, day)!!.let { db.bells().program(it.id).single() }
        assertEquals(b.id, copy.originId)
        ring(copy.id, day)
        assertEquals(1, itemOn(b.id, day + 1))
        // Hôm nay vẫn giống lịch gốc ở phần nhạc: không báo khác vì vị trí phát.
        assertEquals(b.parts, copy.parts)
    }

    /** "Cập nhật ngày này vào lịch gốc" sau khi chuông đã kêu: lịch gốc đi tiếp, không quay về bài 1. */
    @Test fun savingTodayToSourceKeepsPosition() = runBlocking<Unit> {
        val src = db.programs().get(program("Vị trí phát 3"))!!
        val b = bell(src.id)
        ring(b.id, day - 1)
        val shown = PlayPos.withPos(db, b)
        val (o, n) = TodayEdit.toToday(ctx, src, day, shown, shown.copy(name = "Đổi tên"))
        BellOps.direct(ctx, o, n)
        val copyProg = db.programs().overrideOf(src.id, day)!!
        val copy = db.bells().program(copyProg.id).single()
        ring(copy.id, day)
        assertTrue(TodayEdit.saveToSource(ctx, Plan.Day(copyProg, 0, java.time.LocalDate.ofEpochDay(day))))
        val now = db.bells().program(src.id).single()
        assertEquals("Đổi tên", now.name)
        assertEquals(2, itemOn(now.id, day + 1))
    }

    /** Mỗi khóa có vị trí riêng: bắt đầu từ bài 1, hoặc bài chọn tay ở chương trình gốc; khóa sau không đi tiếp khóa trước. */
    @Test fun eachCourseStartsFromTheFirstOrChosenItem() = runBlocking<Unit> {
        val p = db.programs().get(program("Khóa vị trí phát", course = true))!!
        val b = bell(p.id)
        val (c1, m1) = Courses.copyProgram(db, p, runOf = p.id)
        made += c1
        ring(m1.getValue(b.id), day)
        ring(m1.getValue(b.id), day + 1)
        val (c2, m2) = Courses.copyProgram(db, p, runOf = p.id)
        made += c2
        assertEquals(0, itemOn(m2.getValue(b.id), day + 5))
        // Chọn tay bài 3 ở chương trình gốc: khóa mới bắt đầu từ bài 3, chưa phát.
        val shown = PlayPos.withPos(db, b)
        val e = Ext.parse(shown.parts)!!
        BellOps.direct(ctx, shown, shown.copy(parts = e.copy(parts = listOf(e.parts[0].choose(2))).toJson()))
        assertEquals(rotate(), db.bells().get(b.id)!!.parts)
        val (c3, m3) = Courses.copyProgram(db, p, runOf = p.id)
        made += c3
        assertEquals(2, itemOn(m3.getValue(b.id), day + 9))
    }

    /** Lưu ở màn sửa mà không chọn bài: chuông đã kêu trong lúc đang sửa vẫn giữ vị trí mới. */
    @Test fun savingWithoutChoosingKeepsProgressMadeWhileEditing() = runBlocking<Unit> {
        val b = bell(program("Vị trí phát 5"))
        val opened = PlayPos.withPos(db, b)
        ring(b.id, day)
        BellOps.direct(ctx, opened, opened.copy(name = "Tên mới"))
        assertEquals(1, itemOn(b.id, day + 1))
        assertEquals(rotate(), db.bells().get(b.id)!!.parts)
    }

    @Test fun migrationSevenToEightMovesPositions() = runBlocking {
        val file = ctx.getDatabasePath("mig7.db").also { it.parentFile?.mkdirs(); it.delete() }
        val origin = rotate(idx = 1, played = day - 1).replace("'", "''")
        val todayCopy = rotate(idx = 2, played = day).replace("'", "''")
        val course = rotate(idx = 2, played = day - 3).replace("'", "''")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { s ->
            listOf(
                "CREATE TABLE ringtone (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL, durationMs INTEGER NOT NULL, builtIn INTEGER NOT NULL, createdAt INTEGER NOT NULL, remoteKey TEXT)",
                "CREATE TABLE program (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, isCourse INTEGER NOT NULL, dayCount INTEGER NOT NULL, dayLabels TEXT NOT NULL, createdAt INTEGER NOT NULL, runOf INTEGER, forDay INTEGER, startIndex INTEGER NOT NULL DEFAULT 0, startPinned INTEGER NOT NULL DEFAULT 0, groupSit INTEGER NOT NULL DEFAULT 0, protect INTEGER NOT NULL DEFAULT 0, numbered INTEGER NOT NULL DEFAULT 1)",
                "CREATE TABLE bell (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, name TEXT NOT NULL, ringtoneId INTEGER NOT NULL, enabled INTEGER NOT NULL, programId INTEGER NOT NULL DEFAULT 1, day INTEGER NOT NULL DEFAULT 0, parts TEXT)",
                "CREATE INDEX index_bell_programId_day ON bell (programId, day)",
                "CREATE TABLE course_run (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, programId INTEGER NOT NULL, name TEXT NOT NULL, startDay INTEGER NOT NULL, copyId INTEGER NOT NULL, dayCount INTEGER NOT NULL, remind INTEGER NOT NULL, remindSent INTEGER NOT NULL, endedAt INTEGER NOT NULL, endNotified INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                "CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bellName TEXT NOT NULL, scheduledAt INTEGER NOT NULL, status TEXT NOT NULL, output TEXT NOT NULL, detail TEXT NOT NULL, at INTEGER NOT NULL)",
                "CREATE INDEX index_history_at ON history (at)",
                "INSERT INTO ringtone VALUES (1, '1 tiếng chuông', 'raw:bell_1', 12000, 1, 0, NULL)",
                "INSERT INTO program VALUES (1, 'Ngày không có khóa thiền', 0, 1, '', 0, NULL, NULL, 0, 0, 0, 0, 1)",
                "INSERT INTO program VALUES (2, 'Ngày không có khóa thiền', 0, 1, '', 0, 1, $day, 0, 0, 0, 0, 1)",
                "INSERT INTO program VALUES (3, 'Khóa 10 ngày', 1, 1, '', 0, NULL, NULL, 0, 0, 0, 1, 1)",
                "INSERT INTO bell VALUES (1, 5, 0, 'Tụng sáng', 1, 1, 1, 0, '$origin')",
                "INSERT INTO bell VALUES (2, 5, 0, 'Tụng sáng', 1, 1, 2, 0, '$todayCopy')",
                "INSERT INTO bell VALUES (3, 4, 0, 'Thức dậy', 1, 1, 1, 0, NULL)",
                "INSERT INTO bell VALUES (4, 6, 0, 'Pháp thoại', 1, 1, 3, 0, '$course')",
                "INSERT INTO course_run VALUES (1, 3, 'Khóa 10 ngày', ${day + 30}, 0, 0, 1, 0, 0, 0, 0)",
                "PRAGMA user_version = 7",
            ).forEach { s.execSQL(it) }
        }
        val m = Room.databaseBuilder(ctx, AppDb::class.java, "mig7.db").addMigrations(*AppDb.migrations(ctx)).allowMainThreadQueries().build()
        try {
            val bells = m.bells().all().associateBy { it.id }
            assertEquals(setOf(1L, 2L, 3L, 4L), bells.keys)
            assertEquals(listOf("Tụng sáng", "Tụng sáng", "Thức dậy", "Pháp thoại"), listOf(1L, 2L, 3L, 4L).map { bells.getValue(it).name })
            assertEquals(1L, bells.getValue(2).originId)
            assertNull(bells.getValue(1).originId)
            assertNull(bells.getValue(3).parts)
            listOf(1L, 2L, 4L).forEach { assertEquals(rotate(), bells.getValue(it).parts) }
            val pos = m.playPos().all().associateBy { it.bellId }
            // Bản riêng Hôm nay đi xa hơn: chuông gốc lấy vị trí đó.
            assertEquals(2, pos.getValue(1).idx)
            assertEquals(day, pos.getValue(1).played)
            assertEquals(2, pos.getValue(4).idx)
            assertEquals(setOf(1L, 4L), pos.keys)
            assertEquals(3, m.programs().all().size + m.programs().overrides().size)
            assertEquals(1, m.runs().all().size)
        } finally {
            m.close()
        }
    }

    /** File sao lưu bản 1.3 (schema 7, vị trí nằm trong JSON) vẫn nhập được và giữ vị trí phát. */
    @Test fun importingAnOldBackupKeepsPosition() = runBlocking<Unit> {
        val p = program("Vị trí phát 7")
        bell(p)
        val tmp = Files.createTempDirectory("saoluu7").toFile().also { files += it }
        val cur = File(tmp, "hien-tai.zip")
        cur.outputStream().use { Backup.write(ctx, it) }
        // Đổi file vừa xuất thành dạng schema 7: bỏ bảng play_pos, cột originId; vị trí của chuông thử nằm trong JSON.
        val data = java.util.zip.ZipInputStream(cur.inputStream()).use { z ->
            generateSequence { z.nextEntry }.first { it.name == "data.json" }
            JSONObject(z.readBytes().toString(Charsets.UTF_8))
        }
        data.put("schema", 7).remove("play_pos")
        val arr = data.getJSONArray("bell")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            o.remove("originId")
            if (o.optString("name") == "Chuông đổi bài") o.put("parts", rotate(idx = 1, played = day))
        }
        val old = File(tmp, "cu.zip")
        ZipOutputStream(old.outputStream()).use { z -> z.putNextEntry(ZipEntry("data.json")); z.write(data.toString().toByteArray()); z.closeEntry() }
        Backup.importFrom(ctx, Uri.fromFile(old))
        val b = db.bells().all().single { it.name == "Chuông đổi bài" }
        assertEquals(rotate(), b.parts)
        assertEquals(2, itemOn(b.id, day + 1))
        // Sau khi nhập, chương trình thử vẫn có (để dọn): ghi lại id mới.
        made += b.programId
    }

    /** Mục 13: tự sao lưu giữ 30 bản mới nhất, bản cũ nhất bị xóa. */
    @Test fun autoBackupKeepsThirtyNewest() = runBlocking {
        val dir = DocumentFile.fromFile(Files.createTempDirectory("saoluu30").toFile().also { files += it })
        Prefs(ctx).lastBackupHash = ""
        var t = 1_800_000_000_000L
        val names = ArrayList<String>()
        repeat(Backup.AUTO_KEEP + 2) { i ->
            made += db.programs().insert(vn.chuongthien.app.data.Program(name = "Sao lưu 30 · $i", isCourse = false, dayCount = 1))
            t += 3_600_000L
            assertNull(Backup.autoInto(ctx, dir, t))
            names += Backup.fileName(t)
        }
        val left = Backup.autoList(dir).map { it.name }
        assertEquals(Backup.AUTO_KEEP, left.size)
        assertEquals(names.takeLast(Backup.AUTO_KEEP).toSet(), left.toSet())
    }

    /**
     * Mục 23: việc dọn hằng ngày chỉ hẹn một việc nền duy nhất; việc đó không sao lưu được thì không ghi ngày.
     * Lần 4b: hẹn việc chạy ở luồng phụ, luồng chính vẫn được cho chạy trong lúc chờ (Lần 4 chờ thẳng trên luồng chính,
     * nghi WorkManager cần luồng chính để báo xong nên cả job unit treo tới hết giờ).
     */
    @Test fun autoBackupRunsAsOneBackgroundJob() {
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx, Configuration.Builder().setExecutor(SynchronousExecutor()).build())
        val p = Prefs(ctx)
        p.autoBackup = true
        p.lastBackupDay = -1
        p.backupTreeUri = ""
        assertTrue(AutoBackup.due(ctx))
        val pool = java.util.concurrent.Executors.newSingleThreadExecutor()
        try {
            val f = pool.submit<Int> {
                assertTrue(AutoBackup.schedule(ctx))
                assertTrue(AutoBackup.schedule(ctx))
                WorkManager.getInstance(ctx).getWorkInfosForUniqueWork(AutoBackup.NAME).get(10, java.util.concurrent.TimeUnit.SECONDS).size
            }
            val end = System.currentTimeMillis() + 15_000
            while (!f.isDone && System.currentTimeMillis() < end) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(20) }
            assertEquals(1, f.get(1, java.util.concurrent.TimeUnit.SECONDS))
        } finally { pool.shutdownNow() }
        assertEquals(ListenableWorker.Result.success(), runBlocking { TestListenableWorkerBuilder<AutoBackupWorker>(ctx).build().doWork() })
        // Chưa chọn thư mục: lỗi ghi lại, chưa tính là đã sao lưu hôm nay.
        assertEquals(-1L, p.lastBackupDay)
        assertTrue(p.lastBackupError.isNotEmpty())
    }
}
