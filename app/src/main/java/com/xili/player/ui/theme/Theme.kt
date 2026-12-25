package com.xili.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val XiliGreen = Color(0xFF00843D)
val XiliGreenLight = Color(0xFF2FBF71)
val XiliGreenDark = Color(0xFF005C2A)
val Background = Color(0xFF0B0F0E)
val Surface = Color(0xFF141A17)
val SurfaceCard = Color(0xFF1C2420)
val TextPrimary = Color(0xFFF2F5F3)
val TextSecondary = Color(0xFF9AA8A0)
val GoldAccent = Color(0xFFD9A441)

private val XiliColorScheme = darkColorScheme(
    primary = XiliGreenLight,
    onPrimary = Color.White,
    primaryContainer = XiliGreenDark,
    onPrimaryContainer = Color.White,
    secondary = GoldAccent,
    onSecondary = Color.Black,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
)

@Composable
fun XiliTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = XiliColorScheme,
        content = content
    )
}
