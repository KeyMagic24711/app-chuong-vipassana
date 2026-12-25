package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.CourseRun
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Seed
import java.time.LocalDate

/** Bản 1.1a: các lỗi tìm được khi rà luồng khóa thiền, mỗi lỗi một test. Chương trình 2 là "Khoá 10 ngày" có sẵn. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CourseStartTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val today get() = LocalDate.now()

    @After fun clean() = runBlocking {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
    }

    /** Hôm nay và chuông kế tiếp chạy theo khóa [runId], không còn Chế độ mặc định. */
    private suspend fun assertCourseNow(runId: Long) {
        val plan = Plan.of(ctx, today)
        assertEquals(runId, plan.main.run?.id)
        assertEquals(2L, plan.main.program.let { it.runOf ?: it.id })
        assertEquals(runId, Courses.running(ctx)?.run?.id)
        assertEquals(runId, Scheduler.computeNext(ctx)!!.runId)
    }

    /** Lỗi 1: đã Dừng một khóa trong ngày thì bấm Bắt đầu khóa thiền, app vẫn ở Chế độ mặc định. */
    @Test fun startNowAfterStoppingTodaySwitchesToNewCourse() = runBlocking {
        Courses.startNow(ctx, 2, 3)
        Courses.stop(ctx, Courses.running(ctx)!!.run)
        assertNull(Plan.of(ctx, today).main.run)
        val id = Courses.startNow(ctx, 2, 0)
        assertCourseNow(id)
    }

    /** Lỗi 1 (đường xếp lịch): đã Dừng một khóa trong ngày thì xếp lịch khai giảng hôm nay cũng không chuyển sang khóa. */
    @Test fun scheduleTodayAfterStoppingTodaySwitchesToNewCourse() = runBlocking {
        Courses.startNow(ctx, 2, 5)
        Courses.stop(ctx, Courses.running(ctx)!!.run)
        assertNull(Courses.overlap(ctx, Courses.today(), Courses.today() + 11))
        val id = Courses.add(ctx, 2, Courses.today(), remind = false)
        assertCourseNow(id)
    }

    /** Lỗi 2: Đổi ngày đang ở làm khóa dài ra, đè lên khóa đã xếp sau nó; khóa sau mất ngày mà không ai biết. */
    @Test fun changeDayCannotOverlapNextCourse() = runBlocking {
        Courses.startNow(ctx, 2, 3)
        val run = Courses.running(ctx)!!
        // Bản 1.6b: Khóa 10 ngày có Ngày -1 (pre = 1), cộng thêm pre để chừa đúng 1 ngày trống giữa hai khóa.
        Courses.add(ctx, 2, run.last + 2 + Courses.pre(run.program), remind = false)
        val i = Courses.running(ctx)!!
        assertNull(Courses.changeDayConflict(ctx, i, 2))
        assertNotNull(Courses.changeDayConflict(ctx, i, 0))
    }

    /** Lỗi 3: khóa đến ngày khi app vẫn chạy (qua nửa đêm, chưa tới việc nền 0 giờ) chưa có bản chạy riêng, hẹn chuông theo chương trình gốc. */
    @Test fun rescheduleCreatesCopyForCourseThatStartedToday() = runBlocking {
        val p = db.programs().get(2)!!
        val id = db.runs().insert(CourseRun(programId = 2, name = p.name, startDay = Courses.today(), remind = false))
        assertEquals(0L, db.runs().get(id)!!.copyId)
        Scheduler.reschedule(ctx, Scheduler.Mode.PLAIN)
        val copyId = db.runs().get(id)!!.copyId
        assertTrue(copyId > 0)
        assertEquals(copyId, Plan.of(ctx, today).main.program.id)
    }
}
