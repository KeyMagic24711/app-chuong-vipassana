package vn.chuongthien.app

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
import vn.chuongthien.app.ui.DateInput
import vn.chuongthien.app.ui.ProgramOps
import vn.chuongthien.app.ui.hhmm
import java.time.LocalDate

/** Bản 1.6b, Bước 2: ngày cuối (G), chọn ngày (Q), ngày chuẩn bị (T), khung áp dụng (U), nối vào ngày cuối (AK). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Ban16bBuoc2Test {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val today get() = Courses.today()
    private val k10 = 2L
    private var savedDefault = 0L
    private val keep = mutableSetOf<Long>()

    @Before fun setUp() = runBlocking<Unit> {
        Lang.set(ctx, Lang.VI)
        savedDefault = Prefs(ctx).defaultProgramId
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        keep += db.programs().all().map { it.id }
        ProgramOps.clashMsg.value = null
    }

    @After fun clean() = runBlocking<Unit> {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        db.programs().all().filter { it.id !in keep }.forEach { Courses.dropProgram(db, it.id) }
        Prefs(ctx).defaultProgramId = savedDefault
        ProgramOps.clashMsg.value = null
    }

    private fun d(e: Long) = LocalDate.ofEpochDay(e)
    private suspend fun ring(e: Long) = Plan.bellsOn(ctx, d(e)).map { it.first.hhmm() }
    private suspend fun p(id: Long) = db.programs().get(id)!!

    /** Chương trình tự tạo; [bells]: ngày → các giờ. */
    private suspend fun course(name: String, days: Int, start: Int, bells: Map<Int, List<Pair<Int, Int>>>): Program {
        val tone = db.ringtones().all().first { it.uri == "raw:bell_3" }.id
        val id = db.programs().insert(Program(name = name, isCourse = true, dayCount = days, startIndex = start, startPinned = true))
        bells.forEach { (day, l) -> l.forEach { (h, m) -> db.bells().insert(Bell(hour = h, minute = m, name = "Chuông", ringtoneId = tone, programId = id, day = day)) } }
        return p(id)
    }

    // ───────── G ─────────

    @Test fun lastDayGoesBackToEverydayBells() = runBlocking<Unit> {
        assertEquals(480, Presets.lastDayCut(p(k10)))
        Courses.add(ctx, k10, today + 5, remind = false)
        val last = today + 16
        val plan = Plan.of(ctx, d(last))
        assertNotNull(plan.main.run)
        assertEquals(480, plan.backFrom)
        assertFalse(plan.shared)
        val every = db.bells().day(Seed.DEFAULT_ID, 0).filter { it.enabled && it.hour >= 8 }.map { it.hhmm() }.sorted()
        assertEquals(listOf("04:00", "04:20", "06:30") + every, ring(last))
        // Các ngày khác và ngày hôm sau không đổi.
        assertNull(Plan.of(ctx, d(last - 1)).backFrom)
        assertNull(Plan.of(ctx, d(last + 1)).main.run)
    }

    @Test fun blankLastDayKeepsTheOldWay() = runBlocking<Unit> {
        val c = course("Khóa cũ", 2, 0, mapOf(0 to listOf(5 to 0), 1 to listOf(5 to 0, 11 to 0)))
        Courses.add(ctx, c.id, today + 5, remind = false)
        assertNull(Plan.of(ctx, d(today + 6)).backFrom)
        assertEquals(listOf("05:00", "11:00"), ring(today + 6))
        ProgramOps.setLastDayCut(ctx, c.id, 8 * 60)
        assertEquals("05:00", ring(today + 6).first())
        assertFalse("11:00" in ring(today + 6))
        ProgramOps.setLastDayCut(ctx, c.id, null)
        assertEquals(listOf("05:00", "11:00"), ring(today + 6))
        assertEquals("", p(c.id).meta)
    }

    // ───────── Q ─────────

    @Test fun typedDateNeedsTheYear() {
        val ok = DateInput.Ok(LocalDate.of(2027, 1, 6))
        listOf("06012027", "060127", "6/1/2027", "06/01/2027", "6-1-27").forEach { assertEquals(it, ok, DateInput.parse(it)) }
        assertEquals(DateInput.NoYear(6, 1), DateInput.parse("0601"))
        assertEquals(DateInput.NoYear(6, 1), DateInput.parse("06/01/20"))
        assertEquals(DateInput.NoYear(6, 1), DateInput.parse("06/01/202"))
        assertEquals(DateInput.Ok(LocalDate.of(2028, 2, 29)), DateInput.parse("290228"))
        listOf("29022027", "31/04/2027", "abc", "06/01/2027/1", "1/13/2027").forEach { assertEquals(it, DateInput.Bad, DateInput.parse(it)) }
        listOf("", "0", "06", "06/").forEach { assertEquals(it, DateInput.Partial, DateInput.parse(it)) }
        assertNull(DateInput.message(ok))
        assertTrue(DateInput.message(DateInput.parse("0601"))!!.startsWith("Gõ thêm năm"))
        // Ngày đã qua vẫn đọc được, màn hình tự hỏi lại.
        assertEquals(DateInput.Ok(LocalDate.of(2020, 1, 6)), DateInput.parse("06012020"))
    }

    @Test fun typingDigitsAddsSlashes() {
        fun type(s: String) = s.fold("") { a, c -> DateInput.format(a, a + c) }
        assertEquals("06/01/2027", type("06012027"))
        assertEquals("06/01/27", type("060127"))
        assertEquals("6/1/2027", type("6/1/2027"))
        assertEquals("06/01/2027", type("06/01/2027"))
        // Xóa bớt thì không tự thêm lại dấu gạch.
        assertEquals("06/", DateInput.format("06/0", "06/"))
    }

    @Test fun calendarStartsAtDayZeroButDayMinusOneStillCounts() = runBlocking<Unit> {
        Courses.add(ctx, k10, today + 20, remind = false)
        val i = Courses.list(ctx).single()
        assertEquals(today + 19, i.first)
        assertEquals(today + 20, i.shownFirst)
        // Khóa khác phủ lên Ngày -1 và Ngày 0 vẫn báo trùng.
        val c = course("Khóa trước", 3, 0, mapOf(0 to listOf(5 to 0), 1 to listOf(5 to 0), 2 to listOf(5 to 0)))
        assertEquals(Courses.DAYS, Courses.clash(ctx, c, today + 18, today + 20)!!.kind)
        // Khóa không có Ngày -1 thì như cũ.
        Courses.add(ctx, c.id, today + 5, remind = false)
        assertEquals(today + 5, Courses.list(ctx).first { it.run.programId == c.id }.shownFirst)
    }

    // ───────── T ─────────

    @Test fun preparationDayWithBellsRingsButIsNotRunning() = runBlocking<Unit> {
        Courses.add(ctx, k10, today + 1, remind = false)
        val i = Courses.list(ctx).single()
        assertTrue(i.prep)
        assertFalse(i.live)
        assertNull(Courses.running(ctx))
        assertEquals(-1, Plan.of(ctx, d(today)).main.num)
        // Có bản riêng để sửa ở Hôm nay không đụng mẫu.
        assertTrue(db.runs().all().single().copyId > 0)
    }

    @Test fun emptyPreparationDayKeepsEverydayBells() = runBlocking<Unit> {
        val c = course("Khóa trống ngày chuẩn bị", 3, 1, mapOf(1 to listOf(17 to 0), 2 to listOf(4 to 0)))
        Courses.add(ctx, c.id, today + 1, remind = false)
        val plan = Plan.of(ctx, d(today))
        assertNull(plan.main.run)
        assertEquals(Seed.DEFAULT_ID, plan.main.origin.id)
        assertEquals(0L, db.runs().all().single().copyId)
        assertEquals(listOf("17:00"), ring(today + 1))
    }

    @Test fun startNowIsDayZero() = runBlocking<Unit> {
        Courses.startNow(ctx, k10, 0)
        assertEquals(0, Courses.running(ctx)!!.dayNow)
        db.runs().all().forEach { Courses.delete(ctx, it) }
        val c = course("Khóa không có Ngày -1", 2, 0, mapOf(0 to listOf(17 to 0)))
        Courses.startNow(ctx, c.id, 0)
        assertEquals(0, Courses.running(ctx)!!.dayNow)
    }

    // ───────── U ─────────

    @Test fun applyCardOnlyAfterTheTemplateChanged() = runBlocking<Unit> {
        Courses.startNow(ctx, k10, 3)
        suspend fun pending(): String? = Courses.runningOf(ctx, k10)!!.let { Courses.pendingEdit(ctx, it, p(k10), p(it.run.copyId)) }
        assertNull(pending())
        // Sửa riêng của khóa (Hôm nay) không làm khung hiện.
        val i = Courses.runningOf(ctx, k10)!!
        db.bells().day(i.run.copyId, 5).first().let { db.bells().update(it.copy(name = "Sửa ở Hôm nay")) }
        assertNull(pending())
        // Sửa ngày đã qua của mẫu: không áp dụng được nữa nên không hiện.
        val past = db.bells().day(k10, 1).first()
        db.bells().update(past.copy(minute = past.minute + 1))
        assertNull(pending())
        // Sửa ngày còn lại: hiện; bỏ qua thì ẩn; sửa tiếp thì hiện lại; áp dụng xong thì hết.
        val b = db.bells().day(k10, 9).first()
        db.bells().update(b.copy(minute = b.minute + 1))
        val m = pending()!!
        Courses.skipEdit(ctx, i.run.id, m)
        assertNull(pending())
        db.bells().update(b.copy(minute = b.minute + 2))
        assertNotNull(pending())
        assertTrue(Courses.applyToRunning(ctx, k10) > 0)
        assertNull(pending())
        db.bells().update(b)
        db.bells().update(past)
    }

    @Test fun courseRunningAtUpgradeTakesTheTemplateAsBaseline() = runBlocking<Unit> {
        val id = Courses.startNow(ctx, k10, 3)
        Prefs(ctx).setRunMark(id, null)
        Courses.ensureCopies(ctx)
        assertNotNull(Prefs(ctx).runMark(id))
        val i = Courses.runningOf(ctx, k10)!!
        assertNull(Courses.pendingEdit(ctx, i, p(k10), p(i.run.copyId)))
    }

    // ───────── AK ─────────

    private val morning = listOf("04:00", "04:20", "06:30")

    private suspend fun oneDayOnTheLastDay(preset: String, dropped: List<String>, from: String) {
        val (one, _) = Presets.install(ctx, preset)
        Courses.add(ctx, k10, today + 5, remind = false)
        val day = today + 16
        assertEquals(Courses.BELLS, Courses.clash(ctx, p(one), day, day)!!.kind)
        val cut = Courses.cuts(ctx, p(one), day, day)!!.single()
        assertEquals(dropped, cut.dropped.map { it.hhmm() })
        assertEquals(from, Courses.hhmm(cut.from))
        assertEquals(morning, cut.earlierBells.map { it.hhmm() })
        assertNull(cut.otherRun)
        // Chọn ngày khác: chưa lưu gì.
        assertEquals(1, db.runs().all().size)
        val run = Courses.withCut(CourseRun(programId = one, name = "", startDay = day), day, cut.from)
        val id = Courses.add(ctx, one, day, false, run.meta)
        val all = db.bells().day(one, 0).filter { it.enabled }.map { it.hhmm() }.sorted()
        assertEquals(morning + all.filter { it !in dropped }, ring(day))
        assertTrue(Plan.of(ctx, d(day)).shared)
        assertTrue(Courses.clashes(ctx).isEmpty())
        // Mẫu khóa giữ nguyên.
        assertTrue(all.containsAll(dropped))
        // Dời sang ngày khác: mốc hết hiệu lực, đủ chuông.
        Courses.update(ctx, db.runs().get(id)!!.copy(startDay = day + 3))
        assertEquals(all, ring(day + 3))
        // Trả về rồi xóa khóa trước: đủ chuông lại.
        Courses.update(ctx, db.runs().get(id)!!.copy(startDay = day))
        assertEquals(morning + all.filter { it !in dropped }, ring(day))
        db.runs().all().filter { it.id != id }.forEach { Courses.delete(ctx, it) }
        assertEquals(all, ring(day))
    }

    @Test fun oneDayCourseJoinsDayEleven() = runBlocking { oneDayOnTheLastDay("khoa-1-ngay", listOf("05:00", "05:20", "07:00"), "08:50") }

    @Test fun childrenCourseJoinsDayEleven() = runBlocking<Unit> {
        val (one, _) = Presets.install(ctx, "khoa-tre-em-1-ngay")
        val drop = db.bells().day(one, 0).filter { it.enabled && it.hour * 60 + it.minute < 565 }.map { it.hhmm() }.sorted()
        val from = db.bells().day(one, 0).map { it.hhmm() }.filter { it >= "09:25" }.min()
        Courses.dropProgram(db, one)
        if (drop.isEmpty()) return@runBlocking
        oneDayOnTheLastDay("khoa-tre-em-1-ngay", drop, from)
    }

    @Test fun ordinaryDayAsksNothing() = runBlocking<Unit> {
        val (one, _) = Presets.install(ctx, "khoa-1-ngay")
        Courses.add(ctx, k10, today + 5, remind = false)
        assertNull(Courses.clash(ctx, p(one), today + 20, today + 20))
        assertEquals(emptyList<Courses.Cut>(), Courses.cuts(ctx, p(one), today + 20, today + 20))
        // Nằm giữa khóa khác: vẫn báo trùng lịch, không gỡ được.
        assertNull(Courses.cuts(ctx, p(one), today + 10, today + 10))
    }

    @Test fun schedulingTheEarlierCourseSecondWritesTheCutOnTheLaterOne() = runBlocking<Unit> {
        val (one, _) = Presets.install(ctx, "khoa-1-ngay")
        val day = today + 16
        val id = Courses.add(ctx, one, day, false)
        val r = Courses.range(p(k10), today + 5)
        val cuts = Courses.cuts(ctx, p(k10), r.first, r.last)!!
        assertEquals(id, cuts.single().otherRun)
        Courses.applyCuts(ctx, cuts)
        Courses.add(ctx, k10, today + 5, false)
        assertEquals(morning + "08:50", ring(day).take(4))
        // Bản sao lưu chứa mốc này (cột tùy chọn của lịch khóa).
        assertEquals(530, Courses.cutOf(db.runs().get(id)!!, day))
    }

    @Test fun ownTemplateDropsWhatOverlapsTheLastBell() = runBlocking<Unit> {
        val c = course("Khóa tự tạo", 1, 0, mapOf(0 to listOf(4 to 10, 6 to 30, 9 to 0, 14 to 0)))
        Courses.add(ctx, k10, today + 5, remind = false)
        val cut = Courses.cuts(ctx, c, today + 16, today + 16)!!.single()
        assertEquals(listOf("04:10", "06:30"), cut.dropped.map { it.hhmm() })
        assertEquals(9 * 60, cut.from)
        // Không còn chuông nào sau khi bỏ thì báo trùng như cũ.
        val none = course("Khóa sáng sớm", 1, 0, mapOf(0 to listOf(4 to 10)))
        assertNull(Courses.cuts(ctx, none, today + 16, today + 16))
    }
}
