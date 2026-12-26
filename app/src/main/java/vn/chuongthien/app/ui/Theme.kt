package vn.chuongthien.app.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import vn.chuongthien.app.R
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Một bảng màu (bản 1.6: hai bộ Cổ điển và Hiện đại, mỗi bộ có sáng và tối; mã màu theo ban-giao/KE-HOACH-v1.6.md mục 7).
 * [chip], [onChip]: nền nhấn nhẹ và chữ trên đó; [next], [onNext]: hàng chuông kế tiếp; [fab], [onFab]: nút tròn +.
 */
data class Pal(
    val dark: Boolean,
    /** Bộ Hiện đại: nền chuông kế tiếp, Màn trực và màn chuông kêu đổi theo giờ trong ngày ([Sky]); khối không có viền. */
    val modern: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val line2: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val title: Color,
    val primary: Color,
    val onPrimary: Color,
    val chip: Color,
    val onChip: Color,
    val gold: Color,
    val fab: Color,
    val onFab: Color,
    val danger: Color,
    val dangerBg: Color,
    val ok: Color,
    val okBg: Color,
    val swOff: Color,
    val next: Color,
    val onNext: Color,
    /** Nền của lựa chọn đang chọn trong thanh chọn một ([Segmented]). */
    val segOn: Color,
    /** Bộ Hiện đại: hàng chuông kế tiếp có màu trời đậm. */
    val sky: Boolean = modern,
    /** Bộ Bầu trời; [minute] là phút trong ngày mà bảng màu này được tính. */
    val soft: Boolean = false,
    val minute: Int = 0,
    /** Nền công tắc đang bật. */
    val tog: Color = primary,
    /** Màu thanh trạng thái (máy trước Android 15): bộ Bầu trời là màu trên cùng của nền trời. */
    val bar: Color = bg,
) {
    val tab get() = surface2
    /** Nền viên thuốc của thanh dưới (Mẫu 12.3), mục đang mở tô [chip]. */
    /** Nền của từng màn: bộ Bầu trời để trong suốt cho thấy nền trời vẽ chung. */
    val page get() = if (soft) Color.Transparent else bg
    val nav get() = if (dark) (if (soft) surface else if (modern) Color(0xFF1E1E24) else Color(0xFF262626)) else Color(0xFFFFFFFF)
    val card get() = surface
    val accent get() = primary
    val dangerLine get() = dangerBg
    val dangerInk get() = danger
    /** Viền của khối: bộ Cổ điển có viền mảnh, bộ Hiện đại không. */
    val edge get() = if (modern || dark) Color.Transparent else line
}

val ClassicLight = Pal(
    dark = false, modern = false,
    bg = Color(0xFFFFFFFF), surface = Color(0xFFFAF7F0), surface2 = Color(0xFFF1ECE0), line = Color(0xFFE7E2D7), line2 = Color(0xFFD6CFBF),
    ink = Color(0xFF1C2541), ink2 = Color(0xFF5F6474), ink3 = Color(0xFF6A6F7E), title = Color(0xFF1F2D5C),
    primary = Color(0xFF1F2D5C), onPrimary = Color(0xFFFFFFFF), chip = Color(0xFFEFE6D3), onChip = Color(0xFF1F2D5C),
    gold = Color(0xFF86641F), fab = Color(0xFFA8813A), onFab = Color(0xFFFFFFFF),
    danger = Color(0xFFB3261E), dangerBg = Color(0xFFFBE7E5), ok = Color(0xFF1E6B3A), okBg = Color(0xFFE3F1E7),
    swOff = Color(0xFFA9A9B2), next = Color(0xFF1F2D5C), onNext = Color(0xFFFFFFFF), segOn = Color(0xFFFFFFFF),
)

