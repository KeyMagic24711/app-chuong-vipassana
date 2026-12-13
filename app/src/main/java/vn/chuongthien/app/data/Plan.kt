package vn.chuongthien.app.data

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Ngày nào chạy chương trình nào, ngày thứ mấy. */
object Plan {
    data class Day(
        val program: Program,
        /** Vị trí ngày trong chương trình (chuông lưu theo vị trí này) */
        val day: Int,
        val date: LocalDate,
        /** Khóa thiền đang chạy theo Lịch khóa thiền; null là Chế độ mặc định */
        val run: CourseRun? = null,
        /** Chế độ mặc định đã sửa riêng cho ngày này */
        val override: Boolean = false,
    ) {
        val isCourse get() = run != null
        /** Không có khóa và không chọn Chế độ mặc định: hôm nay không có chuông nào. */
        val none get() = run == null && !override && program.id == NO_PROGRAM_ID
        /** Số ngày hiện cho người dùng: Ngày 0 là ngày bắt đầu khóa, ngày trước đó số âm. */
        val num get() = if (run != null) program.num(day) else 0
        val courseName get() = run?.name ?: program.name
        /** "Ngày 3 · Khoá 10 ngày" hoặc tên chương trình mặc định */
        val title: String
            get() = when {
                run != null -> "Ngày $num · ${run.name}"
                override -> "${program.name} (sửa riêng ngày này)"
                none -> "Hôm nay không có chuông nào"
                else -> program.name
            }
        val kind: String get() = when {
            run != null -> "Khóa thiền"
            none -> ""
            program.isShared -> "Thiền chung"
            else -> "Chế độ mặc định"
        }
        val epochDay get() = date.toEpochDay()
    }

    /** id giả dùng khi không có Chế độ mặc định; không có chuông nào mang id này. */
    const val NO_PROGRAM_ID = -1L
    private val NO_PROGRAM = Program(id = NO_PROGRAM_ID, name = "", isCourse = false, dayCount = 1)

    /** Một phần của ngày: chuông có giờ (phút trong ngày) trong [fromMin, toMin) chạy theo [day]. */
    data class Slot(val day: Day, val fromMin: Int, val toMin: Int) {
        fun has(b: Bell) = (b.hour * 60 + b.minute).let { it >= fromMin && it < toMin }
    }

    /** [main]: chương trình chính của ngày. Ngày cuối khóa hoặc ngày dừng khóa có thêm phần Chế độ mặc định. */
    data class DayPlan(val main: Day, val slots: List<Slot>) {
        val rest: Day? get() = slots.getOrNull(1)?.day
        val restFromMin: Int? get() = slots.getOrNull(1)?.fromMin
    }

    /**
     * Chương trình Chế độ mặc định; null là không chọn (Lucas chốt 13/12/2026: Chế độ mặc định không bắt buộc,
     * không có khóa chạy và không có mặc định thì không có chuông nào kêu).
     * Chương trình đã chọn không còn hoặc đã thành khóa thiền thì coi như không chọn.
     */
    suspend fun defaultProgram(ctx: Context): Program? {
        val p = Prefs(ctx)
        if (p.defaultProgramId == Prefs.NO_DEFAULT) return null
        val prog = AppDb.get(ctx).programs().get(p.defaultProgramId)?.takeIf { !it.isCourse && !it.hidden }
        if (prog == null) p.defaultProgramId = Prefs.NO_DEFAULT
        return prog
    }

    /** Ngày lịch đầu tiên (epochDay) của khóa [r] chạy theo chương trình [p]: ngày khai giảng trừ số ngày âm. */
    fun firstDay(r: CourseRun, p: Program?): Long = r.startDay - (p?.start ?: 0)

    /** Mili giây tính từ 0h của ngày chứa [t] (giờ máy). */
    fun msOfDay(t: Long): Long = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalTime().toNanoOfDay() / 1_000_000

    fun dateOf(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
    private fun minuteOf(t: Long): Int = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalTime().let { it.hour * 60 + it.minute }

    suspend fun of(ctx: Context, date: LocalDate): DayPlan {
        val db = AppDb.get(ctx)
        val d = date.toEpochDay()
        val rest = db.programs().forDay(d)?.let { Day(it, 0, date, override = true) }
            ?: Day(defaultProgram(ctx) ?: NO_PROGRAM, 0, date)
        for (r in db.runs().all()) {
            val prog = Courses.programOf(db, r) ?: continue
            val first = firstDay(r, prog)
            val last = Courses.lastDay(r, prog)
            if (d < first || d > last) continue
            val endDay = if (r.endedAt > 0) dateOf(r.endedAt).toEpochDay() else Long.MAX_VALUE
            if (d > endDay) continue
            val main = Day(prog, (d - first).toInt(), date, run = r)
            var cut = 24 * 60
            // Dừng khóa giữa chừng: về Chế độ mặc định từ chuông kế tiếp.
            // Ngày cuối khóa: cả ngày vẫn thuộc khóa, Chế độ mặc định chạy từ sáng hôm sau (Lucas chốt 13/12/2026).
            if (d == endDay && d != last) cut = minuteOf(r.endedAt) + 1
            val slots = mutableListOf(Slot(main, 0, cut))
            if (cut < 24 * 60) slots += Slot(rest, cut, 24 * 60)
            return DayPlan(main, slots)
        }
        return DayPlan(rest, listOf(Slot(rest, 0, 24 * 60)))
    }

    /** Chương trình chính chạy vào [date]. */
    suspend fun on(ctx: Context, date: LocalDate): Day = of(ctx, date).main

    /** Mọi chuông (cả chuông đang tắt) của ngày [date], kèm phần ngày nó thuộc về. */
    suspend fun allBellsOn(ctx: Context, date: LocalDate): List<Pair<Bell, Day>> {
        val db = AppDb.get(ctx)
        val plan = of(ctx, date)
        return plan.slots.flatMap { s -> db.bells().day(s.day.program.id, s.day.day).filter { s.has(it) }.map { it to s.day } }
            .sortedWith(compareBy({ it.first.hour }, { it.first.minute }, { it.first.id }))
    }

    /** Các chuông đang bật sẽ kêu vào [date]. */
    suspend fun bellsOn(ctx: Context, date: LocalDate): List<Pair<Bell, Day>> =
        allBellsOn(ctx, date).filter { it.first.enabled }
}
