package com.rusevluka.nightlog.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColorOutlineSubtle = Color(0xFF253159)

private val NightColorScheme = darkColorScheme(
    primary = StarlightPeriwinkle,
    onPrimary = NightBackground,
    primaryContainer = DeepIndigoContainer,
    onPrimaryContainer = OnDeepIndigo,
    secondary = WarmAmber,
    onSecondary = NightBackground,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = WarmAmber,
    tertiary = CalmTeal,
    onTertiary = NightBackground,
    tertiaryContainer = CalmTealContainer,
    onTertiaryContainer = CalmTeal,
    background = NightBackground,
    onBackground = TextPrimary,
    surface = NightSurface,
    onSurface = TextPrimary,
    surfaceVariant = NightSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceElevated,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = NightSurfaceHigh,
    outline = NightOutline,
    outlineVariant = ColorOutlineSubtle,
    error = SoftRose,
    onError = NightBackground,
    errorContainer = SoftRoseContainer,
    onErrorContainer = SoftRose
)

@Composable
fun NightLogTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NightColorScheme,
        typography = NightLogTypography,
        content = content
    )
}