val ClassicDark = Pal(
    dark = true, modern = false,
    bg = Color(0xFF0B0B0B), surface = Color(0xFF1F1F1F), surface2 = Color(0xFF2F2F2F), line = Color(0xFF333333), line2 = Color(0xFF4A4A4A),
    ink = Color(0xFFF0F0F0), ink2 = Color(0xFFA6A6A6), ink3 = Color(0xFF929292), title = Color(0xFFF3ECDD),
    primary = Color(0xFFCFB072), onPrimary = Color(0xFF17130A), chip = Color(0xFF39321F), onChip = Color(0xFFF0E2BF),
    gold = Color(0xFFCFB072), fab = Color(0xFFCFB072), onFab = Color(0xFF17130A),
    danger = Color(0xFFEF9A92), dangerBg = Color(0xFF3A2422), ok = Color(0xFF9CCDAA), okBg = Color(0xFF22342A),
    swOff = Color(0xFF5C5C5C), next = Color(0xFF3D341D), onNext = Color(0xFFF3E4BC), segOn = Color(0xFF4A4A4A),
)

val ModernLight = Pal(
    dark = false, modern = true,
    bg = Color(0xFFF4F4F6), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFEAEAEE), line = Color(0xFFE1E1E6), line2 = Color(0xFFC9C9D1),
    ink = Color(0xFF111114), ink2 = Color(0xFF55555F), ink3 = Color(0xFF6B6B76), title = Color(0xFF111114),
    primary = Color(0xFF0B7A62), onPrimary = Color(0xFFFFFFFF), chip = Color(0xFFD3F2E8), onChip = Color(0xFF053D30),
    gold = Color(0xFF0B7A62), fab = Color(0xFF0B7A62), onFab = Color(0xFFFFFFFF),
    danger = Color(0xFFC62828), dangerBg = Color(0xFFFCE4E2), ok = Color(0xFF09705A), okBg = Color(0xFFD3F2E8),
    swOff = Color(0xFF9A9AA5), next = Color(0xFF24659A), onNext = Color(0xFFFFFFFF), segOn = Color(0xFFFFFFFF),
)

val ModernDark = Pal(
    dark = true, modern = true,
    bg = Color(0xFF0B0B0D), surface = Color(0xFF17171B), surface2 = Color(0xFF25252C), line = Color(0xFF2C2C33), line2 = Color(0xFF45454F),
    ink = Color(0xFFF4F4F6), ink2 = Color(0xFFB9B9C2), ink3 = Color(0xFF8E8E99), title = Color(0xFFF4F4F6),
    primary = Color(0xFF7EE0C3), onPrimary = Color(0xFF06261D), chip = Color(0xFF123B31), onChip = Color(0xFFA6F0DA),
    gold = Color(0xFF7EE0C3), fab = Color(0xFF7EE0C3), onFab = Color(0xFF06261D),
    danger = Color(0xFFFF8A80), dangerBg = Color(0xFF3A1614), ok = Color(0xFF7EE0C3), okBg = Color(0xFF123B31),
    swOff = Color(0xFF62626E), next = Color(0xFF24659A), onNext = Color(0xFFFFFFFF), segOn = Color(0xFF17171B),
)

/* ---------- Bộ Bầu trời: màu tính theo giờ máy ---------- */

/** Mốc màu trong ngày: phút, sắc (độ OKLCH), độ tươi, độ sáng của trời. Giữa hai mốc thì trộn dần. */
private val SoftKeys = listOf(
    floatArrayOf(0f, 250f, 0.75f, 0.8f),
    floatArrayOf(270f, 250f, 0.75f, 0.81f),
    floatArrayOf(320f, 30f, 0.45f, 0.85f),
    floatArrayOf(350f, 48f, 0.95f, 0.87f),
    floatArrayOf(435f, 75f, 0.85f, 0.9f),
    floatArrayOf(480f, 90f, 0.5f, 0.92f),
    floatArrayOf(520f, 215f, 0.5f, 0.91f),
    floatArrayOf(600f, 230f, 0.8f, 0.89f),
    floatArrayOf(720f, 240f, 1f, 0.87f),
    floatArrayOf(870f, 235f, 0.85f, 0.89f),
    floatArrayOf(940f, 220f, 0.45f, 0.92f),
    floatArrayOf(975f, 85f, 0.55f, 0.92f),
    floatArrayOf(1010f, 72f, 0.85f, 0.9f),
    floatArrayOf(1060f, 52f, 1f, 0.87f),
    floatArrayOf(1110f, 32f, 0.75f, 0.85f),
    floatArrayOf(1150f, 300f, 0.3f, 0.83f),
    floatArrayOf(1190f, 252f, 0.7f, 0.81f),
    floatArrayOf(1440f, 250f, 0.75f, 0.8f),
)

