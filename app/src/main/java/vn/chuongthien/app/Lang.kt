package vn.chuongthien.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import vn.chuongthien.app.data.Prefs
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hai ngôn ngữ Tiếng Việt / English (Lucas chốt 13/12/2026). Chữ viết thẳng trong mã bằng [tr],
 * đổi ngôn ngữ là giao diện vẽ lại ngay vì [en] là state của Compose.
 */
object Lang {
    var en by mutableStateOf(false)

    fun load(ctx: Context) {
        en = Prefs(ctx).lang == "en"
    }

    fun set(ctx: Context, english: Boolean) {
        Prefs(ctx).lang = if (english) "en" else "vi"
        en = english
    }

    val locale: Locale get() = if (en) Locale.ENGLISH else Locale("vi")

    fun weekday(d: LocalDate): String = if (en) d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
    else when (d.dayOfWeek.value) {
        1 -> "Thứ Hai"; 2 -> "Thứ Ba"; 3 -> "Thứ Tư"; 4 -> "Thứ Năm"; 5 -> "Thứ Sáu"; 6 -> "Thứ Bảy"; else -> "Chủ Nhật"
    }

    private val dmVi = DateTimeFormatter.ofPattern("dd/MM")
    private val dmyVi = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val dmEn = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val dmyEn = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

    /** 13/12 hoặc Dec 13 */
    fun dm(d: LocalDate): String = d.format(if (en) dmEn else dmVi)
    /** 13/12/2026 hoặc Dec 13, 2026 */
    fun dmy(d: LocalDate): String = d.format(if (en) dmyEn else dmyVi)
    /** Chủ Nhật 13/12/2026 hoặc Sunday, Dec 13, 2026 */
    fun longDate(d: LocalDate): String = if (en) "${weekday(d)}, ${dmy(d)}" else "${weekday(d)} ${dmy(d)}"
    /** Chủ Nhật 13/12 hoặc Sunday, Dec 13 */
    fun shortDate(d: LocalDate): String = if (en) "${weekday(d)}, ${dm(d)}" else "${weekday(d)} ${dm(d)}"

    /** "Ngày 3" / "Day 3" */
    fun dayName(n: Int): String = if (en) "Day $n" else "Ngày $n"

    /** Khoảng thời gian: "1 giờ 14 phút" / "1 h 14 min" */
    fun duration(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            en && h > 0 && m > 0 -> "$h h $m min"
            en && h > 0 -> "$h h"
            en -> "$m min"
            h > 0 && m > 0 -> "$h giờ $m phút"
            h > 0 -> "$h giờ"
            else -> "$m phút"
        }
    }

    /** Thời lượng nhạc: 0:12, 1:01, 44:50, 1:02:03 */
    fun clock(ms: Long): String {
        val s = ms / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }
}

/** Chữ theo ngôn ngữ đang chọn. */
fun tr(vi: String, en: String): String = if (Lang.en) en else vi
