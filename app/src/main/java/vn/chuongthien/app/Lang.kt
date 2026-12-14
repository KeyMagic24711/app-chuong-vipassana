package vn.chuongthien.app

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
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
 * [mode]: "vi", "en" hoặc "system" (theo ngôn ngữ của máy). Android 13 trở lên: đồng bộ với mục
 * Ngôn ngữ của ứng dụng trong Cài đặt của máy (LocaleManager), đổi ở đâu cũng được.
 */
object Lang {
    const val VI = "vi"
    const val EN = "en"
    const val SYSTEM = "system"

    var en by mutableStateOf(false)
    var mode by mutableStateOf(VI)
        private set

    private fun systemIsVietnamese(ctx: Context): Boolean {
        val l = if (Build.VERSION.SDK_INT >= 33) ctx.getSystemService(LocaleManager::class.java).systemLocales
        else Resources.getSystem().configuration.locales
        return !l.isEmpty && l[0].language == VI
    }

    fun load(ctx: Context) {
        val prefs = Prefs(ctx)
        if (Build.VERSION.SDK_INT >= 33) {
            val app = ctx.getSystemService(LocaleManager::class.java).applicationLocales
            if (prefs.langSynced) {
                prefs.lang = if (app.isEmpty) SYSTEM else if (app[0].language == EN) EN else VI
            } else push(ctx, prefs.lang)
        }
        mode = prefs.lang
        en = when (mode) { EN -> true; SYSTEM -> !systemIsVietnamese(ctx); else -> false }
    }

    fun set(ctx: Context, newMode: String) {
        Prefs(ctx).lang = newMode
        if (Build.VERSION.SDK_INT >= 33) push(ctx, newMode)
        load(ctx)
    }

    private fun push(ctx: Context, m: String) {
        if (Build.VERSION.SDK_INT < 33) return
        ctx.getSystemService(LocaleManager::class.java).applicationLocales =
            if (m == SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(m)
        Prefs(ctx).langSynced = true
    }

    /** Tên của các lựa chọn, theo thứ tự [VI], [EN], [SYSTEM]. */
    val modes = listOf(VI, EN, SYSTEM)
    fun modeName(m: String): String = when (m) { VI -> "Tiếng Việt"; EN -> "English"; else -> tr("Theo máy", "System") }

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
    /** Ngày kiểu số, giống nhau ở hai ngôn ngữ: 13/12 */
    fun dmNum(d: LocalDate): String = d.format(dmVi)
    /** 13/12/2026 */
    fun dmyNum(d: LocalDate): String = d.format(dmyVi)
    /** T2…T7, CN hoặc Mon…Sun */
    fun weekdayShort(d: LocalDate): String = if (en) d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)
    else if (d.dayOfWeek.value == 7) "CN" else "T" + (d.dayOfWeek.value + 1)
    /** CN 13/12/2026 hoặc Sun 13/12/2026 */
    fun shortWeekDate(d: LocalDate): String = weekdayShort(d) + " " + dmyNum(d)
    /** Thứ Bảy 12/12/2026 hoặc Saturday 12/12/2026 */
    fun longWeekDate(d: LocalDate): String = weekday(d) + " " + dmyNum(d)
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
