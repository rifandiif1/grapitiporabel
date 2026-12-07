package com.rifandi.antigravitypocket.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0A0E17)
val SurfaceDark = Color(0xFF111827)
val CardDark = Color(0xFF1E293B)
val AccentCyan = Color(0xFF38BDF8)
val AccentPurple = Color(0xFFA855F7)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

private val AntigravityColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = Color(0xFF082F49),
    secondary = AccentPurple,
    onSecondary = Color.White,
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondary
)

@Composable
fun AntigravityTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AntigravityColorScheme,
        content = content
    )
}
