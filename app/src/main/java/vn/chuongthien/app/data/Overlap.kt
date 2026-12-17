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

    /** Hai chuông trùng giờ phát thật (cùng giây bắt đầu cũng tính: máy chỉ cho một chuông kêu, chuông sau cắt chuông trước). */
    fun overlaps(a: Span, b: Span): Boolean = a.start == b.start || (a.start < b.end && b.start < a.end)

    /** Chuông trùng giờ trong ngày: id chuông → các chuông kia (theo giờ bắt đầu thật). */
    fun pairs(bells: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): Map<Long, Pair<Span, List<Span>>> {
        val spans = bells.filter { it.enabled }.map { span(it, durMs, day, conservative) }
        val out = HashMap<Long, Pair<Span, List<Span>>>()
        for (a in spans) {
            val others = spans.filter { it.bell.id != a.bell.id && overlaps(a, it) }.sortedWith(compareBy<Span> { it.start }.thenBy { it.bell.id })
            if (others.isNotEmpty()) out[a.bell.id] = a to others
        }
        return out
    }

    /** Lời dấu ⚠ (màn chương trình, Hôm nay) của mọi chuông trùng giờ: id chuông → mỗi chuông kia một dòng. */
    fun marks(bells: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): Map<Long, List<String>> =
        pairs(bells, durMs, day, conservative).mapValues { (_, p) -> p.second.map { markLine(p.first, it) } }

    /** Hộp khi bấm Lưu: chuông đang sửa [draft] trùng giờ với chuông nào thì mỗi chuông một dòng. Rỗng là không trùng. */
    fun forDraft(draft: Bell, others: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): List<String> {
        if (!draft.enabled) return emptyList()
        val d = span(draft, durMs, day, conservative)
        return others.filter { it.enabled && it.id != draft.id }.map { span(it, durMs, day, conservative) }
            .filter { overlaps(d, it) }.sortedWith(compareBy<Span> { it.start }.thenBy { it.bell.id })
            .map { saveLine(d, it) }
    }

    fun hm(ms: Long): String {
        val m = Math.floorMod(ms / 60_000, 24L * 60)
        return "%02d:%02d".format(m / 60, m % 60)
    }

    /** "04:55–05:10"; bài dưới 1 phút thì chỉ giờ bắt đầu: "05:00". */
    fun range(s: Span): String = if (s.end - s.start < 60_000) hm(s.start) else hm(s.start) + "–" + hm(s.end)

    /** "Phát 04:55–05:10, trùng với Thiền sáng (05:00) — chuông phát sau sẽ tự ngắt chuông trước." */
    fun markLine(s: Span, other: Span): String = tr(
        "Phát %s, trùng với %s (%s) — chuông phát sau sẽ tự ngắt chuông trước.",
        "Plays %s, overlaps %s (%s) — the bell that plays later will cut off the earlier one.",
    ).format(range(s), other.bell.name, range(other))

    /** "Chuông này phát 04:55–05:10, trùng lịch với Thiền sáng (05:00). Khi hai chuông đè lên nhau, chuông phát sau sẽ tự ngắt chuông trước." */
    fun saveLine(s: Span, other: Span): String = tr(
        "Chuông này phát %s, trùng lịch với %s (%s). Khi hai chuông đè lên nhau, chuông phát sau sẽ tự ngắt chuông trước.",
        "This bell plays %s and overlaps %s (%s). When two bells overlap, the bell that plays later will cut off the earlier one.",
    ).format(range(s), other.bell.name, range(other))
}
