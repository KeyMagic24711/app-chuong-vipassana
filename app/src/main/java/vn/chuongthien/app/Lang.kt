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
 * [mode]: "vi" hoặc "en". Android 13 trở lên: đồng bộ với mục
 * Ngôn ngữ của ứng dụng trong Cài đặt của máy (LocaleManager), đổi ở đâu cũng được.
 */
object Lang {
    const val VI = "vi"
    const val EN = "en"
    /** Giá trị cũ "Theo máy", chỉ còn để đọc cài đặt từ bản 1.1 trở về trước. */
    const val SYSTEM = "system"

    var en by mutableStateOf(false)
    var mode by mutableStateOf(VI)
        private set

    private fun systemIsVietnamese(ctx: Context): Boolean {
        val l = if (Build.VERSION.SDK_INT >= 33) ctx.getSystemService(LocaleManager::class.java).systemLocales
        else Resources.getSystem().configuration.locales
        return !l.isEmpty && l[0].language == VI
    }

    /** Lựa chọn cũ "Theo máy" (bản 1.1 trở về trước) đổi thành ngôn ngữ đang dùng của máy: Tiếng Việt nếu máy để tiếng Việt, còn lại English. */
    private fun fixed(ctx: Context, m: String): String = if (m == VI || m == EN) m else migrate(m, systemIsVietnamese(ctx))

    /** [m] cũ ("system" hoặc lạ) thành [VI] nếu máy để tiếng Việt, còn lại [EN]; [VI], [EN] giữ nguyên. */
    internal fun migrate(m: String, systemVietnamese: Boolean): String = when (m) {
        VI, EN -> m
        else -> if (systemVietnamese) VI else EN
    }

    fun load(ctx: Context) {
        Hours.load(ctx)
        val prefs = Prefs(ctx)
        if (Build.VERSION.SDK_INT >= 33) {
            val app = ctx.getSystemService(LocaleManager::class.java).applicationLocales
            when {
                // Đã đồng bộ: ngôn ngữ riêng của app trong Cài đặt máy là chuẩn.
                prefs.langSynced && !app.isEmpty -> prefs.lang = if (app[0].language == EN) EN else VI
                // Đã đồng bộ nhưng người dùng xóa ngôn ngữ riêng trong Cài đặt máy: theo ngôn ngữ máy, không đặt lại
                // (đặt lại ngôn ngữ làm màn hình vẽ lại và gọi load lần nữa, dễ thành vòng lặp).
                prefs.langSynced -> prefs.lang = fixed(ctx, Lang.SYSTEM)
                else -> { prefs.lang = fixed(ctx, prefs.lang); push(ctx, prefs.lang) }
            }
        } else prefs.lang = fixed(ctx, prefs.lang)
        mode = prefs.lang
        en = mode == EN
    }

    fun set(ctx: Context, newMode: String) {
        Prefs(ctx).lang = fixed(ctx, newMode)
        if (Build.VERSION.SDK_INT >= 33) push(ctx, Prefs(ctx).lang)
        load(ctx)
    }

    private fun push(ctx: Context, m: String) {
        if (Build.VERSION.SDK_INT < 33) return
        val lm = ctx.getSystemService(LocaleManager::class.java)
        val want = LocaleList.forLanguageTags(m)
        // Chỉ đặt khi khác: đặt ngôn ngữ làm Activity vẽ lại.
        if (lm.applicationLocales.isEmpty || lm.applicationLocales[0].language != want[0].language) lm.applicationLocales = want
        Prefs(ctx).langSynced = true
    }

    /** Chỉ hai lựa chọn, theo thứ tự [VI], [EN] (anh Việt bỏ "Theo máy" ở 1.1a). */
    val modes = listOf(VI, EN)
    fun modeName(m: String): String = if (m == EN) "English" else "Tiếng Việt"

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

/** Chữ theo ngôn ngữ đang chọn (hoặc ngôn ngữ [both] đang ép trên luồng này). */
fun tr(vi: String, en: String): String = if (forcedLang.get() ?: Lang.en) en else vi

private val forcedLang = ThreadLocal<Boolean?>()

private const val BOTH_START = '\u0002'
private const val BOTH_MID = '\u0003'
private const val BOTH_END = '\u0004'
private val BOTH_RE = Regex("\u0002([^\u0002\u0003\u0004]*)\u0003([^\u0002\u0003\u0004]*)\u0004")

/**
 * Chữ lưu vào Lịch sử chuông (lỗi anh báo 16/12): chạy [block] hai lần, tiếng Việt rồi tiếng Anh, giữ cả hai.
 * Lúc hiện, [shown] chọn theo ngôn ngữ app đang dùng, nên đổi ngôn ngữ thì cả dòng cũ cũng đổi theo.
 * [block] chỉ được tính chữ (không làm việc khác), vì nó chạy hai lần.
 */
fun both(block: () -> String): String {
    fun pick(en: Boolean): String {
        val old = forcedLang.get()
        forcedLang.set(en)
        try { return shown(Hours.stored(block), en) } finally { forcedLang.set(old) }
    }
    val vi = pick(false)
    val en = pick(true)
    return if (vi == en) vi else "$BOTH_START$vi$BOTH_MID$en$BOTH_END"
}

/** Chữ đã lưu bằng [both]: lấy phần đúng ngôn ngữ [en]. Chữ thường (dòng cũ, tên chuông) giữ nguyên. */
fun shown(s: String, en: Boolean = Lang.en): String =
    if (BOTH_START !in s) s else BOTH_RE.replace(s) { if (en) it.groupValues[2] else it.groupValues[1] }
