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

/** Bộ màu "Chánh Điện" (sáng: Giấy Trầm & nút Đồng Hun #9A5525; tối: Gỗ Trầm Ấm #26201C & Đồng sáng #DF9F66). */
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
    bg = Color(0xFFF6F1E7), surface = Color(0xFFFFFDF9), surface2 = Color(0xFFF3E4D2), tab = Color(0xFFEBE0CE),
    line = Color(0xFFE6DDD0), line2 = Color(0xFFCFB590),
    ink = Color(0xFF241F1B), ink2 = Color(0xFF6B6257), ink3 = Color(0xFF9C9183),
    title = Color(0xFF241F1B), accent = Color(0xFF9A5525), primary = Color(0xFF9A5525), onPrimary = Color(0xFFFFFDF9),
    chip = Color(0xFFF3E4D2), gold = Color(0xFF9A5525),
    danger = Color(0xFFB5382A), dangerBg = Color(0xFFFCEAE7), dangerLine = Color(0xFFE7B4B0), dangerInk = Color(0xFF7D2118),
    ok = Color(0xFF285E4B), okBg = Color(0xFFDFEFE8), card = Color(0xFFFFFDF9), swOff = Color(0xFFCFC6B8),
)

val DarkPal = Pal(
    dark = true,
    bg = Color(0xFF26201C), surface = Color(0xFF312924), surface2 = Color(0xFF3E332B), tab = Color(0xFF3E332B),
    line = Color(0xFF453A33), line2 = Color(0xFF5A4C43),
    ink = Color(0xFFF5EFE8), ink2 = Color(0xFFC2B5A8), ink3 = Color(0xFF8F8276),
    title = Color(0xFFF5EFE8), accent = Color(0xFFDF9F66), primary = Color(0xFFDF9F66), onPrimary = Color(0xFF221B17),
    chip = Color(0xFF3E332B), gold = Color(0xFFDF9F66),
    danger = Color(0xFFF0988E), dangerBg = Color(0xFF472724), dangerLine = Color(0xFF6E3B36), dangerInk = Color(0xFFF7C9C3),
    ok = Color(0xFF8BD0B6), okBg = Color(0xFF233B33), card = Color(0xFF312924), swOff = Color(0xFF594D44),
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