private class SkyTone(val h: Float, val k: Float, val l: Float)

private fun softKey(minute: Int): SkyTone {
    val i = SoftKeys.indexOfLast { it[0] <= minute }.coerceIn(0, SoftKeys.size - 2)
    val p = SoftKeys[i]; val q = SoftKeys[i + 1]; val t = (minute - p[0]) / (q[0] - p[0])
    fun xy(v: FloatArray) = Math.toRadians(v[1].toDouble()).let { v[2] * Math.cos(it) to v[2] * Math.sin(it) }
    val (x0, y0) = xy(p); val (x1, y1) = xy(q); val x = x0 + (x1 - x0) * t; val y = y0 + (y1 - y0) * t
    return SkyTone(Math.toDegrees(Math.atan2(y, x)).toFloat(), Math.hypot(x, y).toFloat(), p[3] + (q[3] - p[3]) * t)
}

/** Màu OKLCH, giảm độ tươi cho vừa sRGB; [max] / [min]: giới hạn độ sáng tương đối để chữ luôn đủ rõ. */
private fun lch(l0: Float, c0: Float, hue: Float, max: Float = 1f, min: Float = 0f): Color {
    var l = l0; val r = Math.toRadians(hue.toDouble())
    repeat(60) {
        var c = c0; var out: Color
        while (true) {
            val a = (c * Math.cos(r)).toFloat(); val b = (c * Math.sin(r)).toFloat()
            val x = l + .3963377774f * a + .2158037573f * b; val y = l - .1055613458f * a - .0638541728f * b; val z = l - .0894841775f * a - 1.291485548f * b
            val p = x * x * x; val q = y * y * y; val s = z * z * z
            val v = floatArrayOf(4.0767416621f * p - 3.3077115913f * q + .2309699292f * s, -1.2684380046f * p + 2.6097574011f * q - .3413193965f * s, -.0041960863f * p - .7034186147f * q + 1.707614701f * s)
            if (c < .004f || v.all { it in -.0005f..1.0005f }) {
                val g = v.map { k -> k.coerceIn(0f, 1f).let { if (it <= .0031308f) 12.92f * it else 1.055f * Math.pow(it.toDouble(), 1 / 2.4).toFloat() - .055f } }
                out = Color(g[0], g[1], g[2]); break
            }
            c -= .004f
        }
        val lum = out.luminance()
        if (lum > max) l -= .008f else if (lum < min) l += .008f else return out
    }
    return Color.Black
}

