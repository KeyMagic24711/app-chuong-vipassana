package vn.chuongthien.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Kiểu giờ của app (bản 1.6b, mục BB): 24 giờ (mặc định) hay 12 giờ AM/PM. Chỉ đổi cách hiện; giờ lưu trong dữ liệu,
 * lịch sử và lệnh Bell Remote luôn là 24 giờ ([raw]).
 */
object Hours {
    var h12 by mutableStateOf(false)
        private set

    private val storing = ThreadLocal<Boolean>()

    fun load(ctx: Context) { h12 = vn.chuongthien.app.data.Prefs(ctx).hours12 }

    fun set(ctx: Context, on: Boolean) {
        vn.chuongthien.app.data.Prefs(ctx).hours12 = on
        h12 = on
    }

    /** Chạy [op] với giờ kiểu 24, dùng khi ghi chữ xuống dữ liệu. */
    fun <T> stored(op: () -> T): T {
        val old = storing.get()
        storing.set(true)
        try { return op() } finally { storing.set(old) }
    }

    private val on get() = h12 && storing.get() != true

    fun raw(h: Int, m: Int): String = "%02d:%02d".format(Locale.US, h, m)

    /** 14:30, hoặc 2:30 PM. */
    fun hm(h: Int, m: Int): String = if (!on) raw(h, m) else "%d:%02d %s".format(Locale.US, (h + 11) % 12 + 1, m, half(h))

    fun hm(min: Int): String = hm(min / 60 % 24, min % 60)

    fun half(h: Int) = if (h < 12) "AM" else "PM"

    private val TIME = Regex("(?<![\\d:])([01]?\\d|2[0-3]):([0-5]\\d)(?![\\d:])(?!\\s?[AP]M)")

    /** Giờ nằm trong một câu hay tên chuông ("Thiền chung 14:30") hiện theo kiểu giờ đang chọn. */
    fun text(s: String): String = if (!on) s else TIME.replace(s) { m -> hm(m.groupValues[1].toInt(), m.groupValues[2].toInt()) }

    /** Định dạng ngày giờ: phần HH:mm trong [pattern] theo kiểu giờ đang chọn. */
    fun format(pattern: String) = if (on) SimpleDateFormat(pattern.replace("HH:mm", "h:mm a"), Locale.US) else SimpleDateFormat(pattern, Locale.getDefault())
}
