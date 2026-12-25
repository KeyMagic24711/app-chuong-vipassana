package vn.chuongthien.app

import android.app.Application
import androidx.compose.runtime.snapshots.Snapshot
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.*
import vn.chuongthien.app.ui.TimeInput
import vn.chuongthien.app.ui.isExtraSong
import java.time.LocalDate
import java.time.ZoneId
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Bản 1.6b, đợt 1: đổi cho ngày nào (R, AM), lựa chọn của khóa (E), kiểu giờ (BB), nhạc mở đầu mã hóa (F). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Ban16bBuoc3Test {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private val today = LocalDate.now()

    @Before fun start() { Lang.set(ctx, Lang.VI); Hours.set(ctx, false) }

    @After fun clean() {
        Hours.set(ctx, false)
        OpenGs.key = ByteArray(0)
        runBlocking {
            db.runs().all().forEach { Courses.delete(ctx, it) }
            db.programs().all().filter { it.id > 2L }.forEach { Courses.dropProgram(db, it.id) }
            Plan.setDefault(ctx, Seed.DEFAULT_ID)
        }
        Snapshot.sendApplyNotifications()
        // Đổi kiểu giờ là ghi trạng thái Compose: chạy hết việc của luồng chính, không thì lớp test giao diện chạy sau trong cùng JVM bị treo.
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    /** Khóa 10 ngày đang ở Ngày [num]; trả về lịch khóa đã có bản chạy riêng. */
    private suspend fun course(num: Int, meta: String = ""): CourseRun = db.runs().get(Courses.startNow(ctx, 2, num, meta))!!
    private fun at(h: Int, m: Int) = today.atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private suspend fun bell(pid: Long, day: Int, h: Int, m: Int) = db.bells().day(pid, day).firstOrNull { it.hour == h && it.minute == m }
    private suspend fun dayOf(r: CourseRun) = db.programs().get(r.copyId)!!.startIndex + (today.toEpochDay() - r.startDay).toInt()

    @Test fun changeTodayAndLaterDays() = runBlocking {
        val r = course(2)
        val d = dayOf(r)
        val b = bell(r.copyId, d, 21, 0) ?: db.bells().day(r.copyId, d).first { x -> BellScope.where(ctx, x, today, now = at(0, 0))!!.later.size >= 5 }
        val w = BellScope.where(ctx, b, today, now = at(0, 0))!!
        assertFalse(w.past); assertTrue(w.course); assertTrue(w.later.first() > d)
        val new = b.copy(minute = b.minute + 1)
        val n = BellScope.applyFrom(ctx, b, new, w.later)
        assertEquals(w.later.size + 1, n.days + n.skipped)
        assertEquals(new.minute, db.bells().get(b.id)!!.minute)
        // Các ngày trước và mẫu khóa không đổi.
        assertNotNull(bell(2, d, b.hour, b.minute))
        assertNotNull(bell(r.copyId, w.later.first(), new.hour, new.minute))
    }

    @Test fun rungBellChangesLaterDaysOnly() = runBlocking {
        val r = course(2)
        val d = dayOf(r)
        val b = bell(r.copyId, d, 4, 0)!!
        val w = BellScope.where(ctx, b, today, now = at(12, 0))!!
        assertTrue(w.past)
        val base = BellScope.nextOf(ctx, b, w)!!
        assertEquals(w.later.first(), base.day)
        BellScope.applyLater(ctx, b, base, base.copy(id = base.id, programId = b.programId, day = b.day, minute = 7), w, w.later)
        assertEquals(0, db.bells().get(b.id)!!.minute)
        w.later.forEach { assertNotNull("ngày $it", bell(r.copyId, it, 4, 7)); assertNull(bell(r.copyId, it, 4, 0)) }
        // Mở lại: ngày mai đã đổi giờ vẫn tìm ra, theo tên và giờ gần nhất.
        val again = BellScope.where(ctx, b, today, now = at(12, 0))!!
        assertEquals(w.later, again.later)
        assertEquals(7, BellScope.nextOf(ctx, b, again)!!.minute)
        // Xóa từ ngày mai.
        BellScope.applyLater(ctx, b, BellScope.nextOf(ctx, b, again)!!, null, again, again.later)
        assertNotNull(db.bells().get(b.id))
        assertTrue(BellScope.where(ctx, b, today, now = at(12, 0))!!.later.isEmpty())
    }

    @Test fun rungEverydayBellKeepsToday() = runBlocking {
        val src = Plan.defaultProgram(ctx)!!
        val b = db.bells().day(src.id, 0).first()
        val w = BellScope.where(ctx, b, today, now = at(23, 59))!!
        assertTrue(w.past); assertFalse(w.course); assertTrue(w.everyday)
        val base = BellScope.nextOf(ctx, b, w)!!
        val min = (b.minute + 3) % 60
        BellScope.applyLater(ctx, b, base, base.copy(minute = min), w, emptyList())
        assertNotNull("lịch gốc đổi", bell(src.id, 0, b.hour, min))
        val main = Plan.of(ctx, today).main
        assertNotEquals("hôm nay có bản riêng", src.id, main.program.id)
        assertNotNull("hôm nay giữ giờ cũ", bell(main.program.id, main.day, b.hour, b.minute))
        LaterNote.put(ctx, today, b, b.hour * 60 + min, today.plusDays(1), true)
        assertEquals("Từ mai: " + Courses.hhmm(b.hour * 60 + min), LaterNote.of(ctx, today, b))
        assertNull(LaterNote.of(ctx, today.plusDays(1), b))
        LaterNote.put(ctx, today, b, -1, today.plusDays(1), false)
        assertEquals("Ngày mai: đã xóa", LaterNote.of(ctx, today, b))
    }

    @Test fun sittingAt14AndDohaChoices() = runBlocking {
        val tpl = db.programs().get(2)!!
        val s0 = CourseOpt.of(db, tpl)
        assertEquals(false, s0.early); assertEquals(true, s0.doha); assertEquals(6 * 60 + 34, s0.dohaAt)
        // Chọn lúc xếp khóa: ghi trong lịch, áp vào bản chạy riêng khi khóa bắt đầu; mẫu gốc không đổi.
        val meta = CourseOpt.with(CourseRun(programId = 2, name = "", startDay = 0), true, false).meta
        val r = course(0, meta)
        val day1 = tpl.startIndex + 1
        assertNotNull(bell(r.copyId, day1, 13, 50)); assertNull(bell(r.copyId, day1, 14, 20)); assertNotNull(bell(2, day1, 14, 20))
        assertNotNull("chỉ Ngày 1 đổi", bell(r.copyId, day1 + 1, 14, 20))
        val copy = db.programs().get(r.copyId)!!
        assertEquals(true, CourseOpt.of(db, copy).early); assertEquals(false, CourseOpt.of(db, copy).doha)
        assertTrue(db.bells().program(copy.id).filter(CourseOpt::isDoha).isNotEmpty())
        // Đổi lại về mặc định: đúng như mẫu.
        CourseOpt.change(ctx, r, early = false, doha = true)
        fun key(l: List<Bell>) = l.map { listOf(it.hour, it.minute, it.name, it.parts) }.sortedBy { it.toString() }
        assertEquals(key(db.bells().day(2, day1)), key(db.bells().day(copy.id, day1)))
        assertEquals(true, CourseOpt.of(db, copy).doha)
        // Chuông liên quan đã bị xóa thì ẩn dòng giờ, còn dòng Doha.
        db.bells().delete(bell(copy.id, day1, 14, 20)!!)
        assertNull(CourseOpt.of(db, copy).early); assertEquals(true, CourseOpt.of(db, copy).doha)
        // Hỏi tới 13:40 Ngày 1.
        val sit = s0.sit!!
        assertTrue(CourseOpt.sitOpen(sit, day1 - 1, 1200)); assertTrue(CourseOpt.sitOpen(sit, day1, 13 * 60 + 39))
        assertFalse(CourseOpt.sitOpen(sit, day1, 13 * 60 + 40)); assertFalse(CourseOpt.sitOpen(sit, day1 + 1, 0)); assertTrue("Ngày -1 đã hỏi", CourseOpt.sitOpen(sit, day1 - 2, 0)); assertFalse(CourseOpt.sitOpen(sit, day1 - 3, 0))
    }

    @Test fun otherCoursesHaveNoChoices() = runBlocking {
        val (id, _) = Presets.install(ctx, "khoa-3-ngay")
        assertFalse(CourseOpt.of(db, db.programs().get(id)!!).any)
    }

    @Test fun twelveHourClockIsDisplayOnly() {
        val b = Bell(hour = 14, minute = 30, name = "Thiền chung 14:30", ringtoneId = 0, programId = 1, day = 0)
        assertEquals("Thiền chung 14:30", b.shownName)
        Hours.set(ctx, true)
        assertEquals("Thiền chung 2:30 PM", b.shownName); assertEquals("Thiền chung 14:30", b.editName)
        assertEquals("2:30 PM", Courses.hhmm(870)); assertEquals("12:05 AM", Hours.hm(0, 5)); assertEquals("12:00 PM", Hours.hm(12, 0))
        assertEquals("Đã kêu lúc 6:30 AM, 9:00 PM", Hours.text("Đã kêu lúc 06:30, 21:00"))
        assertEquals("1:02:33", Hours.text("1:02:33")); assertEquals("6:30 AM", Hours.text("6:30 AM"))
        assertEquals("14:30", Hours.stored { Hours.hm(14, 30) })
        assertFalse("chữ ghi xuống dữ liệu vẫn 24 giờ", both { Courses.hhmm(870) }.contains("PM"))
        assertEquals("230", TimeInput.field(14, 30)); assertEquals(14 to 30, TimeInput.read("230", 14)); assertEquals(2 to 30, TimeInput.read("230", 4))
        assertEquals(0 to 15, TimeInput.read("1215", 3)); assertEquals(12 to 15, TimeInput.read("1215", 13)); assertEquals(21 to 0, TimeInput.read("2100", 4))
        // Có trong sao lưu, và là cài đặt riêng của máy.
        assertEquals(true, Prefs(ctx).exportMap()["hours12"]); assertTrue("hours12" in Backup.DEVICE_PREFS)
    }

    @Test fun oneOrTwoSongsUseTheSimpleEditor() {
        assertTrue(null.isExtraSong())
        assertTrue(Ext(Ext.ONE, listOf(Part(listOf(listOf(1L)), timing = Part.END))).isExtraSong())
        assertTrue(Ext(Ext.ROTATE, listOf(Part(listOf(listOf(1L), listOf(2L)), rotate = true))).isExtraSong())
        assertFalse(Ext(Ext.ONE, listOf(Part(listOf(listOf(1L, 2L))))).isExtraSong())
        val p = Part(listOf(listOf(1L)))
        assertFalse(Ext(Ext.COMBO, listOf(p, p, p)).isExtraSong())
    }

    @Test fun openingSongIsDecryptedInMemory() = runBlocking {
        val key = ByteArray(32) { it.toByte() }
        val plain = ByteArray(5000) { (it * 7).toByte() }
        val iv = ByteArray(12) { 9 }
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv)) }
        val file = iv + c.doFinal(plain)
        assertArrayEquals(plain, OpenGs.open(file, key))
        assertTrue("hỏng một byte là không phát", runCatching { OpenGs.open(file.clone().also { it[40] = (it[40] + 1).toByte() }, key) }.isFailure)
        Library.file(ctx, OpenGs.KEY).writeBytes(file)
        OpenGs.key = key
        val before = Library.file(ctx, OpenGs.KEY).parentFile!!.list()!!.toSet()
        val s = OpenGs.source(ctx)
        val buf = ByteArray(100)
        assertEquals(5000L, s.size); assertEquals(100, s.readAt(4900, buf, 0, 100)); assertEquals(-1, s.readAt(5000, buf, 0, 1))
        assertArrayEquals(plain.copyOfRange(4900, 5000), buf)
        assertEquals("không ghi thêm file nào", before, Library.file(ctx, OpenGs.KEY).parentFile!!.list()!!.toSet())
        assertEquals(OpenGs.MS, vn.chuongthien.app.alarm.Maint.durationOf(ctx, OpenGs.URI))
        Library.file(ctx, OpenGs.KEY).delete()
        assertTrue(runCatching { OpenGs.source(ctx) }.isFailure)
    }

    @Test fun groupSittingTemplateWithAndWithoutKey() = runBlocking {
        val g = listOf(Library.Group("group-sittings", "Group Sittings", listOf(Library.Item("group-sittings", 1, "A", "audio/group-sittings/a.mp3", 1, 1))))
        val (a, _) = Presets.install(ctx, Presets.ID_GROUP_SITTING)
        assertNotNull(bell(a, 0, 6, 35)); assertEquals(1, OpenGs.into(g)[0].items.size)
        OpenGs.key = ByteArray(32)
        val (b, _) = Presets.install(ctx, Presets.ID_GROUP_SITTING)
        val x = bell(b, 0, 5, 30)!!
        val dur = vn.chuongthien.app.alarm.Scheduler.durations(ctx)
        val tl = Timeline.of(x, Ext.parse(x.parts), dur, today.toEpochDay())
        assertEquals(330 * 60_000L, tl.startMs); assertEquals(OpenGs.MS, tl.segs[0].durMs)
        assertEquals("tụng vẫn hết đúng 6:35", 395 * 60_000L, tl.endMs)
        assertEquals(OpenGs.KEY, OpenGs.into(g)[0].items[0].key)
    }
}