/** Bảng màu của bộ Bầu trời lúc [minute]: cả màn hình chung một tông nhạt, đổi dần trong ngày. */
fun softPal(minute: Int, dark: Boolean): Pal {
    val q = softKey(minute); val h = q.h; val k = q.k
    val sun = Color(0xFFFBDD8B); val onSun = Color(0xFF43340F)
    return if (dark) ModernDark.copy(
        sky = false, soft = true, minute = minute, bar = lch(q.l - .50f, .055f * k, h), bg = lch(.17f, .012f * k, h), surface = lch(.235f, .020f * k, h), surface2 = lch(.30f, .032f * k, h), line = lch(.32f, .02f * k, h), line2 = lch(.45f, .03f * k, h),
        ink = Color(0xFFEEEFF2), ink2 = lch(.80f, .016f * k, h), ink3 = lch(.71f, .018f * k, h), title = Color(0xFFF6F6F8), primary = lch(.83f, .055f * k, h), onPrimary = lch(.24f, .03f * k, h),
        chip = lch(.35f, .042f * k, h), onChip = lch(.91f, .03f * k, h), gold = lch(.83f, .055f * k, h), fab = sun, onFab = onSun, next = lch(.43f, .055f * k, h), onNext = Color.White,
        tog = lch(.76f, .06f * k, h), swOff = lch(.50f, .02f * k, h), segOn = lch(.43f, .035f * k, h), danger = Color(0xFFF0A6AE), dangerBg = Color(0xFF3B2529), ok = Color(0xFF9CCFB1), okBg = Color(0xFF20342A),
    ) else ModernLight.copy(
        sky = false, soft = true, minute = minute, bar = lch(q.l, .068f * k, h), bg = lch(.985f, .008f * k, h), surface = lch(.957f, .024f * k, h), surface2 = lch(.915f, .044f * k, h), line = lch(.90f, .03f * k, h), line2 = lch(.82f, .04f * k, h),
        ink = lch(.30f, .025f * k, h), ink2 = lch(.42f, .028f * k, h), ink3 = lch(.51f, .028f * k, h), title = lch(.34f, .045f * k, h), primary = lch(.52f, .078f * k, h, max = .125f), onPrimary = Color.White,
        chip = lch(.915f, .044f * k, h), onChip = lch(.40f, .06f * k, h), gold = lch(.52f, .078f * k, h, max = .125f), fab = sun, onFab = onSun, next = lch(.86f, .072f * k, h), onNext = lch(.32f, .05f * k, h),
        danger = Color(0xFFA63A4A), dangerBg = Color(0xFFFBE6E8), ok = Color(0xFF33694D), okBg = Color(0xFFDDEFE4), tog = lch(.58f, .088f * k, h, max = .205f), swOff = lch(.66f, .012f * k, h, max = .30f), segOn = Color.White,
    )
}

/** Dải màu của hàng chuông kế tiếp: đậm hơn các hàng khác một bậc, vẫn nhạt. */
fun softRow(p: Pal): Brush { val q = softKey(p.minute); return Brush.horizontalGradient(if (p.dark) listOf(lch(.43f, .06f * q.k, q.h), lch(.36f, .05f * q.k, q.h)) else listOf(lch(.85f, .078f * q.k, q.h), lch(.90f, .056f * q.k, q.h))) }

/** Màu của màn chạy khóa khi để tối: phòng thiền tối nên nền gần đen, chỉ ngả nhẹ theo giờ; không có nền trời. */
fun softNight(minute: Int): Pal = softKey(minute).let { q -> lch(.12f, .008f * q.k, q.h).let { bg -> softPal(minute, true).copy(bg = bg, bar = bg, surface = lch(.19f, .018f * q.k, q.h), line = lch(.50f, .03f * q.k, q.h), line2 = lch(.50f, .03f * q.k, q.h), swOff = lch(.56f, .02f * q.k, q.h)) } }

/** Phút hiện tại, mỗi phút đọc lại một lần để màu và mặt trời đi dần. */
@Composable
fun softNow(): Int {
    fun now() = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
    val m = remember { mutableIntStateOf(now()) }
    // Máy ngủ thì delay đứng theo: mở lại màn là đọc lại giờ.
    LaunchedEffect(rememberResumeTick()) { while (true) { m.intValue = now(); kotlinx.coroutines.delay(60_000 - System.currentTimeMillis() % 60_000) } }
    return m.intValue
}

/** Chiều cao màn (dp) từ đó Hôm nay có cảnh mặt trời. */
const val SKY_TODAY = 640
const val SUNRISE = 5 * 60 + 30
const val SUNSET = 18 * 60
private val STARS = listOf(.13f to 72, .27f to 96, .38f to 70, .55f to 104, .66f to 72, .79f to 98, .90f to 74)

/** Máy thấp thì bỏ cảnh mặt trời để đủ chỗ cho việc chính. */
@Composable
fun skyRoom(min: Int): Boolean = pal.soft && LocalConfiguration.current.screenHeightDp >= min

