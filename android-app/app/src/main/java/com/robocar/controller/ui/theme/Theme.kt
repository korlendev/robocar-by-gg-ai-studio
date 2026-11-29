package com.robocar.controller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgCanvas = Color(0xFF06080D)
val SurfacePanel = Color(0xFF0C111A)
val SurfaceElevated = Color(0xFF101826)
val AccentCyan = Color(0xFF00E5FF)
val AccentIndigo = Color(0xFF818CF8)
val StatusEmerald = Color(0xFF10F5A0)
val StatusAmber = Color(0xFFFFB020)
val SafetyCrimson = Color(0xFFE11D48)
val BorderSlate = Color(0xFF1E293B)

private val RobocarDarkScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = BgCanvas,
    secondary = AccentIndigo,
    background = BgCanvas,
    onBackground = Color(0xFFF1F5F9),
    surface = SurfacePanel,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    error = SafetyCrimson,
    onError = Color.White,
    outline = BorderSlate
)

@Composable
fun RobocarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RobocarDarkScheme,
        content = content
    )
}
