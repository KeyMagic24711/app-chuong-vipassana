package vn.chuongthien.app.data

import android.content.Context
import java.time.LocalDate

/** Ngày nào chạy chương trình nào, ngày thứ mấy. */
object Plan {
    data class Day(val program: Program, val day: Int) {
        val isCourse get() = program.isCourse
        /** "Ngày 3 · Khoá 10 ngày" hoặc "Ngày thường" */
        val title: String get() = if (isCourse) "Ngày $day · ${program.name}" else program.name
        val kind: String get() = if (isCourse) "Khóa thiền" else "Chế độ mặc định"
    }

    /** Chương trình chế độ mặc định; nếu chương trình đã chọn không còn thì lấy chương trình một ngày đầu tiên. */
    suspend fun defaultProgram(ctx: Context): Program {
        val db = AppDb.get(ctx)
        val p = Prefs(ctx)
        db.programs().get(p.defaultProgramId)?.takeIf { !it.isCourse }?.let { return it }
        val other = db.programs().all().firstOrNull { !it.isCourse }
        if (other != null) {
            p.defaultProgramId = other.id
            return other
        }
        val id = db.programs().insert(Program(name = Seed.DEFAULT_NAME, isCourse = false, dayCount = 1))
        p.defaultProgramId = id
        return db.programs().get(id)!!
    }

    /** Chương trình chạy vào [date]. Lịch khai giảng (khóa thiền chạy theo ngày) thêm ở bước 2. */
    suspend fun on(ctx: Context, @Suppress("UNUSED_PARAMETER") date: LocalDate): Day = Day(defaultProgram(ctx), 0)

    /** Các chuông đang bật sẽ kêu vào [date]. */
    suspend fun bellsOn(ctx: Context, date: LocalDate): List<Bell> {
        val d = on(ctx, date)
        return AppDb.get(ctx).bells().day(d.program.id, d.day).filter { it.enabled }
    }
}
