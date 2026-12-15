package ru.schoolvidget.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import ru.schoolvidget.data.Subject

@Immutable
data class AppColors(
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val dim: Color,
    val faint: Color,
    val accent: Color,
    val accentDeep: Color,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
)

private val DarkColors = AppColors(
    ink = Color(0xFFEEF2FA),
    inkSoft = Color(0xFFC9D1E0),
    muted = Color(0xFF8B96AB),
    dim = Color(0xFF76839B),
    faint = Color(0xFF5F6C82),
    accent = Color(0xFF9DB4FF),
    accentDeep = Color(0xFF6D8CFF),
    bg = Color(0xFF0B0F16),
    surface = Color(0xFF151B27),
    surface2 = Color(0xFF1E2636),
)

private fun lightColors(accent: Color): AppColors = AppColors(
    ink = Color(0xFF16202E),
    inkSoft = Color(0xFF35435A),
    muted = Color(0xFF66748A),
    dim = Color(0xFF8593A8),
    faint = Color(0xFFA3AFC0),
    accent = darken(accent, 0.68f),
    accentDeep = darken(accent, 0.55f),
    bg = Color(0xFFF4F6FB),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE9EEF7),
)

private fun darkColors(accent: Color): AppColors = DarkColors.copy(
    accent = accent,
    accentDeep = darken(accent, 0.85f),
)

private fun darken(color: Color, factor: Float): Color = Color(
    red = color.red * factor,
    green = color.green * factor,
    blue = color.blue * factor,
    alpha = color.alpha,
)

val LocalAppColors = staticCompositionLocalOf { DarkColors }

val Ink: Color
    @Composable get() = LocalAppColors.current.ink

val InkSoft: Color
    @Composable get() = LocalAppColors.current.inkSoft

val Muted: Color
    @Composable get() = LocalAppColors.current.muted

val Dim: Color
    @Composable get() = LocalAppColors.current.dim

val Faint: Color
    @Composable get() = LocalAppColors.current.faint

val Accent: Color
    @Composable get() = LocalAppColors.current.accent

val AccentDeep: Color
    @Composable get() = LocalAppColors.current.accentDeep

val Bg: Color
    @Composable get() = LocalAppColors.current.bg

val Surface1: Color
    @Composable get() = LocalAppColors.current.surface

val Surface2: Color
    @Composable get() = LocalAppColors.current.surface2

val Subject.title: String
    @Composable
    get() = stringResource(titleRes)

@Composable
fun SchoolVidgetTheme(
    accent: Int = 0xFF9DB4FF.toInt(),
    light: Boolean = false,
    content: @Composable () -> Unit,
) {
    val accentColor = Color(accent)
    val colors = if (light) lightColors(accentColor) else darkColors(accentColor)

    val scheme = if (light) {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surface2,
            onSurfaceVariant = colors.muted,
            outline = Color(0xFFD3DBE8),
        )
    } else {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = Color(0xFF0B1020),
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surface2,
            onSurfaceVariant = colors.muted,
            outline = Color(0xFF2A3346),
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
