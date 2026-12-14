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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/** Bộ màu theo mockup đã duyệt 13/12/2026 (sáng: trắng, navy, vàng đồng; tối: xanh đêm, vàng đồng). */
data class Pal(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val tab: Color,
    val line: Color,
    val line2: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val title: Color,
    val accent: Color,
    val primary: Color,
    val onPrimary: Color,
    val chip: Color,
    val gold: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerLine: Color,
    val dangerInk: Color,
    val ok: Color,
    val okBg: Color,
    val card: Color,
    val swOff: Color,
)

val LightPal = Pal(
    dark = false,
    bg = Color(0xFFFFFFFF), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFF6F1E6), tab = Color(0xFFEFE6D3),
    line = Color(0xFFE7E2D7), line2 = Color(0xFFD6CFBF),
    ink = Color(0xFF1C2541), ink2 = Color(0xFF6A6F7E), ink3 = Color(0xFF9A9EAA),
    title = Color(0xFF1F2D5C), accent = Color(0xFF1F2D5C), primary = Color(0xFF1F2D5C), onPrimary = Color(0xFFFFFFFF),
    chip = Color(0xFFF1ECE0), gold = Color(0xFFA8813A),
    danger = Color(0xFFB3261E), dangerBg = Color(0xFFFBE7E5), dangerLine = Color(0xFFE7B4B0), dangerInk = Color(0xFF7A1C15),
    ok = Color(0xFF1E6B3A), okBg = Color(0xFFE3F1E7), card = Color(0xFFFAF7F0), swOff = Color(0xFFC9C9CF),
)

val DarkPal = Pal(
    dark = true,
    bg = Color(0xFF0F1426), surface = Color(0xFF161C33), surface2 = Color(0xFF1C2340), tab = Color(0xFF1C2340),
    line = Color(0xFF262E4A), line2 = Color(0xFF36405F),
    ink = Color(0xFFE6E8F0), ink2 = Color(0xFFA3A9BC), ink3 = Color(0xFF7C8399),
    title = Color(0xFFEDE4CF), accent = Color(0xFFC9D3F2), primary = Color(0xFFC9A55C), onPrimary = Color(0xFF0F1426),
    chip = Color(0xFF232B49), gold = Color(0xFFC9A55C),
    danger = Color(0xFFF2B8B5), dangerBg = Color(0xFF3A1E22), dangerLine = Color(0xFF5A2E33), dangerInk = Color(0xFFF6CFCC),
    ok = Color(0xFF9AD7AE), okBg = Color(0xFF1B3326), card = Color(0xFF161C33), swOff = Color(0xFF4A5170),
)

val LocalPal = staticCompositionLocalOf { LightPal }

/** Màu đang dùng (sáng hoặc tối). */
val pal: Pal @Composable get() = LocalPal.current

private fun scheme(p: Pal) = if (p.dark) darkColorScheme(
    primary = p.primary, onPrimary = p.onPrimary,
    primaryContainer = p.surface2, onPrimaryContainer = p.title,
    secondary = p.gold, onSecondary = p.onPrimary,
    secondaryContainer = p.chip, onSecondaryContainer = p.accent,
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
    secondary = p.gold, onSecondary = p.onPrimary,
    secondaryContainer = p.chip, onSecondaryContainer = p.accent,
    tertiary = p.accent,
    background = p.bg, onBackground = p.ink,
    surface = p.bg, onSurface = p.ink,
    surfaceVariant = p.surface2, onSurfaceVariant = p.ink2,
    surfaceContainer = p.card, surfaceContainerHigh = p.bg, surfaceContainerHighest = p.surface2,
    surfaceContainerLow = p.bg, surfaceContainerLowest = p.bg,
    outline = p.line2, outlineVariant = p.line,
    error = p.danger, onError = p.bg, errorContainer = p.dangerBg, onErrorContainer = p.dangerInk,
)

/** Roboto là phông mặc định của Android. Cỡ chữ theo mockup. */
private val Type = Typography(
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 22.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontSize = 15.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontSize = 12.5.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun isDark(mode: Int): Boolean = when (mode) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun ChuongTheme(mode: Int = 0, content: @Composable () -> Unit) {
    val p = if (isDark(mode)) DarkPal else LightPal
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
