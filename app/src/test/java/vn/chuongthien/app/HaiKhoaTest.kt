package vn.chuongthien.app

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
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.ui.ProgramOps
import vn.chuongthien.app.ui.hhmm
import java.time.LocalDate

/**
 * Bản 1.3.1, Bước 8, mục 6: hai khóa chỉ được chung một ngày ở chỗ nối (ngày cuối khóa trước là ngày đầu khóa sau), khi mọi
 * chuông của khóa trước (tính cả độ dài bài) xong trước chuông đầu của khóa sau. Ngày đó chia hai phần.
 * Khóa A: 2 ngày, ngày cuối có chuông 04:00 và 11:00. Khóa B: 2 ngày, ngày đầu có chuông 14:00 và 20:00. Bài dài 10 phút.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class HaiKhoaTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val today get() = Courses.today()
    private var tone = 0L
    private lateinit var a: Program
    private lateinit var b: Program

    private suspend fun course(name: String, bells: Map<Int, List<Pair<Int, Int>>>): Program {
        val id = db.programs().insert(Program(name = name, isCourse = true, dayCount = 2, startIndex = 0, startPinned = true))
        bells.forEach { (day, l) -> l.forEach { (h, m) -> db.bells().insert(Bell(hour = h, minute = m, name = "%s %02d:%02d".format(name, h, m), ringtoneId = tone, programId = id, day = day)) } }
        return db.programs().get(id)!!
    }

    @Before fun setUp() = runBlocking {
        Lang.set(ctx, Lang.VI)
        tone = db.ringtones().insert(Ringtone(name = "Bài 10 phút hai khóa", uri = "raw:bell_1", durationMs = 10 * 60_000))
        a = course("Khóa A", mapOf(0 to listOf(5 to 0), 1 to listOf(4 to 0, 11 to 0)))
        b = course("Khóa B", mapOf(0 to listOf(14 to 0, 20 to 0), 1 to listOf(5 to 0)))
        ProgramOps.clashMsg.value = null
        Snapshot.sendApplyNotifications()
    }

    @After fun clean() = runBlocking {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        db.programs().all().filter { it.runOf == a.id || it.runOf == b.id }.forEach { Courses.dropProgram(db, it.id) }
        Courses.dropProgram(db, a.id)
        Courses.dropProgram(db, b.id)
        db.ringtones().all().filter { it.id == tone }.forEach { db.ringtones().delete(it) }
        ProgramOps.clashMsg.value = null
        // Lần 8b: [ProgramOps.clashMsg] là trạng thái Compose; ghi ngoài màn hình mà không gửi thông báo thì các test giao
        // diện chạy sau trong cùng JVM chờ Compose rảnh mãi (Kiểm thử Lần 8 treo từ HelpTest).
        Snapshot.sendApplyNotifications()
    }

    private fun day(d: Long) = LocalDate.ofEpochDay(d)

    /** Ngày chung chia hai phần: khóa trước đến hết chuông cuối, khóa sau từ chuông đầu; hôm trước, hôm sau như cũ. */
    @Test fun sharedDayHasTwoParts() = runBlocking<Unit> {
        val c = Courses.clash(ctx, b, today, today + 1)
        assertNull(c)
        val ra = Courses.add(ctx, a.id, today - 1, remind = false)
        val share = Courses.clash(ctx, b, today, today + 1)!!
        assertEquals(Courses.SHARE, share.kind)
        assertTrue(share.otherEarlier)
        assertEquals(today, share.day)
        assertEquals(11 * 60 + 10, share.until)
        assertEquals(14 * 60, share.from)
        val rb = Courses.add(ctx, b.id, today, remind = false)
        val plan = Plan.of(ctx, day(today))
        assertTrue(plan.shared)
        assertNull(plan.rest)
        assertEquals(ra, plan.slots[0].day.run?.id)
        assertEquals(rb, plan.slots[1].day.run?.id)
        assertEquals(14 * 60, plan.slots[0].toMin)
        assertEquals(rb, plan.main.run?.id)
        val bells = Plan.allBellsOn(ctx, day(today)).map { it.first.hhmm() to it.second.run?.id }
        assertEquals(listOf("04:00" to ra, "11:00" to ra, "14:00" to rb, "20:00" to rb), bells)
        assertEquals(ra, Plan.of(ctx, day(today - 1)).main.run?.id)
        assertFalse(Plan.of(ctx, day(today - 1)).shared)
        assertEquals(rb, Plan.of(ctx, day(today + 1)).main.run?.id)
        assertEquals(2, Courses.runningAll(ctx).size)
        assertTrue(Courses.clashes(ctx).isEmpty())
    }

    /** Chuông khóa trước chưa xong (tính cả độ dài bài) khi chuông đầu khóa sau kêu: không cho xếp. */
    @Test fun overlappingBellsCannotShareTheDay() = runBlocking<Unit> {
        // Chuông 13:55 của khóa A dài 10 phút, còn kêu lúc 14:00.
        db.bells().insert(Bell(hour = 13, minute = 55, name = "Khóa A 13:55", ringtoneId = tone, programId = a.id, day = 1))
        Courses.add(ctx, a.id, today + 5, remind = false)
        val c = Courses.clash(ctx, b, today + 6, today + 7)!!
        assertEquals(Courses.BELLS, c.kind)
        assertEquals("13:55", c.earlierBell!!.hhmm())
        assertEquals("14:00", c.laterBell!!.hhmm())
    }

    /** Chung từ 2 ngày, hoặc khóa nằm giữa khóa khác: không cho. */
    @Test fun twoSharedDaysOrInsideAreRejected() = runBlocking<Unit> {
        Courses.add(ctx, a.id, today + 5, remind = false)
        assertEquals(Courses.DAYS, Courses.clash(ctx, b, today + 5, today + 6)!!.kind)
        // Khóa một ngày đặt vào ngày đầu của khóa A (khóa A không phải khóa trước): không phải chỗ nối.
        val one = db.programs().get(b.id)!!.copy(dayCount = 1)
        assertEquals(Courses.DAYS, Courses.clash(ctx, one, today + 5, today + 5)!!.kind)
        assertEquals(Courses.SHARE, Courses.clash(ctx, b, today + 6, today + 7)!!.kind)
    }

    /** Thêm ngày vào khóa đã xếp làm hai khóa chung 2 ngày: không lưu, báo trùng với khóa nào. */
    @Test fun addingADayThatMakesCoursesOverlapIsRejected() = runBlocking<Unit> {
        Courses.add(ctx, a.id, today + 5, remind = false)
        Courses.add(ctx, b.id, today + 6, remind = false)
        assertTrue(Courses.clashes(ctx).isEmpty())
        // Thêm ngày cuối: khóa A thành 3 ngày, chung 2 ngày với khóa B.
        ProgramOps.insertDay(ctx, a, 2)
        assertEquals(2, db.programs().get(a.id)!!.dayCount)
        assertEquals(1, db.bells().day(a.id, 0).size)
        val m = ProgramOps.clashMsg.value
        assertNotNull(m)
        assertTrue(m!!, m.startsWith("Không đổi được: khóa Khóa A"))
        assertTrue(m, m.contains("Khóa B"))
    }

    /** Dời giờ chuông ở ngày chung làm trùng: không lưu, báo chuông của khóa kia. */
    @Test fun movingABellOnTheSharedDayIntoTheOtherCourseIsRejected() = runBlocking<Unit> {
        Courses.add(ctx, a.id, today + 5, remind = false)
        Courses.add(ctx, b.id, today + 6, remind = false)
        val old = db.bells().day(a.id, 1).first { it.hour == 11 }
        try {
            Courses.checked(ctx) { BellOps.direct(ctx, old, old.copy(hour = 15)) }
            fail("phải báo trùng")
        } catch (e: Courses.ClashException) {
            val m = Courses.bellMessage(e.clash, a.id)
            assertTrue(m, m.startsWith("Giờ này trùng chuông 14:00 Khóa B 14:00 của khóa Khóa B ở ngày chung"))
        }
        assertEquals(11, db.bells().get(old.id)!!.hour)
        // Dời sang giờ không trùng thì lưu được.
        Courses.checked(ctx) { BellOps.direct(ctx, old, old.copy(hour = 12)) }
        assertEquals(12, db.bells().get(old.id)!!.hour)
    }

    /** Dừng khóa trước ở ngày chung: cả ngày theo khóa sau. Hết khóa sau thì về Chế độ mặc định như cũ. */
    @Test fun stoppingTheEarlierCourseAndAfterTheLaterCourse() = runBlocking<Unit> {
        val ra = Courses.add(ctx, a.id, today - 1, remind = false)
        val rb = Courses.add(ctx, b.id, today, remind = false)
        Courses.stop(ctx, db.runs().get(ra)!!)
        val plan = Plan.of(ctx, day(today))
        assertFalse(plan.shared)
        assertEquals(rb, plan.main.run?.id)
        assertEquals(1, plan.slots.size)
        assertNull(Plan.of(ctx, day(today + 2)).main.run)
    }
}
