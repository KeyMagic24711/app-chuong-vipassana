package vn.chuongthien.app.ui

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
) {
    val tab get() = surface2
    /** Nền viên thuốc của thanh dưới (Mẫu 12.3), mục đang mở tô [chip]. */
    val nav get() = if (dark) (if (modern) Color(0xFF1E1E24) else Color(0xFF1C2340)) else Color(0xFFFFFFFF)
    val card get() = surface
    val accent get() = primary
    val dangerLine get() = dangerBg
    val dangerInk get() = danger
    /** Viền của khối: bộ Cổ điển có viền mảnh, bộ Hiện đại không. */
    val edge get() = if (modern) Color.Transparent else line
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
    bg = Color(0xFF0F1426), surface = Color(0xFF161C33), surface2 = Color(0xFF232B49), line = Color(0xFF262E4A), line2 = Color(0xFF36405F),
    ink = Color(0xFFE6E8F0), ink2 = Color(0xFFA3A9BC), ink3 = Color(0xFF8D94AA), title = Color(0xFFEDE4CF),
    primary = Color(0xFFC9A55C), onPrimary = Color(0xFF0F1426), chip = Color(0xFF2A3354), onChip = Color(0xFFEDE4CF),
    gold = Color(0xFFC9A55C), fab = Color(0xFFC9A55C), onFab = Color(0xFF0F1426),
    danger = Color(0xFFF2B8B5), dangerBg = Color(0xFF3A1E22), ok = Color(0xFF9AD7AE), okBg = Color(0xFF1B3327),
    swOff = Color(0xFF4A5170), next = Color(0xFFC9A55C), onNext = Color(0xFF0F1426), segOn = Color(0xFF36405F),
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

/** Bảng màu của bộ [set] ([ThemeSet.CLASSIC], [ThemeSet.MODERN]). */
fun palette(set: Int, dark: Boolean): Pal =
    if (set == ThemeSet.MODERN) (if (dark) ModernDark else ModernLight) else (if (dark) ClassicDark else ClassicLight)

/** Bộ giao diện đang dùng (Cài đặt › Hiển thị › Bộ màu), đổi là mọi màn đổi ngay. */
object ThemeSet {
    const val CLASSIC = 0
    const val MODERN = 1
    val names get() = listOf(tr("Cổ điển", "Classic"), tr("Hiện đại", "Modern"))
    private val index = mutableIntStateOf(CLASSIC)
    val current: Int get() = index.intValue

    fun load(ctx: android.content.Context) { index.intValue = Prefs(ctx).themeSet }

    fun set(ctx: android.content.Context, i: Int) {
        val v = i.coerceIn(CLASSIC, MODERN)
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

    /** Nền Màn trực (dọc). */
    fun duty(): Brush = when (this) {
        NIGHT -> Brush.verticalGradient(listOf(Color(0xFF05060F), Color(0xFF12163A)))
        DAWN -> Brush.verticalGradient(0f to Color(0xFF1C1F4C), .6f to Color(0xFF4A3368), 1f to Color(0xFF7A4166))
        DAY -> Brush.verticalGradient(listOf(Color(0xFF0F3350), Color(0xFF1C5583)))
        DUSK -> Brush.verticalGradient(0f to Color(0xFF1E1738), .6f to Color(0xFF573058), 1f to Color(0xFF86423C))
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
    val p = palette(set, isDark(mode))
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val w = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            w.statusBarColor = p.bg.toArgb()
            @Suppress("DEPRECATION")
            w.navigationBarColor = p.bg.toArgb()
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !p.dark
            c.isAppearanceLightNavigationBars = !p.dark
        }
    }
    val d = LocalDensity.current
    CompositionLocalProvider(LocalPal provides p, LocalDensity provides Density(d.density, d.fontScale * TextSize.factor)) {
        MaterialTheme(colorScheme = scheme(p), typography = Type, content = content)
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
