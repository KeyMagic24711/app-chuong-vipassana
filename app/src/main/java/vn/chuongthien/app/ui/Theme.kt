package vn.chuongthien.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Các màu của bộ mockup đã duyệt (style.css), cho cả chế độ sáng và tối. */
@Immutable
data class Tokens(
    val bg: Color,
    val surface2: Color,
    val tab: Color,
    val line: Color,
    val line2: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val title: Color,
    val accent: Color,
    val chip: Color,
    val primary: Color,
    val onPrimary: Color,
    val gold: Color,
    val swOff: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerLine: Color,
    val dangerInk: Color,
    val ok: Color,
    val okBg: Color,
    val card: Color,
)

val LightTokens = Tokens(
    bg = Color(0xFFFFFFFF), surface2 = Color(0xFFF6F1E6), tab = Color(0xFFEFE6D3),
    line = Color(0xFFE7E2D7), line2 = Color(0xFFD6CFBF),
    ink = Color(0xFF1C2541), ink2 = Color(0xFF6A6F7E), ink3 = Color(0xFF9A9EAA),
    title = Color(0xFF1F2D5C), accent = Color(0xFF1F2D5C), chip = Color(0xFFF1ECE0),
    primary = Color(0xFF1F2D5C), onPrimary = Color(0xFFFFFFFF),
    gold = Color(0xFFA8813A), swOff = Color(0xFFC9C9CF),
    danger = Color(0xFFB3261E), dangerBg = Color(0xFFFBE7E5), dangerLine = Color(0xFFE7B4B0), dangerInk = Color(0xFF7A1C15),
    ok = Color(0xFF1E6B3A), okBg = Color(0xFFE3F1E7), card = Color(0xFFFAF7F0),
)

val DarkTokens = Tokens(
    bg = Color(0xFF0F1426), surface2 = Color(0xFF1C2340), tab = Color(0xFF1C2340),
    line = Color(0xFF262E4A), line2 = Color(0xFF36405F),
    ink = Color(0xFFE6E8F0), ink2 = Color(0xFFA3A9BC), ink3 = Color(0xFF7C8399),
    title = Color(0xFFEDE4CF), accent = Color(0xFFC9D3F2), chip = Color(0xFF232B49),
    primary = Color(0xFFC9A55C), onPrimary = Color(0xFF0F1426),
    gold = Color(0xFFC9A55C), swOff = Color(0xFF36405F),
    danger = Color(0xFFF2B8B5), dangerBg = Color(0xFF3A1E22), dangerLine = Color(0xFF6B3036), dangerInk = Color(0xFFF6CFCC),
    ok = Color(0xFF9AD7AE), okBg = Color(0xFF1B3326), card = Color(0xFF161C33),
)

val LocalTokens = staticCompositionLocalOf { LightTokens }

/** Màu mockup đang dùng: Tok.title, Tok.gold, ... */
val Tok: Tokens
    @Composable @ReadOnlyComposable get() = LocalTokens.current

/** Màu "đạt" (xanh lá) theo chế độ sáng hoặc tối. */
val Ok: Color
    @Composable @ReadOnlyComposable get() = LocalTokens.current.ok

private fun scheme(t: Tokens, dark: Boolean) = if (dark) darkColorScheme(
    primary = t.primary, onPrimary = t.onPrimary,
    primaryContainer = t.surface2, onPrimaryContainer = t.title,
    secondary = t.gold, onSecondary = t.onPrimary,
    secondaryContainer = t.chip, onSecondaryContainer = t.title,
    tertiary = t.accent, onTertiary = t.bg,
    background = t.bg, onBackground = t.ink,
    surface = t.bg, onSurface = t.ink,
    surfaceVariant = t.surface2, onSurfaceVariant = t.ink2,
    surfaceContainerLowest = t.bg, surfaceContainerLow = t.card,
    surfaceContainer = t.card, surfaceContainerHigh = t.surface2, surfaceContainerHighest = t.tab,
    outline = t.line2, outlineVariant = t.line,
    error = t.danger, onError = t.bg,
    errorContainer = t.dangerBg, onErrorContainer = t.dangerInk,
) else lightColorScheme(
    primary = t.primary, onPrimary = t.onPrimary,
    primaryContainer = t.surface2, onPrimaryContainer = t.title,
    secondary = t.gold, onSecondary = t.onPrimary,
    secondaryContainer = t.chip, onSecondaryContainer = t.title,
    tertiary = t.accent, onTertiary = t.bg,
    background = t.bg, onBackground = t.ink,
    surface = t.bg, onSurface = t.ink,
    surfaceVariant = t.surface2, onSurfaceVariant = t.ink2,
    surfaceContainerLowest = t.bg, surfaceContainerLow = t.card,
    surfaceContainer = t.card, surfaceContainerHigh = t.surface2, surfaceContainerHighest = t.tab,
    outline = t.line2, outlineVariant = t.line,
    error = t.danger, onError = Color.White,
    errorContainer = t.dangerBg, onErrorContainer = t.dangerInk,
)

/** Bo góc như mockup: thẻ 14, hộp thoại và bảng kéo lên 24. */
private val MockShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ChuongTheme(mode: Int = 0, content: @Composable () -> Unit) {
    val dark = when (mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val t = if (dark) DarkTokens else LightTokens
    CompositionLocalProvider(LocalTokens provides t) {
        MaterialTheme(colorScheme = scheme(t, dark), shapes = MockShapes, content = content)
    }
}
