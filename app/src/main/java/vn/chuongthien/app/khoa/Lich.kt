package vn.chuongthien.app.khoa

/** Sửa một ngày trong lịch, dùng chung cho màn của người dùng và màn soạn khóa của app chủ. Mọi hàm trả về danh sách đã xếp theo giờ. */
object Lich {
    /** Danh sách mới và chỗ đứng mới của dòng đang sửa. */
    data class Out(val list: List<Muc>, val at: Int)

    const val LAST = 23 * 60 + 55
    fun minutes(ms: Long): Int = ((ms + 59_999) / 60_000).toInt()

    private fun sorted(l: List<Muc>, i: Int): Out = l.withIndex().sortedBy { it.value.t }.let { s -> Out(s.map { it.value }, s.indexOfFirst { it.index == i }) }

    /** Dời dòng [i] đi [n] phút; [follow]: các dòng sau dời theo. */
    fun move(l: List<Muc>, i: Int, n: Int, follow: Boolean): Out =
        sorted(l.mapIndexed { j, x -> if (j == i || follow && j > i) x.copy(t = (x.t + n).coerceIn(0, LAST)) else x }, i)

    fun shift(l: List<Muc>, n: Int, from: Int = 0): List<Muc> = l.mapIndexed { j, x -> if (j >= from) x.copy(t = (x.t + n).coerceIn(0, LAST)) else x }.sortedBy { it.t }

    /** Số phút dòng [i] chồng lên dòng trước. */
    fun overlap(l: List<Muc>, i: Int, ms: (String) -> Long): Int = if (i <= 0) 0 else (l[i - 1].t + minutes(ms(l[i - 1].b)) - l[i].t).coerceAtLeast(0)

    /** Đẩy các dòng sau [from] ra vừa đủ để không chồng nhau. */
    fun fit(l: List<Muc>, from: Int = 0, ms: (String) -> Long): List<Muc> {
        val o = l.toMutableList()
        for (i in 1 until o.size) if (i > from) o[i] = o[i].copy(t = (o[i].t + overlap(o, i, ms)).coerceAtMost(LAST))
        return o
    }

    fun add(l: List<Muc>, b: String, ms: (String) -> Long): Out {
        val z = l.lastOrNull()
        return sorted(l + Muc(if (z == null) 9 * 60 else (z.t + minutes(ms(z.b)) + 10).coerceAtMost(LAST), b), l.size)
    }
}
