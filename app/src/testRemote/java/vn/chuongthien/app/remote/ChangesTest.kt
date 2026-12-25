package vn.chuongthien.app.remote

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.*
import java.time.LocalDate

/** Bản 1.6c, B3: danh sách thay đổi chưa gửi đếm theo việc người dùng làm, và bỏ thay đổi nào thì đúng phần đó về như gốc. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ChangesTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private lateinit var base: JSONObject
    private val id = "00000000000000cc"

    @Before fun up() { vn.chuongthien.app.Lang.set(ctx, vn.chuongthien.app.Lang.VI); Store.select(ctx, id); mark() }
    @After fun down() { Store.select(ctx, null); Store.forget(ctx, id) }

    private fun mark() = runBlocking { db.programs().all(); base = Backup.snapshot(ctx) }
    private fun list() = runBlocking { Changes.list(base, Backup.snapshot(ctx)) }
    private fun say(l: List<Change>) = l.joinToString("\n") { "${it.tag} | ${it.where} | ${it.title} | ${it.old} → ${it.new} | ${it.detail}" }

    /** So từng dòng theo mã, không theo thứ tự cột. */
    private fun rows(o: JSONObject): Map<String, String> = listOf("ringtone", "program", "bell", "course_run").flatMap { t ->
        val a = o.optJSONArray(t) ?: JSONArray()
        List(a.length()) { a.getJSONObject(it) }.map { r -> "$t${r.getLong("id")}" to r.keys().asSequence().sorted().joinToString { k -> "$k=${r.get(k)}" } }
    }.toMap() + (o.optJSONObject("prefs") ?: JSONObject()).let { p -> p.keys().asSequence().associate { "p$it" to p.get(it).toString() } }

    /** Bỏ lần lượt từng thay đổi: danh sách ngắn dần, cuối cùng y như gói gốc. */
    private fun undoAll() {
        var cur = runBlocking { Backup.snapshot(ctx) }
        var l = Changes.list(base, cur)
        while (l.isNotEmpty()) {
            val left = l.drop(1).map { it.title }
            cur = Changes.undo(cur, l[0])
            val n = Changes.list(base, cur)
            assertEquals("bỏ \"${l[0].title}\" chỉ mất đúng dòng đó", left.sorted(), n.map { it.title }.sorted())
            l = n
        }
        val a = rows(base); val b = rows(cur)
        assertEquals((a.keys + b.keys).filter { a[it] != b[it] }.joinToString("\n") { "$it\n  gốc ${a[it]}\n  nay ${b[it]}" }, a, b)
        runBlocking { Backup.applySnapshot(ctx, cur) }
        assertTrue(list().isEmpty())
    }

    private fun bells(day: Int) = runBlocking { db.bells().program(2).filter { it.day == day }.sortedBy { it.minuteOfDay } }
    private fun upd(b: Bell) = runBlocking { db.bells().update(b) }

    @Test fun nothingChanged() { assertTrue(list().isEmpty()); val b = bells(2)[0]; upd(b.copy(minute = b.minute + 1)); assertEquals(1, list().size); upd(b); assertTrue(list().isEmpty()) }

    /** Ví dụ của chủ dự án: thiền chung chiều Ngày 1 từ 14:30 sang 14:00 là một thay đổi, các chuông đổi theo là chữ nhỏ. */
    @Test fun afternoonSittingIsOneChange() {
        val sit = runBlocking { CourseOpt.sit(db.programs().get(2)!!)!! }
        assertTrue(runBlocking { CourseOpt.setEarly(ctx, 2, true) })
        val l = list()
        assertEquals(say(l), 1, l.size)
        assertEquals("Thiền chung chiều", l[0].title); assertEquals(sit.usual, l[0].old); assertEquals(sit.other, l[0].new)
        assertTrue(l[0].detail.isNotEmpty())
        undoAll()
    }

    /** Khóa đang chạy: cả khóa và bản chạy riêng cùng đổi thì vẫn là một. */
    @Test fun choicesOfARunningCourse() {
        val r = runBlocking { db.runs().get(Courses.startNow(ctx, 2, 0))!!.also { Courses.ensureCopies(ctx) }.let { db.runs().get(it.id)!! } }
        mark()
        runBlocking { CourseOpt.change(ctx, r, early = true, doha = false) }
        val l = list()
        assertEquals(say(l), setOf("Thiền chung chiều", "Doha buổi sáng"), l.map { it.title }.toSet()); assertEquals(2, l.size)
        undoAll()
    }

    @Test fun sameEditOnManyDaysIsOne() {
        val d2 = bells(2).last()
        val all = runBlocking { db.bells().program(2).filter { DayGroups.key(it) == DayGroups.key(d2) } }
        assertTrue(all.size > 1)
        all.forEach { upd(it.copy(hour = 21, minute = 41)) }
        val l = list()
        assertEquals(say(l), 1, l.size); assertEquals("21:41", l[0].new)
        undoAll()
    }

    @Test fun addDeleteAndEditAreThree() {
        val x = bells(3)
        runBlocking { db.bells().insert(x[0].copy(id = 0, hour = 10, minute = 7, name = "Chuông mới")); db.bells().delete(x[1]) }
        upd(x[2].copy(enabled = !x[2].enabled))
        val l = list()
        assertEquals(say(l), listOf(Change.Tag.ADD, Change.Tag.DEL, Change.Tag.EDIT).sorted(), l.map { it.tag }.sorted())
        undoAll()
    }

    @Test fun shiftingADayIsOne() {
        bells(4).forEach { upd(it.copy(hour = (it.minuteOfDay + 5) / 60, minute = (it.minuteOfDay + 5) % 60)) }
        val l = list()
        assertTrue(say(l), l.any { it.title == "Dời ${bells(4).size} chuông" && it.new == "Muộn hơn 5 phút" })
        undoAll()
    }

    @Test fun mergeAndSplitDays() {
        val b = bells(5)[0]; upd(b.copy(minute = b.minute + 1)); mark()
        val g = runBlocking { DayGroups.of(db.programs().get(2)!!, db.bells().program(2)) }.first { 5 !in it.days && it.days.size > 1 }
        runBlocking { DayGroups.mergeDays(ctx, 2, listOf(5) + g.days, g.days[0]) }
        val l = list()
        assertEquals(say(l), 1, l.size); assertTrue(say(l), l[0].title.startsWith("Gộp"))
        undoAll()
        runBlocking { DayGroups.splitDays(ctx, 2, listOf(g.days[1])) }
        val s = list()
        assertEquals(say(s), 1, s.size); assertTrue(say(s), s[0].title.startsWith("Tách riêng"))
        undoAll()
    }

    /** Xếp một khóa kéo theo bản chạy riêng, vẫn là một dòng; xóa cũng vậy. */
    @Test fun coursesAreOneEach() {
        val r = runBlocking { Courses.startNow(ctx, 2, 1).also { Courses.ensureCopies(ctx) } }
        assertEquals(say(list()), 1, list().size); assertEquals(Change.Tag.ADD, list()[0].tag)
        undoAll()
        runBlocking { db.runs().all().forEach { Courses.delete(ctx, it) } }
        val id2 = runBlocking { Courses.startNow(ctx, 2, 1).also { Courses.ensureCopies(ctx) } }; mark()
        runBlocking { Courses.changeDay(ctx, db.runs().get(id2)!!, 3) }
        assertEquals(say(list()), 1, list().size); assertEquals(Change.Tag.EDIT, list()[0].tag); undoAll()
        runBlocking { Courses.delete(ctx, db.runs().get(id2)!!) }
        assertEquals(say(list()), 1, list().size); assertEquals(Change.Tag.DEL, list()[0].tag); undoAll()
        assertTrue(r > 0)
    }

    /** "Chỉ hôm nay" ở khóa đang chạy: một dòng, có ghi ngày. */
    @Test fun onlyTodayIsOne() {
        val run = runBlocking { val i = Courses.startNow(ctx, 2, 2); Courses.ensureCopies(ctx); db.runs().get(i)!! }; mark()
        val today = LocalDate.now()
        val day = runBlocking { Plan.on(ctx, today) }
        val old = runBlocking { db.bells().program(run.copyId).filter { it.day == day.day }.maxBy { it.minuteOfDay } }
        runBlocking { DayShift.writeToday(ctx, today.toEpochDay(), day, old, old.copy(minute = (old.minute + 3) % 60)) }
        val l = list()
        assertEquals(say(l), 1, l.size)
        undoAll()
    }

    @Test fun programsDaysAndPrefs() {
        val n = runBlocking { Courses.copyProgram(db, db.programs().get(2)!!, name = "Bản sao").first }
        assertEquals(say(list()), 1, list().size); assertEquals("Bản sao", list()[0].title); undoAll()
        runBlocking { db.programs().update(db.programs().get(2)!!.copy(name = "Khóa đổi tên", showSeek = !db.programs().get(2)!!.showSeek)) }
        assertEquals(say(list()), 2, list().size); undoAll()
        val song = runBlocking { db.ringtones().insert(Ringtone(name = "Bài thêm", uri = "file:y.mp3", durationMs = 1)) }
        assertEquals(say(list()), 1, list().size)
        upd(bells(2)[0].copy(ringtoneId = song))
        assertEquals("bài thêm đi theo chuông vừa đổi", 1, list().size); undoAll()
        assertTrue(n > 2)
    }
}
