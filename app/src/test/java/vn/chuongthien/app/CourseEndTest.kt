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
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Seed
import java.time.LocalDate

/** Khóa đang chạy kết thúc giữa chừng (Dừng khóa, xóa, đổi ngày) thì hôm nay về ngay Chế độ mặc định, hoặc không còn chuông nếu chưa đặt. */
@RunWith(RobolectricTestRunner::class)
// Application trơn: không chạy việc nền của App.onCreate, để test nhanh không làm rò lỗi sang test sau.
@Config(sdk = [34], application = android.app.Application::class)
class CourseEndTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val today get() = LocalDate.now()

    /** Lớp test khác chạy trước trong cùng JVM có thể để lại bản sửa riêng của hôm nay. */
    @org.junit.Before fun start0() = runBlocking { db.programs().overrides().forEach { Courses.dropProgram(db, it.id) } }

    @After fun clean() = runBlocking {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
    }

    private suspend fun start(todayNum: Int = 3): Courses.Info {
        Courses.startNow(ctx, 2, todayNum)
        return Courses.running(ctx)!!
    }

    private suspend fun lastNum(): Int {
        val p = db.programs().get(2)!!
        return p.dayCount - 1 - Courses.pre(p)
    }

    private suspend fun assertDefaultNow() {
        val plan = Plan.of(ctx, today)
        assertNull(Courses.running(ctx))
        assertNull(plan.main.run)
        assertEquals(Seed.DEFAULT_ID, plan.main.program.id)
        val next = Scheduler.computeNext(ctx)!!
        assertEquals(Seed.DEFAULT_ID, next.bell!!.programId)
    }

    private suspend fun assertNothingNow() {
        val plan = Plan.of(ctx, today)
        assertNull(Courses.running(ctx))
        assertTrue(plan.main.none)
        assertNull(Scheduler.computeNext(ctx))
    }

    private suspend fun lastLog() = db.history().observeRecent().first().maxBy { it.id }

    @Test fun stopGoesToDefaultAtOnce() = runBlocking {
        val run = start()
        assertEquals(2L, Plan.of(ctx, today).main.program.let { it.runOf ?: it.id })
        Courses.stop(ctx, run.run)
        assertDefaultNow()
        val log = lastLog()
        assertEquals("course", log.status)
        assertTrue(log.detail.contains("Chế độ mặc định"))
    }

    /** Lịch sử chuông lưu cả hai thứ tiếng (lỗi anh báo 16/12): đổi ngôn ngữ app thì dòng cũ đổi theo. */
    @Test fun stopLogReadsInBothLanguages() = runBlocking {
        Courses.stop(ctx, start().run)
        val log = lastLog()
        assertTrue(vn.chuongthien.app.shown(log.detail, en = false).startsWith("Đã dừng khóa · về Chế độ mặc định"))
        assertTrue(vn.chuongthien.app.shown(log.detail, en = true).startsWith("Course stopped · back to default mode"))
    }

    @Test fun stopWithoutDefaultLeavesNoBells() = runBlocking {
        Plan.setDefault(ctx, 0)
        val run = start()
        Courses.stop(ctx, run.run)
        assertNothingNow()
        assertTrue(lastLog().detail.contains("chưa đặt Chế độ mặc định"))
    }

    @Test fun stopOnLastDayAlsoSwitches() = runBlocking {
        val run = start(lastNum())
        Courses.stop(ctx, run.run)
        assertDefaultNow()
    }

    @Test fun deletingRunningCourseSwitches() = runBlocking {
        val run = start()
        Courses.delete(ctx, run.run)
        assertDefaultNow()
        assertEquals("course", lastLog().status)
    }

    @Test fun deletingRunningCourseWithoutDefault() = runBlocking {
        Plan.setDefault(ctx, 0)
        Courses.delete(ctx, start().run)
        assertNothingNow()
    }

    @Test fun movingDatesAwayFromTodaySwitchesAndDropsCopy() = runBlocking {
        val run = start()
        val r = db.runs().all().first { it.id == run.run.id }
        assertTrue(r.copyId > 0)
        Courses.update(ctx, r.copy(startDay = Courses.today() + 30))
        assertDefaultNow()
        val after = db.runs().all().first { it.id == run.run.id }
        assertEquals(0L, after.copyId)
        assertNull(db.programs().get(r.copyId))
        assertEquals("course", lastLog().status)
    }

    @Test fun naturalEndRunsWholeLastDayThenDefault() = runBlocking {
        start(lastNum())
        assertNotNull(Plan.of(ctx, today).main.run)
        val tomorrow = Plan.of(ctx, today.plusDays(1))
        assertNull(tomorrow.main.run)
        assertEquals(Seed.DEFAULT_ID, tomorrow.main.program.id)
    }
}
