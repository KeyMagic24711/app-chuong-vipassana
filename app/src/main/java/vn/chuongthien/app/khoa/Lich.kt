package vn.chuongthien.app.khoa

/** Sửa một ngày trong lịch, dùng chung cho màn của người dùng và màn soạn khóa của app chủ. Mọi hàm trả về danh sách đã xếp theo giờ. */
object Lich {
    const val LAST = 23 * 60 + 55
    private const val NOON = 12 * 60
    fun minutes(ms: Long): Int = ((ms + 59_999) / 60_000).toInt()

    /** Dời cả ngày đi [n] phút. */
    fun shift(l: List<Muc>, n: Int): List<Muc> = l.map { it.copy(t = (it.t + n).coerceIn(0, LAST)) }.sortedBy { it.t }

    /** Số phút dòng [i] chồng lên dòng trước (bài đang tắt không tính). */
    fun overlap(l: List<Muc>, i: Int, ms: (String) -> Long): Int {
        if (l[i].off) return 0
        val p = l.take(i).lastOrNull { !it.off } ?: return 0
        return (p.t + minutes(ms(p.b)) - l[i].t).coerceAtLeast(0)
    }

    /** Dòng đầu tiên bị chồng của ngày; −1 là không có. */
    fun bad(l: List<Muc>, ms: (String) -> Long): Int = l.indices.firstOrNull { overlap(l, it, ms) > 0 } ?: -1

    /** Bài mới gợi ý: sau bài cuối 10 phút. */
    fun suggest(l: List<Muc>, b: String, ms: (String) -> Long): Muc {
        val z = l.lastOrNull()
        return Muc(if (z == null) 9 * 60 else (z.t + minutes(ms(z.b)) + 10).coerceAtMost(LAST), b)
    }

    /** Giờ bài đầu của thời khóa biểu (ngày đầu có bài). */
    fun first(l: List<List<Muc>>): Int? = l.firstOrNull { it.isNotEmpty() }?.minOf { it.t }

    /** Thời khóa biểu mới chép từ [l] với bài đầu lúc [at]: bài buổi sáng dời theo, bài từ 12:00 trở đi giữ nguyên. */
    fun startAt(l: List<List<Muc>>, at: Int): List<List<Muc>> {
        val f = first(l) ?: return l
        val n = at - f
        return l.map { d -> d.map { if (it.t < NOON || f >= NOON) it.copy(t = (it.t + n).coerceIn(0, LAST)) else it }.sortedBy { it.t } }
    }
}