/** Nền trời sau cả màn: trên đậm, dưới nhạt dần. [sun]: có đồi, mặt trời đi từ trái (mọc) sang phải (lặn); đêm là mặt trăng và sao. */
fun Modifier.softScene(p: Pal, sun: Boolean): Modifier = if (!p.soft) background(p.bg) else drawWithCache {
    val q = softKey(p.minute); val h = q.h; val k = q.k; val w = size.width; val top = 215.dp.toPx(); val base = 134.dp.toPx()
    val sky = Brush.verticalGradient(0f to p.bar, .6f to (if (p.dark) lch(.26f, .035f * k, h) else lch(.94f, .035f * k, h)), 1f to p.bg, endY = top)
    fun hill(y0: Float, a: Float, b: Float, col: Color) = Path().apply {
        moveTo(0f, y0 + a); cubicTo(w * .25f, y0 - a, w * .45f, y0 + b, w * .62f, y0 + a * .4f); cubicTo(w * .78f, y0 - b, w * .9f, y0 + a * .2f, w, y0 - a * .4f); lineTo(w, top); lineTo(0f, top); close()
    } to Brush.verticalGradient(0f to col, 1f to p.bg, startY = y0 - a, endY = top)
    val hills = if (!sun) emptyList() else listOf(
        hill(base, 9.dp.toPx(), 7.dp.toPx(), if (p.dark) lch(.28f, .04f * k, h) else lch(.88f, .055f * k, h)),
        hill(base + 13.dp.toPx(), -6.dp.toPx(), 8.dp.toPx(), if (p.dark) lch(.22f, .03f * k, h) else lch(.945f, .03f * k, h)),
    )
    val day = p.minute in SUNRISE..SUNSET
    val f = if (day) (p.minute - SUNRISE) / (SUNSET - SUNRISE).toFloat() else ((p.minute - SUNSET + 1440) % 1440) / (1440 - SUNSET + SUNRISE).toFloat()
    fun at(t: Float) = Offset(w * (.09f + .82f * t), base + 2.dp.toPx() - (Math.sin(Math.PI * t) * 47.dp.toPx()).toFloat())
    val dot = if (p.dark) Color.White.copy(alpha = .28f) else p.title.copy(alpha = .26f)
    val c = at(f); val body = if (day) Color(0xFFFFD877) else Color(0xFFFFF8E3)
    val glow = Brush.radialGradient(listOf(body.copy(alpha = if (p.dark) .30f else .75f), body.copy(alpha = 0f)), center = c, radius = 52.dp.toPx())
    onDrawBehind {
        drawRect(p.bg)
        drawRect(sky, size = Size(w, top))
        if (!sun) return@onDrawBehind
        for (i in 0..36) drawCircle(dot, 1.1.dp.toPx(), at(i / 36f))
        if (!day) STARS.forEach { (x, y) -> drawCircle(Color.White.copy(alpha = if (p.dark) .75f else .95f), 1.5.dp.toPx(), Offset(w * x, y.dp.toPx())) }
        drawCircle(glow, 52.dp.toPx(), c); drawCircle(body, 17.dp.toPx(), c)
        if (!day) { drawCircle(Color(0xFFEDE2C0), 3.4.dp.toPx(), c + Offset(-5.dp.toPx(), -4.dp.toPx())); drawCircle(Color(0xFFEDE2C0), 2.2.dp.toPx(), c + Offset(5.dp.toPx(), 5.dp.toPx())) }
        hills.forEach { (path, brush) -> drawPath(path, brush) }
    }
}

/** Bảng màu của bộ [set] ([ThemeSet.CLASSIC], [ThemeSet.MODERN]). */
fun palette(set: Int, dark: Boolean): Pal =
    if (set == ThemeSet.MODERN) (if (dark) ModernDark else ModernLight) else (if (dark) ClassicDark else ClassicLight)

