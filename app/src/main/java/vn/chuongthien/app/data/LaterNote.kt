package vn.chuongthien.app.data

import android.content.Context
import org.json.JSONObject
import vn.chuongthien.app.tr
import java.time.LocalDate

/**
 * Mục AM (1.6b): dòng "Từ mai: 04:25" dưới tên chuông đã kêu mà vừa đổi cho các ngày sau. Chỉ ghi trên máy, hết ngày thì bỏ.
 * Khóa của mỗi dòng là giờ và tên chuông, vì mã chuông đổi khi hôm nay có bản riêng.
 */
object LaterNote {
    private fun key(b: Bell) = "${b.minuteOfDay}|${b.name}"

    private fun read(ctx: Context, day: LocalDate): JSONObject =
        runCatching { JSONObject(Prefs(ctx).laterNote) }.getOrNull()?.takeIf { it.optLong("d") == day.toEpochDay() } ?: JSONObject().put("d", day.toEpochDay())

    /** [min]: giờ mới, -1 là đã xóa. [on]: ngày bắt đầu đổi; [all]: mọi ngày sau hay chỉ ngày đó. */
    fun put(ctx: Context, day: LocalDate, b: Bell, min: Int, on: LocalDate, all: Boolean) {
        val o = read(ctx, day)
        o.put(key(b), JSONObject().put("m", min).put("n", on.toEpochDay()).put("a", all))
        Prefs(ctx).laterNote = o.toString()
    }

    fun of(ctx: Context, day: LocalDate, b: Bell): String? {
        val o = read(ctx, day).optJSONObject(key(b)) ?: return null
        val on = LocalDate.ofEpochDay(o.getLong("n"))
        val next = on == day.plusDays(1)
        val all = o.getBoolean("a")
        val whenText = when {
            next && all -> tr("Từ mai", "From tomorrow")
            next -> tr("Ngày mai", "Tomorrow")
            all -> tr("Từ %s", "From %s").format(vn.chuongthien.app.Lang.dm(on))
            else -> vn.chuongthien.app.Lang.dm(on)
        }
        val m = o.getInt("m")
        return "$whenText: " + if (m < 0) tr("đã xóa", "deleted") else Courses.hhmm(m)
    }
}
