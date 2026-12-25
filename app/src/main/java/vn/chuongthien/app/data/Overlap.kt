package vn.chuongthien.app.data

import vn.chuongthien.app.tr

/**
 * Chuông đè giờ (rà soát 17/12/2026, mục 7 bổ sung, anh chốt; mockup `ban-giao/mockup-v1.3/canh-bao-chuong-de-gio.html`).
 * Giờ phát thật của một chuông tính cả "Kết thúc lúc" và độ dài bài ([Timeline]). Hai chuông cùng ngày có giờ phát thật
 * trùng nhau thì chuông đến sau cắt chuông trước (cách 1, giữ nguyên). App chỉ cảnh báo, không cấm.
 * Chỉ xét chuông đang bật. Lời ghi dùng chung cho chuông bị cắt và chuông cắt (anh chốt 17/12): mỗi chuông kia một dòng.
 */
object Overlap {
    /** Giờ phát thật trong ngày (mili giây tính từ 0 giờ). */
    data class Span(val bell: Bell, val start: Long, val end: Long)

    fun span(b: Bell, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): Span {
        val r = Timeline.of(b, Ext.parse(b.parts), durMs, day, conservative)
        return Span(b, r.startMs, maxOf(r.endMs, r.startMs))
    }

    const val DAY_MS = 86_400_000L

    /**
     * Mục 9 (bản 1.3.1): chuông của ngày trước và ngày sau, để kiểm chồng giờ khi nhạc chạy qua 0:00 (chuông khuya kêu chưa
     * hết thì chuông sáng hôm sau đã tới). Chuông ngày kia chỉ dùng để so, không có dấu ⚠ riêng ở màn này.
     */
    data class Around(val prev: List<Bell> = emptyList(), val next: List<Bell> = emptyList()) {
        val isEmpty get() = prev.isEmpty() && next.isEmpty()
    }

    /** Chuông ngày kia dời về trục giờ của ngày đang xem (ngày trước lùi 24 giờ, ngày sau tiến 24 giờ); tên ghi kèm ngày nào. */
    private fun aroundSpans(a: Around, durMs: (Long) -> Long, day: Long, conservative: Boolean): List<Span> {
        fun moved(l: List<Bell>, dd: Int, suffix: String) = l.filter { it.enabled }.map { b ->
            val s = span(b, durMs, day + dd, conservative)
            Span(b.copy(name = b.editName + suffix), s.start + dd * DAY_MS, s.end + dd * DAY_MS)
        }
        return moved(a.prev, -1, tr(" (hôm trước)", " (day before)")) + moved(a.next, 1, tr(" (hôm sau)", " (next day)"))
    }

    /** Ngày trước và ngày sau của ngày [day] trong chương trình [p]: khóa thiền dừng ở hai đầu; chương trình khác chạy vòng. */
    suspend fun around(db: AppDb, p: Program, day: Int): Around {
        fun at(i: Int): Int? = when {
            i in 0 until p.dayCount -> i
            p.isCourse -> null
            else -> Math.floorMod(i, p.dayCount)
        }
        val prev = at(day - 1)?.let { db.bells().day(p.id, it) }.orEmpty()
        val next = at(day + 1)?.let { db.bells().day(p.id, it) }.orEmpty()
        return Around(PlayPos.withPos(db, prev), PlayPos.withPos(db, next))
    }

    /** Ngày lịch trước và sau [date] theo chương trình chạy từng ngày (Hôm nay, sửa chuông mở từ Hôm nay). */
    suspend fun around(ctx: android.content.Context, date: java.time.LocalDate): Around =
        Around(Plan.allBellsOn(ctx, date.minusDays(1)).map { it.first }, Plan.allBellsOn(ctx, date.plusDays(1)).map { it.first })

    /** Hai chuông trùng giờ phát thật (cùng giây bắt đầu cũng tính: máy chỉ cho một chuông kêu, chuông sau cắt chuông trước). */
    fun overlaps(a: Span, b: Span): Boolean = a.start == b.start || (a.start < b.end && b.start < a.end)

    /** Chuông trùng giờ trong ngày: id chuông → các chuông kia (theo giờ bắt đầu thật). */
    fun pairs(bells: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false, around: Around = Around()): Map<Long, Pair<Span, List<Span>>> {
        val spans = bells.filter { it.enabled }.map { span(it, durMs, day, conservative) }
        val near = aroundSpans(around, durMs, day, conservative)
        val out = HashMap<Long, Pair<Span, List<Span>>>()
        for (a in spans) {
            val others = (spans.filter { it.bell.id != a.bell.id && overlaps(a, it) } + near.filter { overlaps(a, it) })
                .sortedWith(compareBy<Span> { it.start }.thenBy { it.bell.id })
            if (others.isNotEmpty()) out[a.bell.id] = a to others
        }
        return out
    }

    /** Lời dấu ⚠ (màn chương trình, Hôm nay) của mọi chuông trùng giờ: id chuông → mỗi chuông kia một dòng. */
    fun marks(bells: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false, around: Around = Around()): Map<Long, List<String>> =
        pairs(bells, durMs, day, conservative, around).mapValues { (_, p) -> p.second.map { markLine(p.first, it) } }

    /** Hộp khi bấm Lưu: chuông đang sửa [draft] trùng giờ với chuông nào thì mỗi chuông một dòng. Rỗng là không trùng. */
    fun forDraft(draft: Bell, others: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false, around: Around = Around()): List<String> {
        if (!draft.enabled) return emptyList()
        val d = span(draft, durMs, day, conservative)
        // Chuông đang sửa nằm trong chương trình chạy vòng một ngày thì ngày kia chính là ngày này: bỏ chính nó.
        val near = aroundSpans(Around(around.prev.filter { it.id != draft.id }, around.next.filter { it.id != draft.id }), durMs, day, conservative)
        return (others.filter { it.enabled && it.id != draft.id }.map { span(it, durMs, day, conservative) } + near)
            .filter { overlaps(d, it) }.sortedWith(compareBy<Span> { it.start }.thenBy { it.bell.id })
            .map { saveLine(d, it) }
    }

    fun hm(ms: Long): String {
        val m = Math.floorMod(ms / 60_000, 24L * 60)
        return vn.chuongthien.app.Hours.hm(m.toInt())
    }

    /** "04:55–05:10"; bài dưới 1 phút thì chỉ giờ bắt đầu: "05:00". */
    fun range(s: Span): String = if (s.end - s.start < 60_000) hm(s.start) else hm(s.start) + "–" + hm(s.end)

    /** "Phát 04:55–05:10, trùng với Thiền sáng (05:00) — chuông phát sau sẽ tự ngắt chuông trước." */
    fun markLine(s: Span, other: Span): String = tr(
        "Phát %s, trùng với %s (%s) — chuông phát sau sẽ tự ngắt chuông trước.",
        "Plays %s, overlaps %s (%s) — the bell that plays later will cut off the earlier one.",
    ).format(range(s), other.bell.shownName, range(other))

    /** "Chuông này phát 04:55–05:10, trùng giờ với Thiền sáng (05:00). Khi hai chuông trùng giờ, chuông phát sau sẽ tự ngắt chuông trước." */
    fun saveLine(s: Span, other: Span): String = tr(
        "Chuông này phát %s, trùng giờ với %s (%s). Khi hai chuông trùng giờ, chuông phát sau sẽ tự ngắt chuông trước.",
        "This bell plays %s and overlaps %s (%s). When two bells overlap, the bell that plays later will cut off the earlier one.",
    ).format(range(s), other.bell.shownName, range(other))
}