/** Bộ giao diện đang dùng (Cài đặt › Hiển thị › Bộ màu), đổi là mọi màn đổi ngay. */
object ThemeSet {
    const val CLASSIC = 0
    const val MODERN = 1
    const val SKY = 2
    val names get() = listOf(tr("Cổ điển", "Classic"), tr("Hiện đại", "Modern"), tr("Bầu trời", "Sky"))
    private val index = mutableIntStateOf(CLASSIC)
    val current: Int get() = index.intValue

    fun load(ctx: android.content.Context) { index.intValue = Prefs(ctx).themeSet }

    fun set(ctx: android.content.Context, i: Int) {
        val v = i.coerceIn(CLASSIC, SKY)
        Prefs(ctx).themeSet = v
        index.intValue = v
    }
}

/** Buổi trong ngày của bộ Hiện đại: màu trời theo giờ (phút trong ngày). */
enum class Sky {
    NIGHT, DAWN, DAY, DUSK;

    /** Nền hàng chuông kế tiếp (chéo). */
    fun row(): Brush = when (this) {
        NIGHT -> Brush.linearGradient(0f to Color(0xFF141A40), .6f to Color(0xFF262C63), 1f to Color(0xFF3E4482))
        DAWN -> Brush.linearGradient(0f to Color(0xFF2B2F6B), .48f to Color(0xFF5A3E7A), .8f to Color(0xFF94507A), 1f to Color(0xFFA55A6E))
        DAY -> Brush.linearGradient(0f to Color(0xFF17496F), .6f to Color(0xFF24659A), 1f to Color(0xFF2F74A9))
        DUSK -> Brush.linearGradient(0f to Color(0xFF2A1F4A), .55f to Color(0xFF6B3A6B), 1f to Color(0xFFA0524C))
    }

    /** Nền màn chuông đang kêu (dọc). */
    fun ring(): Brush = when (this) {
        NIGHT -> Brush.verticalGradient(0f to Color(0xFF0E1433), .7f to Color(0xFF22285A), 1f to Color(0xFF33396F))
        DAWN -> Brush.verticalGradient(0f to Color(0xFF2B2F6B), .5f to Color(0xFF5A3E7A), .86f to Color(0xFF8C4A72), 1f to Color(0xFF9A5068))
        DAY -> Brush.verticalGradient(0f to Color(0xFF143F61), .6f to Color(0xFF1F5E90), 1f to Color(0xFF2C6FA3))
        DUSK -> Brush.verticalGradient(0f to Color(0xFF2A1F4A), .6f to Color(0xFF6B3A6B), 1f to Color(0xFF99493F))
    }

    companion object {
        fun at(minute: Int): Sky = when {
            minute >= 21 * 60 || minute < 4 * 60 -> NIGHT
            minute < 7 * 60 -> DAWN
            minute < 17 * 60 -> DAY
            else -> DUSK
        }
    }
}

val LocalPal = staticCompositionLocalOf { ClassicLight }

/** Màu đang dùng (sáng hoặc tối). */
val pal: Pal @Composable get() = LocalPal.current

private fun scheme(p: Pal) = if (p.dark) darkColorScheme(
    primary = p.primary, onPrimary = p.onPrimary,
    primaryContainer = p.surface2, onPrimaryContainer = p.title,
    secondary = p.gold, onSecondary = p.bg,
    secondaryContainer = p.chip, onSecondaryContainer = p.onChip,
    tertiary = p.accent,
    background = p.bg, onBackground = p.ink,
    surface = p.bg, onSurface = p.ink,
    surfaceVariant = p.surface2, onSurfaceVariant = p.ink2,
    surfaceContainer = p.card, surfaceContainerHigh = p.surface, surfaceContainerHighest = p.surface2,
    surfaceContainerLow = p.bg, surfaceContainerLowest = p.bg,
    outline = p.line2, outlineVariant = p.line,
    error = p.danger, onError = p.bg, errorContainer = p.dangerBg, onErrorContainer = p.dangerInk,
) else lightColorScheme(
    primary = p.primary, onPrimary = p.onPrimary,
    primaryContainer = p.surface2, onPrimaryContainer = p.title,
    secondary = p.gold, onSecondary = p.bg,
    secondaryContainer = p.chip, onSecondaryContainer = p.onChip,
    tertiary = p.accent,
    background = p.bg, onBackground = p.ink,
    surface = p.bg, onSurface = p.ink,
    surfaceVariant = p.surface2, onSurfaceVariant = p.ink2,
    surfaceContainer = p.card, surfaceContainerHigh = p.bg, surfaceContainerHighest = p.surface2,
    surfaceContainerLow = p.bg, surfaceContainerLowest = p.bg,
    outline = p.line2, outlineVariant = p.line,
    error = p.danger, onError = p.bg, errorContainer = p.dangerBg, onErrorContainer = p.dangerInk,
)

