package vn.chuongthien.app.data

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr

/** Ngày nào chạy chương trình nào, ngày thứ mấy. */
object Plan {
    data class Day(
        val program: Program,
        /** Ngày thứ mấy trong danh sách của chương trình (tính từ 0) */
        val day: Int,
        val date: LocalDate,
        /** Khóa thiền đang chạy theo Lịch khóa thiền; null là Chế độ mặc định */
        val run: CourseRun? = null,
        /** Chương trình gốc để lấy tên (Hôm nay sửa riêng thì [program] là bản sao, tên có thể đã cũ) */
        val origin: Program = program,
    ) {
        /** Tên chương trình gốc, luôn theo tên mới nhất (việc 20, bản 1.2) */
        val label get() = origin.label
        val isCourse get() = run != null
        /** Không có khóa và không có Chế độ mặc định: không chuông nào kêu */
        val none get() = run == null && program.id <= 0
        /** Số ngày hiện cho người dùng (Ngày -1, Ngày 0, Ngày 3; chương trình thường: Ngày 1, Ngày 2) */
        val num get() = if (run != null) (date.toEpochDay() - run.startDay).toInt() else program.num(day)
        val courseName get() = run?.let { Courses.runLabel(it.name) } ?: label
        /** "Ngày 3 · Khoá 10 ngày", hoặc tên Chế độ mặc định (nhiều ngày thì kèm ngày) */
        val title: String
            get() = when {
                run != null -> "${if (program.numbered) Lang.dayName(num) else program.dayName(day)} · ${Courses.runLabel(run.name)}"
                none -> tr("Không có chuông", "No bells")
                program.dayCount > 1 -> "${origin.fullDayName(day)} · $label"
                else -> label
            }
        val epochDay get() = date.toEpochDay()
    }

    /** Một phần của ngày: chuông có giờ (phút trong ngày) trong [fromMin, toMin) chạy theo [day]. */
    data class Slot(val day: Day, val fromMin: Int, val toMin: Int) {
        fun has(b: Bell) = (b.hour * 60 + b.minute).let { it >= fromMin && it < toMin }
    }

    /** [main]: chương trình chính của ngày. Ngày dừng khóa giữa chừng có thêm phần Chế độ mặc định. */
    data class DayPlan(val main: Day, val slots: List<Slot>) {
        /** Mục 6 (bản 1.3.1): ngày chung hai khóa (khóa trước kêu đến hết chuông cuối, khóa sau kêu từ chuông đầu). */
        /** Mục G (1.6b): ngày cuối của khóa, từ phút này về chuông ngày thường; null là không có. */
        val backFrom: Int? get() = slots.getOrNull(1)?.takeIf { main.run != null && it.day.run == null }?.fromMin
        val shared: Boolean get() = slots.size == 2 && slots.all { it.day.run != null }
        /** Phần Chế độ mặc định sau khi dừng khóa giữa chừng (ngày chung hai khóa thì không có). */
        val rest: Day? get() = if (shared) null else slots.getOrNull(1)?.day
    }

    /** Chương trình ảo, không có chuông: dùng khi không chọn Chế độ mặc định. */
    val EMPTY = Program(id = -1, name = "", isCourse = false, dayCount = 1)

    /**
     * Chương trình Chế độ mặc định; null là chưa chọn (Chế độ mặc định không bắt buộc).
     * Chương trình đã chọn bị xóa hoặc đổi thành khóa thiền thì coi như chưa chọn.
     */
    suspend fun defaultProgram(ctx: Context): Program? {
        val p = Prefs(ctx)
        if (p.defaultProgramId <= 0) return null
        val prog = AppDb.get(ctx).programs().get(p.defaultProgramId)?.takeIf { !it.isCourse && !it.hidden }
        if (prog == null) p.defaultProgramId = 0
        return prog
    }

    /** Đặt (hoặc bỏ, [id] = 0) Chế độ mặc định. Chương trình nhiều ngày bắt đầu từ Ngày 1 vào hôm nay. */
    fun setDefault(ctx: Context, id: Long) {
        val p = Prefs(ctx)
        p.defaultProgramId = id
        p.defaultAnchor = LocalDate.now().toEpochDay()
    }

