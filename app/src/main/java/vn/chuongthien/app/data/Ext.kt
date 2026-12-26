package vn.chuongthien.app.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Cài đặt mở rộng của một chuông (lưu dạng JSON trong Bell.parts).
 * Không có cài đặt mở rộng: chuông phát một nhạc chuông, bắt đầu đúng giờ chuông.
 */
data class Ext(val mode: Int, val parts: List<Part>) {
    companion object {
        /** Phát một Nhạc chuông (có thể chọn Kết thúc lúc) */
        const val ONE = 0
        /** Kết hợp nhạc chuông: nhiều phần phát theo thứ tự */
        const val COMBO = 1
        /** Nhạc chuông đổi theo ngày */
        const val ROTATE = 2

        fun parse(s: String?): Ext? {
            if (s.isNullOrBlank()) return null
            return try {
                val o = JSONObject(s)
                val arr = o.optJSONArray("parts") ?: JSONArray()
                val parts = (0 until arr.length()).map { Part.fromJson(arr.getJSONObject(it)) }
                if (parts.isEmpty()) null else Ext(o.optInt("mode", ONE), parts)
            } catch (e: Exception) {
                null
            }
        }
    }

    fun toJson(): String = JSONObject()
        .put("mode", mode)
        .put("parts", JSONArray().apply { parts.forEach { put(it.toJson()) } })
        .toString()

    /** Đổi mọi chỗ dùng nhạc [from] sang nhạc [to] (khi xóa nhạc chuông). */
    fun replaceRingtone(from: Long, to: Long) = copy(parts = parts.map { p ->
        p.copy(items = p.items.map { item -> item.map { if (it == from) to else it } })
    })

    fun uses(id: Long) = parts.any { p -> p.items.any { it.contains(id) } }

    /** Các phần đổi theo ngày đã lên mục của hôm [day] (gọi khi chuông thật sự kêu). */
    fun played(day: Long) = copy(parts = parts.map { if (it.rotate) it.played(day) else it })

}

data class Part(
    /** Các mục; mỗi mục là một hay nhiều nhạc chuông phát nối tiếp. Phần không đổi theo ngày chỉ có 1 mục. */
    val items: List<List<Long>>,
    val rotate: Boolean = false,
    /** Phần đầu: START hoặc END so với giờ chuông. Phần sau: AFTER, START hoặc END với giờ [sec]. */
    val timing: Int = START,
    /** Giây trong ngày, dùng khi timing là START hoặc END ở phần thứ hai trở đi */
    val sec: Int = 0,
    /** Mục đang dùng */
    val idx: Int = 0,
    /** Ngày (epochDay) chuông đã thật sự kêu với mục [idx]; -1 là chưa */
    val played: Long = -1,
    /** Bản 1.6b: chọn bài theo số ngày của khóa (Ngày 1 → mục 0, Ngày 2 → mục 1…), không dùng [PlayPos]. */
    val byDay: Boolean = false,
    /** Bản 1.6b: phần đang tạm tắt (vd tắt Doha nhưng vẫn giữ danh sách bài để bật lại). */
    val disabled: Boolean = false,
) {
    companion object {
        const val AFTER = 0
        const val START = 1
        const val END = 2

        fun fromJson(o: JSONObject): Part {
            val itemsArr = o.optJSONArray("items") ?: JSONArray()
            val items = (0 until itemsArr.length()).map { i ->
                val a = itemsArr.getJSONArray(i)
                (0 until a.length()).map { a.getLong(it) }
            }
            return Part(
                items = items,
                rotate = o.optBoolean("rotate", false),
                timing = o.optInt("timing", START),
                sec = o.optInt("sec", 0),
                idx = o.optInt("idx", 0),
                played = o.optLong("played", -1),
                byDay = o.optBoolean("byDay", false),
                disabled = o.optBoolean("disabled", false),
            )
        }
    }

    fun toJson(): JSONObject = JSONObject()
        .put("items", JSONArray().apply { items.forEach { item -> put(JSONArray().apply { item.forEach { put(it) } }) } })
        .put("rotate", rotate)
        .put("timing", timing)
        .put("sec", sec)
        .put("idx", idx)
        .put("played", played)
        .apply {
            if (byDay) put("byDay", true)
            if (disabled) put("disabled", true)
        }

    /** Mục phát vào ngày [day]: qua 0h chỉ lên một mục nếu hôm trước chuông đã thật sự kêu. */
    fun itemOn(day: Long): Int {
        val n = items.size
        if (n == 0) return 0
        val i = idx.coerceIn(0, n - 1)
        return if (rotate && played in 0 until day) (i + 1) % n else i
    }

    /** Mục phát khi biết số ngày khóa [courseDay] (1 = Ngày 1 → mục 0). */
    fun itemFor(day: Long, courseDay: Int? = null): Int {
        val n = items.size
        if (n == 0) return 0
        if (byDay && n > 1 && courseDay != null) return (courseDay - 1).coerceIn(0, n - 1)
        return itemOn(day)
    }

    fun played(day: Long) = copy(idx = itemOn(day), played = day)

    /** Chọn tay mục cho hôm nay; những ngày sau đi tiếp từ mục này. */
    fun choose(i: Int) = copy(idx = i, played = -1)
}

