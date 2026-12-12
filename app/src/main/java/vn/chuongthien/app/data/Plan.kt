package vn.chuongthien.app.data

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Ngày nào chạy chương trình nào, ngày thứ mấy. */
object Plan {
    data class Day(
        val program: Program,
        val day: Int,
        val date: LocalDate,
        /** Khóa thiền đang chạy theo Lịch khai giảng; null là Chế độ mặc định */
        val run: CourseRun? = null,
        /** Chế độ mặc định đã sửa riêng cho ngày này */
        val override: Boolean = false,
    ) {
        val isCourse get() = run != null
        val courseName get() = run?.name ?: program.name
        /** "Ngày 3 · Khoá 10 ngày" hoặc tên chương trình mặc định */
        val title: String
            get() = when {
                run != null -> "Ngày $day · ${run.name}"
                override -> "${program.name} (sửa riêng ngày này)"
                else -> program.name
            }
        val kind: String get() = if (run != null) "Khóa thiền" else "Chế độ mặc định"
        val epochDay get() = date.toEpochDay()
    }

    /** Một phần của ngày: chuông có giờ (phút trong ngày) trong [fromMin, toMin) chạy theo [day]. */
    data class Slot(val day: Day, val fromMin: Int, val toMin: Int) {
        fun has(b: Bell) = (b.hour * 60 + b.minute).let { it >= fromMin && it < toMin }
    }

    /** [main]: chương trình chính của ngày. Ngày cuối khóa hoặc ngày dừng khóa có thêm phần Chế độ mặc định. */
    data class DayPlan(val main: Day, val slots: List<Slot>) {
        val rest: Day? get() = slots.getOrNull(1)?.day
        val restFromMin: Int? get() = slots.getOrNull(1)?.fromMin
    }

    /** Chương trình chế độ mặc định; nếu chương trình đã chọn không còn thì lấy chương trình một ngày đầu tiên. */
    suspend fun defaultProgram(ctx: Context): Program {
        val db = AppDb.get(ctx)
        val p = Prefs(ctx)
        db.programs().get(p.defaultProgramId)?.takeIf { !it.isCourse && !it.hidden }?.let { return it }
        val other = db.programs().all().firstOrNull { !it.isCourse }
        if (other != null) {
            p.defaultProgramId = other.id
            return other
        }
        val id = db.programs().insert(Program(name = Seed.NO_COURSE_NAME, isCourse = false, dayCount = 1))
        p.defaultProgramId = id
        return db.programs().get(id)!!
    }

    /** Mili giây tính từ 0h của ngày chứa [t] (giờ máy). */
    fun msOfDay(t: Long): Long = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalTime().toNanoOfDay() / 1_000_000

    fun dateOf(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
    private fun minuteOf(t: Long): Int = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalTime().let { it.hour * 60 + it.minute }

    suspend fun of(ctx: Context, date: LocalDate): DayPlan {
        val db = AppDb.get(ctx)
        val d = date.toEpochDay()
        val rest = db.programs().forDay(d)?.let { Day(it, 0, date, override = true) }
            ?: Day(defaultProgram(ctx), 0, date)
        for (r in db.runs().all()) {
            val prog = Courses.programOf(db, r) ?: continue
            val last = Courses.lastDay(r, prog)
            if (d < r.startDay || d > last) continue
            val endDay = if (r.endedAt > 0) dateOf(r.endedAt).toEpochDay() else Long.MAX_VALUE
            if (d > endDay) continue
            val main = Day(prog, (d - r.startDay).toInt(), date, run = r)
            var cut = 24 * 60
            if (d == endDay) cut = minuteOf(r.endedAt) + 1
            if (d == last) {
                val lastMin = db.bells().day(prog.id, main.day).filter { it.enabled }.maxOfOrNull { it.hour * 60 + it.minute } ?: -1
                cut = minOf(cut, lastMin + 1)
            }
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
