package vn.chuongthien.app.data

import vn.chuongthien.app.tr

/**
 * Chuông đè giờ (rà soát 17/12/2026, mục 7 bổ sung, anh chốt; mockup `ban-giao/mockup-v1.3/canh-bao-chuong-de-gio.html`).
 * Giờ phát thật của một chuông tính cả "Kết thúc lúc" và độ dài bài ([Timeline]). Chuông đang phát mà tới giờ bắt đầu thật của
 * chuông khác cùng ngày thì bị chuông đó cắt (cách 1, giữ nguyên). App chỉ cảnh báo, không cấm.
 * Chỉ xét chuông đang bật. Hai chuông bắt đầu trùng giây: chuông id nhỏ kêu trước và bị chuông kia cắt ngay (như [vn.chuongthien.app.alarm.Scheduler]).
 */
object Overlap {
    /** Giờ phát thật trong ngày (mili giây tính từ 0 giờ). */
    data class Span(val bell: Bell, val start: Long, val end: Long)

    /** [span] bị chuông [by] (bắt đầu thật lúc [cutAt]) cắt. */
    data class Hit(val span: Span, val by: Bell, val cutAt: Long)

    fun span(b: Bell, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): Span {
        val r = Timeline.of(b, Ext.parse(b.parts), durMs, day, conservative)
        return Span(b, r.startMs, maxOf(r.endMs, r.startMs))
    }

    /** Chuông [a] có bị [b] cắt không: [b] bắt đầu khi [a] đang phát (hoặc cùng giây mà [a] kêu trước). */
    fun cuts(a: Span, b: Span): Boolean {
        if (a.bell.id == b.bell.id && a.bell.id != 0L) return false
        if (a.end <= a.start) return false
        return (b.start > a.start && b.start < a.end) || (b.start == a.start && b.bell.id > a.bell.id)
    }

    /** Chuông bị cắt trong ngày: id chuông → lần cắt đầu tiên. */
    fun hits(bells: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): Map<Long, Hit> {
        val spans = bells.filter { it.enabled }.map { span(it, durMs, day, conservative) }
        val out = HashMap<Long, Hit>()
        for (a in spans) {
            spans.filter { cuts(a, it) }.minWithOrNull(compareBy<Span> { it.start }.thenBy { it.bell.id })
                ?.let { out[a.bell.id] = Hit(a, it.bell, it.start) }
        }
        return out
    }

    /** Chuông đang sửa [draft] (trước khi lưu) đè lên chuông khác, hoặc bị chuông khác đè lên. Rỗng là không đè. */
    fun forDraft(draft: Bell, others: List<Bell>, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): List<String> {
        if (!draft.enabled) return emptyList()
        val d = span(draft, durMs, day, conservative)
        val o = others.filter { it.enabled && it.id != draft.id }.map { span(it, durMs, day, conservative) }
        val out = mutableListOf<String>()
        // Chuông này bị cắt (kể chuông đầu tiên cắt nó). Cùng giây: chuông id nhỏ kêu trước rồi bị cắt; chuông mới (chưa có id)
        // lưu xong sẽ có id lớn nhất nên kêu sau và cắt chuông kia.
        o.filter { (it.start > d.start && it.start < d.end) || (it.start == d.start && d.end > d.start && draft.id != 0L && it.bell.id > draft.id) }
            .minWithOrNull(compareBy<Span> { it.start }.thenBy { it.bell.id })
            ?.let { out += text(Hit(d, it.bell, it.start)) }
        // Chuông này cắt chuông khác.
        o.filter { (d.start > it.start && d.start < it.end) || (d.start == it.start && it.end > it.start && (draft.id == 0L || draft.id > it.bell.id)) }
            .sortedBy { it.start }
            .forEach { out += cutsOther(it, d.start) }
        return out
    }

    fun hm(ms: Long): String {
        val m = Math.floorMod(ms / 60_000, 24L * 60)
        return "%02d:%02d".format(m / 60, m % 60)
    }

    private fun label(b: Bell) = "%02d:%02d %s".format(b.hour, b.minute, b.name)

    /** "Chuông này phát 04:55–05:10, đè lên chuông 05:00 Thiền sáng. Đến 05:00 chuông này sẽ bị cắt." */
    fun text(h: Hit): String = tr(
        "Chuông này phát %s–%s, đè lên chuông %s. Đến %s chuông này sẽ bị cắt.",
        "This bell plays %s–%s and runs into the %s bell. At %s this bell will be cut off.",
    ).format(hm(h.span.start), hm(h.span.end), label(h.by), hm(h.cutAt))

    /** "Chuông 04:50 Tụng kinh phát 04:50–05:10, bị chuông này đè lên. Đến 04:55 chuông 04:50 Tụng kinh sẽ bị cắt." */
    fun cutsOther(s: Span, at: Long): String = tr(
        "Chuông %s phát %s–%s, bị chuông này đè lên. Đến %s chuông %s sẽ bị cắt.",
        "The %s bell plays %s–%s and this bell runs into it. At %s the %s bell will be cut off.",
    ).format(label(s.bell), hm(s.start), hm(s.end), hm(at), label(s.bell))
}
