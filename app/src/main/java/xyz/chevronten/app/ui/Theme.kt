package xyz.chevronten.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF7CFF6B)
val GreenDark = Color(0xFF163A14)
val Bg = Color(0xFF0A0E0B)
val Bg2 = Color(0xFF111813)
val Bg3 = Color(0xFF18211A)
val Line = Color(0xFF243026)
val Mute = Color(0xFF9AA89C)
val Gold = Color(0xFFE0A84F)
val Red = Color(0xFFFF6B6B)
val Sky = Color(0xFF5FD3FF)
val Purple = Color(0xFFD4C5FF)

private val Scheme = darkColorScheme(
    primary = Green, onPrimary = Color(0xFF06210A), primaryContainer = GreenDark, onPrimaryContainer = Green,
    secondary = Sky, onSecondary = Color(0xFF02202B), tertiary = Gold,
    background = Bg, onBackground = Color(0xFFE8EFE9), surface = Bg2, onSurface = Color(0xFFE8EFE9),
    surfaceVariant = Bg3, onSurfaceVariant = Mute, surfaceContainer = Bg2, surfaceContainerHigh = Bg3,
    surfaceContainerLow = Bg2, surfaceContainerHighest = Bg3, outline = Line, outlineVariant = Line,
    error = Red, onError = Color.Black,
)

@Composable
fun ChevronTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, content = content)
