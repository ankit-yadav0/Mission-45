package com.ankit.mission90.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0B1120)
val BgSurface = Color(0xFF111827)
val CardBg = Color(0xFF162033)
val CardElevated = Color(0xFF1D2A42)
val BorderColor = Color(0xFF263552)
val TextPrimary = Color(0xFFF1F5F9)
val TextMuted = Color(0xFF94A3B8)

val AccentGreen = Color(0xFF10B981)
val AccentAmber = Color(0xFFF59E0B)
val AccentBlue = Color(0xFF38BDF8)
val AccentPurple = Color(0xFFA78BFA)
val AccentPink = Color(0xFFF472B6)
val AccentRed = Color(0xFFEF4444)

private val MissionColorScheme = darkColorScheme(
    primary = AccentGreen,
    onPrimary = Color(0xFF052E16),
    secondary = AccentBlue,
    tertiary = AccentAmber,
    background = BgDark,
    onBackground = TextPrimary,
    surface = CardBg,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextMuted,
    outline = BorderColor,
    error = AccentRed
)

@Composable
fun Mission90Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MissionColorScheme,
        content = content
    )
}