/** Lịch phát cụ thể của một chuông trong một ngày. Thời gian tính bằng mili giây từ 0h. */
object Timeline {
    data class Seg(val startMs: Long, val ringtoneId: Long, val durMs: Long, val part: Int, val waitBefore: Long)

    data class Result(val segs: List<Seg>, val overlapPart: Int?) {
        val startMs get() = segs.firstOrNull()?.startMs ?: 0L
        val endMs get() = segs.lastOrNull()?.let { it.startMs + it.durMs } ?: 0L
        /** Cả bộ như một file âm thanh (bản 1.2, việc 19). */
        fun whole() = Whole(segs.map { it.startMs - startMs }, segs.map { it.durMs }, main)
        /** Số bài thuộc nhạc chuông chính (phần đầu); các bài sau là bài phát thêm. */
        val main get() = segs.count { it.part == segs.first().part }
    }

    /**
     * Chuông kết hợp coi như một file: [rel] là chỗ bắt đầu từng bài tính từ đầu bộ, [dur] là độ dài từng bài (mili giây).
     * Tổng thời gian gồm cả các khoảng lặng giữa các phần. [main]: số bài đầu thuộc nhạc chuông chính.
     */
    data class Whole(val rel: List<Long>, val dur: List<Long>, val main: Int = rel.size) {
        val total: Long get() = if (rel.isEmpty()) 0L else rel.last() + dur.last()

        /** Tua tới [x]: phát bài [index] từ [offset]; rơi vào khoảng lặng thì [offset] = null, chờ [waitMs] rồi phát bài [index]. */
        data class Seek(val index: Int, val offset: Long?, val waitMs: Long)

        /** Chỗ tua tới; null khi [x] đã qua hết bộ. */
        fun seek(x: Long): Seek? {
            val t = x.coerceAtLeast(0)
            for (i in rel.indices) {
                if (t < rel[i]) return Seek(i, null, rel[i] - t)
                if (t < rel[i] + dur[i]) return Seek(i, t - rel[i], 0)
            }
            return null
        }

        /** Đang ở đâu trong cả bộ: đang phát bài [index] được [playedMs], hoặc ([playedMs] = null) còn [waitLeftMs] nữa mới tới bài [index]. */
        fun position(index: Int, playedMs: Long?, waitLeftMs: Long): Long {
            if (rel.isEmpty()) return 0
            val i = index.coerceIn(0, rel.lastIndex)
            if (playedMs != null) return rel[i] + playedMs.coerceIn(0, dur[i])
            val prevEnd = (if (i > 0) rel[i - 1] + dur[i - 1] else 0L).coerceAtMost(rel[i])
            return (rel[i] - waitLeftMs.coerceAtLeast(0)).coerceIn(prevEnd, rel[i])
        }
    }

