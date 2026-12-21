package com.antigem.applock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LiquidScheme = darkColorScheme(
    primary = GlassAccent,
    onPrimary = Color(0xFF06202A),
    primaryContainer = GlassSurfaceStrong,
    onPrimaryContainer = GlassText,
    secondary = GlassAccent2,
    onSecondary = Color(0xFF141A2E),
    secondaryContainer = GlassSurface,
    onSecondaryContainer = GlassText,
    tertiary = GlassMint,
    onTertiary = Color(0xFF0A2518),
    background = GlassBgBottom,
    onBackground = GlassText,
    surface = GlassBgMid,
    onSurface = GlassText,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = GlassTextMuted,
    outline = GlassBorder,
    outlineVariant = GlassBorderStrong,
    error = GlassDanger,
    onError = Color(0xFF3A0907),
    inverseSurface = Color(0xFFF4F8FF),
    inverseOnSurface = Color(0xFF101723),
)

@Composable
fun AppLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LiquidScheme,
        typography = Typography,
        content = content
    )
}
