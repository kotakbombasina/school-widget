package ru.schoolvidget.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFFEEF2FA)
val InkSoft = Color(0xFFC9D1E0)
val Muted = Color(0xFF8B96AB)
val Dim = Color(0xFF76839B)
val Faint = Color(0xFF5F6C82)
val Accent = Color(0xFF9DB4FF)
val AccentDeep = Color(0xFF6D8CFF)
val Bg = Color(0xFF0B0F16)
val Surface1 = Color(0xFF151B27)
val Surface2 = Color(0xFF1E2636)

private val Colors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF0B1020),
    secondary = AccentDeep,
    background = Bg,
    onBackground = Ink,
    surface = Surface1,
    onSurface = Ink,
    surfaceVariant = Surface2,
    onSurfaceVariant = Muted,
    outline = Color(0xFF2A3346),
)

@Composable
fun SchoolVidgetTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