    /**
     * Chương trình thường nhiều ngày chạy vòng: Ngày 1 là ngày đặt làm Chế độ mặc định;
     * sau mỗi khóa thiền thì bắt đầu lại từ Ngày 1 (khóa dừng giữa chừng: từ chính ngày dừng).
     */
    fun anchor(prefAnchor: Long, runEnds: List<Long>, d: Long): Long =
        maxOf(prefAnchor, runEnds.filter { it <= d }.maxOrNull() ?: Long.MIN_VALUE)

    /** Ngày thứ mấy (từ 0) của chương trình [count] ngày chạy vòng vào ngày [d]. */
    fun cycleIndex(anchor: Long, count: Int, d: Long): Int = if (count <= 1) 0 else Math.floorMod(d - anchor, count.toLong()).toInt()

    /** Ngày Chế độ mặc định bắt đầu lại sau mỗi khóa (để tính vòng). */
    private suspend fun runRestarts(db: AppDb): List<Long> = db.runs().all().mapNotNull { r ->
        val prog = Courses.programOf(db, r) ?: return@mapNotNull null
        if (r.endedAt > 0) dateOf(r.endedAt).toEpochDay().coerceAtMost(Courses.lastDay(r, prog) + 1)
        // Mục G: ngày cuối về chuông ngày thường giữa chừng thì vòng ngày thường bắt đầu lại từ chính ngày đó.
        else Courses.lastDay(r, prog) + if (prog.isCourse && Presets.lastDayCut(prog) != null) 0 else 1
    }

    /**
     * A5: gọi trước khi xóa lịch khóa. Vòng ngày thường đếm lại từ sau khóa gần nhất; xóa khóa đó thì mốc mất, hôm nay nhảy
     * sang ngày khác. Ghi mốc đang dùng vào cài đặt để giữ nguyên.
     */
    suspend fun keepAnchor(ctx: Context) {
        val p = Prefs(ctx)
        if (p.defaultProgramId <= 0) return
        val a = anchor(p.defaultAnchor, runRestarts(AppDb.get(ctx)), LocalDate.now().toEpochDay())
        if (a != p.defaultAnchor) p.defaultAnchor = a
    }

    /** "Đổi ngày đang ở" cho Chế độ mặc định chạy vòng: từ hôm nay chạy theo ngày thứ [index] (từ 0). */
    suspend fun changeDefaultDay(ctx: Context, count: Int, index: Int) {
        val today = LocalDate.now().toEpochDay()
        val ends = runRestarts(AppDb.get(ctx)).filter { it <= today }
        var a = today - index
        val floor = ends.maxOrNull()
        if (floor != null && a < floor) a += ((floor - a + count - 1) / count) * count
        Prefs(ctx).defaultAnchor = a
    }

