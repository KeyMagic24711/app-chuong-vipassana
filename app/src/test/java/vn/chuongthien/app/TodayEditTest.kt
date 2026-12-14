package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.data.TodayEdit
import java.time.LocalDate

/** Sửa chuông ở Hôm nay chỉ đổi hôm nay; Cập nhật vào lịch gốc chép cả ngày; Khôi phục bỏ thay đổi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TodayEditTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val today get() = LocalDate.now()
    private val d get() = today.toEpochDay()

    @After fun clean() = runBlocking {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        Prefs(ctx).locked = Act.DEFAULTS
    }

    private fun key(b: Bell) = Triple(b.hour * 60 + b.minute, b.name, b.enabled)
    private suspend fun dayBells(pid: Long, day: Int) = db.bells().day(pid, day).map(::key).sortedBy { it.toString() }

    /** Sửa một chuông hôm nay của Chế độ mặc định như màn Hôm nay làm. */
    private suspend fun editDefaultToday(): Pair<Bell, Bell> {
        val main = Plan.of(ctx, today).main
        val b = db.bells().day(main.program.id, main.day).first()
        val changed = b.copy(name = b.name + " (hôm nay)")
        val (o, n) = TodayEdit.toToday(ctx, main.program, d, b, changed)
        BellOps.direct(ctx, o, n)
        return b to changed
    }

    @Test fun defaultModeEditChangesTodayOnly() = runBlocking {
        val main = Plan.of(ctx, today).main
        val before = dayBells(Seed.DEFAULT_ID, main.day)
        assertNull(TodayEdit.state(ctx, main))
        editDefaultToday()
        val now = Plan.of(ctx, today).main
        assertEquals(d, now.program.forDay)
        assertEquals(Seed.DEFAULT_ID, now.program.runOf)
        assertEquals(before, dayBells(Seed.DEFAULT_ID, main.day))
        assertTrue(Plan.allBellsOn(ctx, today).any { it.first.name.endsWith("(hôm nay)") })
        val st = TodayEdit.state(ctx, now)!!
        assertTrue(st.differs && st.canSync)
        // Ngày mai chạy lại theo lịch gốc.
        assertNull(Plan.of(ctx, today.plusDays(1)).main.program.forDay)
    }

    @Test fun saveToSourceCopiesTheWholeDay() = runBlocking {
        editDefaultToday()
        val main = Plan.of(ctx, today).main
        // thêm một chuông nữa và tắt một chuông khác, rồi đưa cả ngày vào lịch gốc
        BellOps.direct(ctx, null, Bell(hour = 23, minute = 11, name = "Chuông thêm", ringtoneId = 1, programId = main.program.id, day = main.day))
        val mine = dayBells(main.program.id, main.day)
        assertTrue(TodayEdit.saveToSource(ctx, main))
        assertEquals(mine, dayBells(Seed.DEFAULT_ID, main.day))
        val after = Plan.of(ctx, today).main
        assertEquals(Seed.DEFAULT_ID, after.program.id)
        assertNull(TodayEdit.state(ctx, after))
        val log = db.history().observeRecent().first().maxBy { it.id }
        assertEquals("program", log.status)
        // dọn: trả lại lịch gốc như cũ
        db.bells().day(Seed.DEFAULT_ID, main.day).filter { it.name == "Chuông thêm" || it.name.endsWith("(hôm nay)") }.forEach {
            if (it.name == "Chuông thêm") db.bells().delete(it) else db.bells().update(it.copy(name = it.name.removeSuffix(" (hôm nay)")))
        }
    }

    @Test fun restoreDiscardsTodaysChanges() = runBlocking {
        val before = dayBells(Seed.DEFAULT_ID, Plan.of(ctx, today).main.day)
        editDefaultToday()
        val main = Plan.of(ctx, today).main
        assertTrue(TodayEdit.restore(ctx, main))
        val after = Plan.of(ctx, today).main
        assertEquals(Seed.DEFAULT_ID, after.program.id)
        assertEquals(before, dayBells(after.program.id, after.day))
    }

    @Test fun courseEditStaysInRunCopyUntilSaved() = runBlocking {
        Courses.startNow(ctx, 2, 3)
        val main = Plan.of(ctx, today).main
        assertEquals(2L, main.program.runOf)
        assertFalse(TodayEdit.state(ctx, main)!!.differs)
        val source = dayBells(2, main.day)
        val b = db.bells().day(main.program.id, main.day).first()
        BellOps.direct(ctx, b, b.copy(enabled = !b.enabled))
        assertEquals(source, dayBells(2, main.day))
        assertTrue(TodayEdit.state(ctx, main)!!.canSync)
        // Khôi phục: bản chạy giống lịch gốc lại
        TodayEdit.restore(ctx, main)
        assertFalse(TodayEdit.state(ctx, main)!!.differs)
        // Sửa lại rồi cập nhật vào lịch gốc: lịch gốc giống hôm nay
        val b2 = db.bells().day(main.program.id, main.day).first()
        BellOps.direct(ctx, b2, b2.copy(minute = (b2.minute + 1) % 60))
        val mine = dayBells(main.program.id, main.day)
        assertTrue(TodayEdit.saveToSource(ctx, main))
        assertEquals(mine, dayBells(2, main.day))
        assertFalse(TodayEdit.state(ctx, main)!!.differs)
        // dọn lịch gốc
        val o = db.bells().day(2, main.day).first { it.hour == b2.hour && it.name == b2.name && it.minute == (b2.minute + 1) % 60 }
        db.bells().update(o.copy(minute = b2.minute))
    }

    @Test fun dayOutsideOrDeletedSourceCannotSync() = runBlocking {
        Courses.startNow(ctx, 2, 3)
        val main = Plan.of(ctx, today).main
        val src = db.programs().get(2)!!
        db.programs().update(src.copy(dayCount = main.day))
        try {
            val st = TodayEdit.state(ctx, main)!!
            assertTrue(st.outside)
            assertFalse(st.canSync)
            assertFalse(TodayEdit.saveToSource(ctx, main))
        } finally {
            db.programs().update(src)
        }
    }

    @Test fun yesterdaysChangesAreIgnoredAndCleaned() = runBlocking {
        val y = today.minusDays(1)
        val main = Plan.of(ctx, y).main
        val b = db.bells().day(main.program.id, main.day).first()
        val (o, n) = TodayEdit.toToday(ctx, main.program, y.toEpochDay(), b, b.copy(name = "hôm qua"))
        BellOps.direct(ctx, o, n)
        assertNull(Plan.of(ctx, today).main.program.forDay)
        Courses.housekeeping(ctx)
        assertTrue(db.programs().overrides().isEmpty())
    }
}
