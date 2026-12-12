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

    val endAligned get() = parts.firstOrNull()?.timing == Part.END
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

    /** Mục phát vào ngày [day]: qua 0h chỉ lên một mục nếu hôm trước chuông đã thật sự kêu. */
    fun itemOn(day: Long): Int {
        val n = items.size
        if (n == 0) return 0
        val i = idx.coerceIn(0, n - 1)
        return if (rotate && played in 0 until day) (i + 1) % n else i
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
    }

    /**
     * [conservative]: phần đổi theo ngày lấy mục dài nhất, để kiểm tra chồng giờ cho mọi ngày.
     * Hai phần chồng nhau thì phần sau phát ngay khi phần trước xong.
     */
    fun of(bell: Bell, ext: Ext?, durMs: (Long) -> Long, day: Long, conservative: Boolean = false): Result {
        val bellMs = (bell.hour * 3600L + bell.minute * 60L) * 1000L
        if (ext == null) return Result(listOf(Seg(bellMs, bell.ringtoneId, durMs(bell.ringtoneId), 0, 0)), null)
        val segs = mutableListOf<Seg>()
        var cur = bellMs
        var overlap: Int? = null
        ext.parts.forEachIndexed { pi, p ->
            if (p.items.isEmpty()) return@forEachIndexed
            val ids = if (conservative && p.rotate) p.items.maxByOrNull { item -> item.sumOf { durMs(it) } }!!
            else p.items[p.itemOn(day)]
            val total = ids.sumOf { durMs(it) }
            var start = if (pi == 0) {
                if (p.timing == Part.END) bellMs - total else bellMs
            } else when (p.timing) {
                Part.START -> p.sec * 1000L
                Part.END -> p.sec * 1000L - total
                else -> cur
            }
            if (pi == 0 && start < 0) start = 0
            if (pi > 0 && start < cur) {
                if (overlap == null) overlap = pi
                start = cur
            }
            var t = start
            ids.forEachIndexed { k, id ->
                val d = durMs(id)
                segs += Seg(t, id, d, pi, if (k == 0 && pi > 0) start - cur else 0)
                t += d
            }
            cur = t
        }
        if (segs.isEmpty()) return Result(listOf(Seg(bellMs, bell.ringtoneId, durMs(bell.ringtoneId), 0, 0)), null)
        return Result(segs, overlap)
    }

    fun clock(ms: Long, seconds: Boolean = true): String {
        val s = Math.floorMod(ms / 1000, 86400L)
        return if (seconds) "%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
        else "%02d:%02d".format(s / 3600, s / 60 % 60)
    }

    fun length(ms: Long): String {
        val s = (ms + 500) / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }
}