    fun dateOf(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
    private fun minuteOf(t: Long): Int = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalTime().let { it.hour * 60 + it.minute }

    /** Chế độ mặc định chạy vào [date] (ngày nào của chương trình). */
    suspend fun defaultDay(ctx: Context, date: LocalDate): Day {
        val prog = defaultProgram(ctx) ?: return Day(EMPTY, 0, date)
        val d = date.toEpochDay()
        val db = AppDb.get(ctx)
        val a = anchor(Prefs(ctx).defaultAnchor, runRestarts(db), d)
        // Hôm nay đã sửa riêng ở màn Hôm nay thì chạy bản riêng đó (xem TodayEdit).
        return Day(db.programs().overrideOf(prog.id, d) ?: prog, cycleIndex(a, prog.dayCount, d), date, origin = prog)
    }

    /**
     * Chương trình chạy vào [date]. Khóa nào đang chạy thì lấy theo [Courses.info] (một nguồn duy nhất, Lịch khóa thiền
     * và Hôm nay đọc cùng một chỗ). Khóa còn chạy luôn đứng trước khóa đã dừng trong ngày: dừng một khóa rồi bắt đầu
     * (hoặc xếp lịch) khóa khác ngay hôm đó thì khóa mới chạy, không bị khóa cũ che mất (lỗi 1.0, 1.1).
     */
    suspend fun of(ctx: Context, date: LocalDate): DayPlan {
        val db = AppDb.get(ctx)
        val d = date.toEpochDay()
        val rest = defaultDay(ctx, date)
        var stopped: Day? = null
        val running = mutableListOf<Pair<Day, Courses.Info>>()
        for (r in db.runs().all()) {
            val prog = Courses.programOf(db, r) ?: continue
            val i = Courses.info(r, prog, d)
            val course = Day(prog, (d - i.first).toInt(), date, run = r)
            // Mục T (1.6b): ngày chuẩn bị (trước Ngày 0) không có chuông thì không chiếm ngày, chuông ngày thường vẫn kêu.
            if (d in i.first until i.zero && db.bells().day(prog.id, course.day).isEmpty()) continue
            // Khóa đang chạy phủ trọn ngày; ngày cuối khóa (hết tự nhiên) cả ngày vẫn thuộc khóa, Chế độ mặc định chạy từ sáng hôm sau.
            if (i.state == Courses.RUNNING) running += course to i
            if (stopped == null && r.endedAt > 0 && dateOf(r.endedAt).toEpochDay() == d && d in i.first..Courses.lastDay(r, prog)) stopped = course
        }
        // Mục G (1.6b): ngày cuối của khóa có giờ về chuông ngày thường thì từ giờ đó chạy Chế độ mặc định.
        fun backAt(x: Pair<Day, Courses.Info>): Int? = Presets.lastDayCut(x.first.program)?.takeIf { d == Courses.lastDay(x.second.run, x.first.program) }
        if (running.size == 1) {
            val it = running[0].first
            val back = backAt(running[0]) ?: return DayPlan(it, listOf(Slot(it, 0, 24 * 60)))
            return DayPlan(it, listOf(Slot(it, 0, back), Slot(rest, back, 24 * 60)))
        }
        if (running.size >= 2) {
            // Mục 6 (bản 1.3.1): ngày chung hai khóa ở chỗ nối. Khóa trước kêu các chuông trước giờ chuông đầu của khóa sau,
            // khóa sau kêu từ đó. Ngày chính là khóa sau (khóa còn chạy tiếp từ mai).
            // Mục AK (1.6b): khóa sau đã đồng ý bỏ các chuông đầu thì chỉ kêu từ mốc cắt. Khóa trước thôi kêu từ giờ về ngày thường.
            val two = running.sortedBy { it.second.first }
            val (e, l) = two[0].first to two[1].first
            val from = Courses.cutOf(two[1].second.run, two[1].second.first)
            val cut = db.bells().day(l.program.id, l.day).map { it.minuteOfDay }.filter { it >= from }.minOrNull() ?: 24 * 60
            return DayPlan(l, listOf(Slot(e, 0, minOf(cut, backAt(two[0]) ?: cut)), Slot(l, cut, 24 * 60)))
        }
        // Ngày bấm Dừng khóa (kể cả ngày cuối): chuông trước lúc dừng vẫn thuộc khóa, từ phút kế tiếp là Chế độ mặc định
        // (hoặc không có chuông nếu chưa đặt), và hôm nay hiện ngay như Chế độ mặc định.
        stopped?.let { course ->
            val cut = (minuteOf(course.run!!.endedAt) + 1).coerceAtMost(24 * 60)
            val slots = mutableListOf(Slot(course, 0, cut))
            if (cut < 24 * 60) slots += Slot(rest, cut, 24 * 60)
            return DayPlan(rest, slots)
        }
        return DayPlan(rest, listOf(Slot(rest, 0, 24 * 60)))
    }

    /** Chương trình chính chạy vào [date]. */
    suspend fun on(ctx: Context, date: LocalDate): Day = of(ctx, date).main

    /** Mọi chuông (cả chuông đang tắt) của ngày [date], kèm phần ngày nó thuộc về. */
    suspend fun allBellsOn(ctx: Context, date: LocalDate): List<Pair<Bell, Day>> {
        val db = AppDb.get(ctx)
        val plan = of(ctx, date)
        val l = plan.slots.flatMap { s -> if (s.day.program.id <= 0) emptyList() else db.bells().day(s.day.program.id, s.day.day).filter { s.has(it) }.map { it to s.day } }
            .sortedWith(compareBy({ it.first.hour }, { it.first.minute }, { it.first.id }))
        // Mục 7 (bản 1.3.1): vị trí phát "Đổi theo ngày" đọc từ bảng riêng.
        val pos = PlayPos.rows(db, l.map { it.first })
        return if (pos.isEmpty()) l else l.map { PlayPos.apply(it.first, pos) to it.second }
    }

    /** Các chuông đang bật sẽ kêu vào [date]. */
    suspend fun bellsOn(ctx: Context, date: LocalDate): List<Pair<Bell, Day>> =
        allBellsOn(ctx, date).filter { it.first.enabled }
}
