package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WristTvColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OledBlack,
    primaryContainer = CharcoalElevated,
    onPrimaryContainer = TextPrimary,
    secondary = BroadcastCrimson,
    onSecondary = TextPrimary,
    secondaryContainer = ObsidianSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = AmberSignal,
    onTertiary = OledBlack,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    error = BroadcastCrimson,
    onError = TextPrimary
)

@Composable
fun WristTvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WristTvColorScheme,
        typography = WristTvTypography,
        content = content
    )
}
