package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.CourseRun
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.ui.ProgramOps
import vn.chuongthien.app.ui.isConfirmWord
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LogicTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun cycleIndexWrapsAroundBothWays() {
        assertEquals(0, Plan.cycleIndex(100, 3, 100))
        assertEquals(2, Plan.cycleIndex(100, 3, 102))
        assertEquals(0, Plan.cycleIndex(100, 3, 103))
        assertEquals(2, Plan.cycleIndex(100, 3, 99))
        assertEquals(0, Plan.cycleIndex(100, 1, 555))
    }

    @Test fun anchorRestartsAfterLatestFinishedCourse() {
        assertEquals(100L, Plan.anchor(100, listOf(90, 130), 120))
        assertEquals(130L, Plan.anchor(100, listOf(90, 130), 140))
        assertEquals(100L, Plan.anchor(100, emptyList(), 140))
    }

    @Test fun courseRangeIncludesDaysBeforeOpening() {
        val p = Program(name = "K", isCourse = true, dayCount = 12, startIndex = 1)
        assertEquals(99L..110L, Courses.range(p, 100))
        assertEquals(-1, p.num(0))
        assertEquals(0, p.num(1))
        val q = Program(name = "N", isCourse = false, dayCount = 3)
        assertEquals(1, q.num(0))
        assertEquals(2, q.indexOf(3))
    }

    @Test fun courseInfoStates() {
        val p = Program(name = "K", isCourse = true, dayCount = 3)
        val r = CourseRun(programId = 1, name = "K", startDay = 100, remind = false)
        assertEquals(Courses.UPCOMING, Courses.info(r, p, 99).state)
        assertEquals(Courses.RUNNING, Courses.info(r, p, 101).state)
        assertEquals(Courses.DONE, Courses.info(r, p, 103).state)
    }

    @Test fun confirmWordIgnoresAccentsAndCase() {
        assertTrue(isConfirmWord("xác nhận"))
        assertTrue(isConfirmWord("  XAC NHAN "))
        assertFalse(isConfirmWord("xac"))
    }

    @Test fun backupFingerprintChangesOnlyWithData() = runBlocking {
        AppDb.get(ctx).programs().all()
        val a = Backup.fingerprint(ctx)
        assertEquals(a, Backup.fingerprint(ctx))
        val id = ProgramOps.create(ctx, "Thử", isCourse = false, groupSit = false)
        assertNotEquals(a, Backup.fingerprint(ctx))
        assertTrue(id > 0)
    }

    @Test fun defaultProgramCyclesAndKeepsTodayWhenDayInserted() = runBlocking {
        val id = ProgramOps.create(ctx, "Vòng", isCourse = false, groupSit = false)
        var p = AppDb.get(ctx).programs().get(id)!!
        ProgramOps.insertDay(ctx, p, 1)
        p = AppDb.get(ctx).programs().get(id)!!
        ProgramOps.insertDay(ctx, p, 2)
        Plan.setDefault(ctx, id)
        val today = LocalDate.now()
        assertEquals(0, Plan.defaultDay(ctx, today).day)
        assertEquals(1, Plan.defaultDay(ctx, today.plusDays(1)).day)
        assertEquals(0, Plan.defaultDay(ctx, today.plusDays(3)).day)
        Plan.changeDefaultDay(ctx, 3, 2)
        assertEquals(2, Plan.defaultDay(ctx, today).day)
        p = AppDb.get(ctx).programs().get(id)!!
        ProgramOps.insertDay(ctx, p, 0)
        assertEquals(3, Plan.defaultDay(ctx, today).day)
        assertEquals(4, AppDb.get(ctx).programs().get(id)!!.dayCount)
        Plan.setDefault(ctx, 0)
        assertNull(Plan.defaultProgram(ctx))
        assertEquals(0L, Prefs(ctx).defaultProgramId)
    }
}
