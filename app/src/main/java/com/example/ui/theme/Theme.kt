package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TerraCoreColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = VoidCharcoal,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberOnContainer,
    secondary = SteelSecondary,
    onSecondary = VoidCharcoal,
    secondaryContainer = SteelContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = LinkHealthy,
    onTertiary = VoidCharcoal,
    tertiaryContainer = LinkHealthyContainer,
    onTertiaryContainer = LinkHealthy,
    background = VoidCharcoal,
    onBackground = TextPrimary,
    surface = SurfaceArmored,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidCharcoal,
    surfaceContainerLow = SurfaceArmored,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfacePressed,
    surfaceContainerHighest = BorderSteel,
    outline = BorderSteel,
    outlineVariant = BorderHighlight,
    error = CriticalCrimson,
    onError = TextPrimary,
    errorContainer = CriticalContainer,
    onErrorContainer = CriticalCrimson,
)

private val TerraCoreShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun TerraCoreTheme(
    content: @Composable () -> Unit
) {
    // Intentionally dark-first rugged field HUD theme regardless of OS dynamic color.
    MaterialTheme(
        colorScheme = TerraCoreColorScheme,
        typography = AppTypography,
        shapes = TerraCoreShapes,
        content = content
    )
}
