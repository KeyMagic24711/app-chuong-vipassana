package vn.chuongthien.app.data

import android.content.Context
import androidx.room.withTransaction
import vn.chuongthien.app.tr

/**
 * Sửa chuông ở màn Hôm nay chỉ đổi hôm nay, không hỏi gì thêm:
 * - khóa thiền đang chạy: ghi vào bản chạy riêng của khóa (chương trình gốc không đổi);
 * - Chế độ mặc định: ghi vào bản riêng của hôm nay (chương trình có forDay), hết ngày thì tự bỏ.
 * Muốn đưa vào lịch gốc thì chọn "Cập nhật ngày này vào lịch gốc": chép nguyên cả ngày, thay ngày đó của lịch gốc.
 */
object TodayEdit {
    /** Những gì làm nên một chuông (không tính id, chương trình, ngày, vị trí phát "Đổi theo ngày"). */
    private fun key(b: Bell) = listOf(b.hour, b.minute, b.name, b.ringtoneId, b.enabled, PlayPos.strip(b.parts))

    fun same(a: List<Bell>, b: List<Bell>): Boolean =
        a.map { key(it).toString() }.sorted() == b.map { key(it).toString() }.sorted()

    /**
     * Một thay đổi chuông hôm nay ([date], epochDay) của Chế độ mặc định [src]: chuyển sang bản riêng của hôm nay
     * (tạo nếu chưa có, chép cả chương trình). Trả về (cũ, mới) đã trỏ vào bản riêng; cũ null là thêm, mới null là xóa.
     */
    suspend fun toToday(ctx: Context, src: Program, date: Long, old: Bell?, new: Bell?): Pair<Bell?, Bell?> {
        val db = AppDb.get(ctx)
        return db.withTransaction {
            val existing = db.programs().overrideOf(src.id, date)
            val (id, map) = existing?.let { it.id to emptyMap() } ?: Courses.copyProgram(db, src, runOf = src.id, forDay = date)
            // Mục 7: chuông trong bản riêng trỏ về chuông gốc ([PlayPos.key]); giữ vị trí phát lúc mở màn sửa ([b.parts]).
            val o = old?.let { b ->
                map[b.id]?.let { b.copy(id = it, programId = id, originId = PlayPos.key(b)) }
                    ?: db.bells().day(id, b.day).firstOrNull { key(it) == key(b) }?.copy(parts = b.parts)
            }
            val n = new?.copy(id = o?.id ?: 0, programId = id, originId = o?.originId)
            // Chuông cũ không còn trong bản riêng (vừa bị xóa ở chỗ khác): sửa thành thêm mới, xóa thì thôi.
            (if (old != null && o == null) null else o) to n
        }
    }

    /** Hôm nay khác lịch gốc thế nào. */
    data class State(
        /** Lịch gốc; null là đã bị xóa. */
        val source: Program?,
        /** Ngày này không còn trong lịch gốc (lịch gốc đã bớt ngày). */
        val outside: Boolean,
        val differs: Boolean,
    ) {
        val canSync get() = source != null && !outside && differs
    }

    /** null: hôm nay đang chạy thẳng lịch gốc (chưa sửa gì) hoặc không có chuông. */
    suspend fun state(ctx: Context, day: Plan.Day): State? {
        val p = day.program
        val srcId = p.runOf ?: return null
        val db = AppDb.get(ctx)
        val src = db.programs().get(srcId)?.takeIf { !it.hidden }
            ?: return State(null, outside = false, differs = false)
        if (day.day >= src.dayCount) return State(src, outside = true, differs = false)
        return State(src, outside = false, differs = !same(db.bells().day(p.id, day.day), db.bells().day(src.id, day.day)))
    }

    /** Chép nguyên cả ngày hôm nay (mọi chuông, kể cả chuông đang tắt) vào ngày đó của lịch gốc, thay chuông cũ. Ghi Lịch sử. */
    suspend fun saveToSource(ctx: Context, day: Plan.Day): Boolean {
        val db = AppDb.get(ctx)
        val p = day.program
        val src = db.programs().get(p.runOf ?: return false)?.takeIf { !it.hidden && day.day < it.dayCount } ?: return false
        db.withTransaction {
            val mine = db.bells().day(p.id, day.day)
            db.bells().deleteDay(src.id, day.day)
            // Mục 7: chuông mới của lịch gốc đi tiếp vị trí phát của chuông hôm nay (không quay về bài 1).
            mine.forEach { b -> PlayPos.copy(db, b, db.bells().insert(b.copy(id = 0, programId = src.id, originId = null))) }
            // Chế độ mặc định: hôm nay giờ đã giống lịch gốc, bỏ bản riêng.
            if (p.forDay != null) Courses.dropProgram(db, p.id)
        }
        log(ctx, { src.dayName(day.day) + " · " + src.label }) { tr("Đã cập nhật ngày này vào lịch gốc", "Saved this day to the original program") }
        return true
    }

    /** Bỏ mọi thay đổi của hôm nay, chạy lại theo lịch gốc. Ghi Lịch sử. */
    suspend fun restore(ctx: Context, day: Plan.Day): Boolean {
        val db = AppDb.get(ctx)
        val p = day.program
        val src = db.programs().get(p.runOf ?: return false)?.takeIf { !it.hidden && day.day < it.dayCount } ?: return false
        db.withTransaction {
            if (p.forDay != null) Courses.dropProgram(db, p.id)
            else {
                // Khóa đang chạy: chuông chép lại từ lịch gốc giữ vị trí phát của chuông cũ cùng giờ, cùng tên (nếu có).
                val before = db.bells().day(p.id, day.day)
                db.bells().deleteDay(p.id, day.day)
                db.bells().day(src.id, day.day).forEach { b ->
                    val n = db.bells().insert(b.copy(id = 0, programId = p.id, originId = null))
                    val same = before.filter { it.hour == b.hour && it.minute == b.minute && it.name == b.name }
                    if (same.size == 1) PlayPos.copy(db, same[0], n) else PlayPos.copy(db, b, n, restart = true)
                }
            }
        }
        log(ctx, { src.dayName(day.day) + " · " + src.label }) { tr("Đã khôi phục ngày này theo lịch gốc", "Restored this day from the original program") }
        return true
    }

    /** Ghi Lịch sử cả hai thứ tiếng ([vn.chuongthien.app.both]): đổi ngôn ngữ app thì dòng này đổi theo. */
    private suspend fun log(ctx: Context, name: () -> String, what: () -> String) {
        val now = System.currentTimeMillis()
        AppDb.get(ctx).history().insert(HistoryEntry(bellName = vn.chuongthien.app.both(name), scheduledAt = now, status = "program", detail = vn.chuongthien.app.both(what), at = now))
    }
}
