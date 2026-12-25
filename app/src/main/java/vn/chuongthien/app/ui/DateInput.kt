package vn.chuongthien.app.ui

import vn.chuongthien.app.tr
import java.time.DateTimeException
import java.time.LocalDate

/** Ô gõ ngày nhập khóa (mục Q, bản 1.6b): bắt buộc đủ năm, app không tự đoán năm. */
object DateInput {
    sealed interface Result
    data class Ok(val day: LocalDate) : Result
    /** Đã có ngày, tháng, còn thiếu năm. */
    data class NoYear(val d: Int, val m: Int) : Result
    /** Chưa gõ đủ ngày, tháng. */
    data object Partial : Result
    /** Ngày không có thật, hoặc có chữ lạ. */
    data object Bad : Result

    /** Nhận 06012027, 060127, 6/1/2027, 6-1-27. Gõ dở 06/01/20 tính là thiếu năm. */
    fun parse(text: String): Result {
        val t = text.trim()
        if (t.any { !it.isDigit() && it !in "/-. " }) return Bad
        val seg = t.split('/', '-', '.', ' ').filter { it.isNotEmpty() }
        if (seg.isEmpty()) return Partial
        val (d, m, y) = when {
            seg.size == 1 -> Triple(t.filter { it.isDigit() }.take(2), t.filter { it.isDigit() }.drop(2).take(2), t.filter { it.isDigit() }.drop(4))
            seg.size > 3 -> return Bad
            else -> Triple(seg[0], seg.getOrElse(1) { "" }, seg.getOrElse(2) { "" })
        }
        if (d.isEmpty() || m.isEmpty()) return Partial
        if (d.length > 2 || m.length > 2 || y.length > 4) return Bad
        val dd = d.toInt()
        val mm = m.toInt()
        // Năm nhuận bất kỳ: chỉ xem ngày, tháng có thật không.
        if (real(2028, mm, dd) == null) return if (mm == 0 || dd == 0) Partial else Bad
        val yy = when {
            y.length == 4 -> y.toInt()
            y.length == 2 && y != "20" -> 2000 + y.toInt()
            else -> return NoYear(dd, mm)
        }
        if (yy !in 2000..2199) return Bad
        return real(yy, mm, dd)?.let { Ok(it) } ?: Bad
    }

    private fun real(y: Int, m: Int, d: Int): LocalDate? = try { LocalDate.of(y, m, d) } catch (_: DateTimeException) { null }

    /** Gõ số liền thì tự thêm dấu gạch: 0601 → 06/01, 06012027 → 06/01/2027. Đang xóa bớt, hoặc tự gõ dấu gạch, thì để nguyên. */
    fun format(old: String, new: String): String {
        if (new.length <= old.length) return new
        val seg = new.split('/')
        if (new.any { !it.isDigit() && it != '/' }) return new
        if (seg.size > 1 && seg.dropLast(1).any { it.length != 2 }) return new
        val n = new.filter { it.isDigit() }.take(8)
        if (new.endsWith("/") && n.length in listOf(2, 4)) return new
        return listOf(n.take(2), n.drop(2).take(2), n.drop(4)).filter { it.isNotEmpty() }.joinToString("/")
    }

    /** Câu nhắc khi chưa dùng được; null là đã đúng. */
    fun message(r: Result): String? = when (r) {
        is Ok -> null
        is NoYear -> tr("Gõ thêm năm, ví dụ %02d/%02d/%d.", "Add the year, e.g. %02d/%02d/%d.").format(r.d, r.m, LocalDate.now().year + 1)
        Partial -> tr("Gõ ngày, tháng, năm, ví dụ 06/01/%d.", "Type day, month, year, e.g. 06/01/%d.").format(LocalDate.now().year + 1)
        Bad -> tr("Không có ngày này. Gõ lại, ví dụ 06/01/%d.", "This date does not exist. Try again, e.g. 06/01/%d.").format(LocalDate.now().year + 1)
    }
}