    /**
     * [conservative]: phần đổi theo ngày / theo ngày khóa lấy mục dài nhất, để kiểm tra chồng giờ cho mọi ngày.
     * [courseDay]: số ngày của khóa (Ngày 1 → 1) cho phần `byDay = true`.
     * Hai phần chồng nhau thì phần sau phát ngay khi phần trước xong.
     */
    fun of(bell: Bell, ext: Ext?, durMs: (Long) -> Long, day: Long, conservative: Boolean = false, courseDay: Int? = null): Result {
        val bellMs = (bell.hour * 3600L + bell.minute * 60L) * 1000L
        if (ext == null) return Result(listOf(Seg(bellMs, bell.ringtoneId, durMs(bell.ringtoneId), 0, 0)), null)
        val segs = mutableListOf<Seg>()
        var cur = bellMs
        var overlap: Int? = null
        ext.parts.forEachIndexed { pi, p ->
            if (p.disabled || p.items.isEmpty()) return@forEachIndexed
            val ids = if (conservative && (p.rotate || p.byDay)) p.items.maxByOrNull { item -> item.sumOf { durMs(it) } }!!
            else p.items[p.itemFor(day, courseDay)]
            val total = ids.sumOf { durMs(it) }
            val firstActive = segs.isEmpty()
            var start = if (firstActive) {
                if (p.timing == Part.END) bellMs - total else bellMs
            } else when (p.timing) {
                Part.START -> p.sec * 1000L
                Part.END -> p.sec * 1000L - total
                else -> cur
            }
            if (firstActive && start < 0) start = 0
            if (!firstActive && start < cur) {
                if (overlap == null) overlap = pi
                start = cur
            }
            var t = start
            ids.forEachIndexed { k, id ->
                val d = durMs(id)
                segs += Seg(t, id, d, pi, if (k == 0 && !firstActive) start - cur else 0)
                t += d
            }
            cur = t
        }
        if (segs.isEmpty()) return Result(listOf(Seg(bellMs, bell.ringtoneId, durMs(bell.ringtoneId), 0, 0)), null)
        return Result(segs, overlap)
    }

    /** Tổng độ dài phần [p] (mili giây); phần đổi theo ngày: [conservative] lấy mục dài nhất, không thì mục của hôm [day]. */
    fun partMs(p: Part, durMs: (Long) -> Long, day: Long, conservative: Boolean = true, courseDay: Int? = null): Long {
        if (p.disabled || p.items.isEmpty()) return 0L
        val ids = if (conservative && (p.rotate || p.byDay)) p.items.maxByOrNull { item -> item.sumOf { durMs(it) } }!! else p.items[p.itemFor(day, courseDay)]
        return ids.sumOf { durMs(it) }
    }

    /**
     * Giờ sớm nhất (giây trong ngày, làm tròn lên phút) cho phần [pi] (từ phần thứ hai) với kiểu [timing] (START hoặc END)
     * để không chồng phần trước, ngày nào cũng vậy (phần đổi theo ngày lấy mục dài nhất). Góp ý anh khi soát thu7:
     * chọn "Phát lúc…"/"Kết thúc lúc…" thì app tự điền giờ này; người dùng chỉnh muộn hơn để thêm khoảng lặng.
     */
    fun earliestSec(bell: Bell, ext: Ext, durMs: (Long) -> Long, day: Long, pi: Int, timing: Int): Int {
        if (pi <= 0 || pi >= ext.parts.size) return 0
        val prev = of(bell, Ext(ext.mode, ext.parts.take(pi)), durMs, day, conservative = true)
        val need = prev.endMs + if (timing == Part.END) partMs(ext.parts[pi], durMs, day) else 0L
        return ((need + 59_999) / 60_000 * 60).coerceIn(0, 86_340).toInt()
    }

    /** Kết quả dời cả bộ chuông: giờ chuông mới và cài đặt mở rộng mới. */
    data class Shifted(val hour: Int, val minute: Int, val ext: Ext?)

    /**
     * Dời cả bộ chuông [deltaMin] phút (gõ ô giờ to ở màn sửa chuông, góp ý anh khi soát thu7): giờ chuông và giờ riêng
     * của các phần sau cùng dời một khoảng, khoảng lặng giữa các phần giữ nguyên; phần "Nối tiếp" tự theo.
     * Trả null nếu dời làm một giờ nào qua 0 giờ đêm (trước 00:00 hay từ 24:00 trở đi): không dời.
     */
    fun shift(bell: Bell, ext: Ext?, durMs: (Long) -> Long, day: Long, deltaMin: Int): Shifted? {
        val at = bell.hour * 60 + bell.minute + deltaMin
        if (at !in 0 until 24 * 60) return null
        val first = ext?.parts?.firstOrNull()
        if (first != null && first.timing == Part.END && at * 60_000L - partMs(first, durMs, day) < 0) return null
        val parts = ext?.parts?.mapIndexed { pi, p ->
            if (pi == 0 || p.timing == Part.AFTER) p
            else {
                val sec = p.sec + deltaMin * 60
                if (sec !in 0 until 86_400) return null
                p.copy(sec = sec)
            }
        }
        return Shifted(at / 60, at % 60, ext?.copy(parts = parts!!))
    }

    fun clock(ms: Long, seconds: Boolean = true): String {
        val s = Math.floorMod(ms / 1000, 86400L)
        return if (seconds) "%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
        else vn.chuongthien.app.Hours.hm((s / 60).toInt())
    }

    fun length(ms: Long): String {
        val s = (ms + 500) / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }
}
