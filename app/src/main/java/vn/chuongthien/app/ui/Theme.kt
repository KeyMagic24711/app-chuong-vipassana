package vn.chuongthien.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF1F2D5C)
val Gold = Color(0xFFA8813A)
val Beige = Color(0xFFF4EFE4)
val Danger = Color(0xFFB3261E)
val Ok = Color(0xFF2E7D32)

private val Light = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3F0),
    onPrimaryContainer = Navy,
    secondary = Gold,
    onSecondary = Color.White,
    secondaryContainer = Beige,
    onSecondaryContainer = Color(0xFF4A3A16),
    background = Color.White,
    onBackground = Color(0xFF1B1F27),
    surface = Color.White,
    onSurface = Color(0xFF1B1F27),
    surfaceVariant = Beige,
    onSurfaceVariant = Color(0xFF5B5F68),
    surfaceContainer = Color(0xFFF7F4EE),
    error = Danger,
    errorContainer = Color(0xFFFBE4E2),
    onErrorContainer = Color(0xFF5C1210),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFC9A55C),
    onPrimary = Color(0xFF1E1606),
    primaryContainer = Color(0xFF2A3354),
    onPrimaryContainer = Color(0xFFE6EAF5),
    secondary = Color(0xFFC9A55C),
    onSecondary = Color(0xFF1E1606),
    secondaryContainer = Color(0xFF2A2618),
    onSecondaryContainer = Color(0xFFEADBB8),
    background = Color(0xFF0F1426),
    onBackground = Color(0xFFE6E8EF),
    surface = Color(0xFF161C33),
    onSurface = Color(0xFFE6E8EF),
    surfaceVariant = Color(0xFF222A45),
    onSurfaceVariant = Color(0xFFB4BACB),
    surfaceContainer = Color(0xFF1A2140),
    error = Color(0xFFF2B8B5),
    errorContainer = Color(0xFF5C1D1A),
    onErrorContainer = Color(0xFFFFDAD6),
)

@Composable
fun ChuongTheme(mode: Int = 0, content: @Composable () -> Unit) {
    val dark = when (mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