/** Plus Jakarta Sans (giấy phép OFL, assets/PlusJakartaSans-OFL.txt), đã bỏ các chữ ngoài tiếng Việt, Anh. */
val Jakarta = FontFamily(
    Font(R.font.jakarta_light, FontWeight.Light), Font(R.font.jakarta_regular, FontWeight.Normal), Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold), Font(R.font.jakarta_bold, FontWeight.Bold), Font(R.font.jakarta_extrabold, FontWeight.ExtraBold),
)

/** Số thẳng cột ("tnum") ở mọi chỗ. */
private fun type(size: Double, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Jakarta, fontSize = size.sp, fontWeight = weight, fontFeatureSettings = "tnum")

private val Type = Typography(
    headlineSmall = type(20.0, FontWeight.ExtraBold),
    titleLarge = type(21.0, FontWeight.ExtraBold), titleMedium = type(18.0, FontWeight.Bold), titleSmall = type(15.0, FontWeight.SemiBold),
    bodyLarge = type(15.0), bodyMedium = type(14.0), bodySmall = type(12.5),
    labelLarge = type(14.5, FontWeight.Bold), labelMedium = type(12.0, FontWeight.SemiBold), labelSmall = type(11.0, FontWeight.SemiBold),
)

@Composable
fun isDark(mode: Int): Boolean = when (mode) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun ChuongTheme(mode: Int = 0, set: Int = ThemeSet.current, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val p = if (set == ThemeSet.SKY) softNow().let { m -> remember(m, dark) { softPal(m, dark) } } else palette(set, dark)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val w = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            w.statusBarColor = p.bar.toArgb()
            @Suppress("DEPRECATION")
            w.navigationBarColor = p.bg.toArgb()
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !p.dark
            c.isAppearanceLightNavigationBars = !p.dark
        }
    }
    val d = LocalDensity.current
    CompositionLocalProvider(LocalPal provides p, LocalDensity provides Density(d.density, d.fontScale * TextSize.factor)) {
        MaterialTheme(colorScheme = scheme(p), typography = Type) {
            // Các màn của bộ này để nền trong suốt, nền trời vẽ một lần ở đây.
            if (p.soft) Box(Modifier.softScene(p, false), propagateMinConstraints = true) { content() } else content()
        }
    }
}

/** Cỡ chữ trong app (Cài đặt › Cỡ chữ): nhân thêm vào cỡ chữ của máy. */
object TextSize {
    val factors = listOf(0.9f, 1f, 1.15f, 1.3f)
    val names get() = listOf(tr("Nhỏ", "Small"), tr("Vừa", "Medium"), tr("Lớn", "Large"), tr("Rất lớn", "Extra large"))
    private val index = mutableIntStateOf(1)
    val current: Int get() = index.intValue
    val factor: Float get() = factors[index.intValue]

    fun load(ctx: android.content.Context) { index.intValue = Prefs(ctx).textSize }

    fun set(ctx: android.content.Context, i: Int) {
        val v = i.coerceIn(0, factors.lastIndex)
        Prefs(ctx).textSize = v
        index.intValue = v
    }
}
