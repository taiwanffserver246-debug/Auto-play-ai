package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AxionDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidBlack,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = NeonCyan,
    secondary = NeonViolet,
    onSecondary = TextPrimary,
    secondaryContainer = NeonVioletContainer,
    onSecondaryContainer = NeonVioletBright,
    tertiary = ElectricMagenta,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianCardHigh,
    outline = HairlineBorder,
    outlineVariant = ObsidianCardHigh,
    error = CrimsonError,
    onError = VoidBlack,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

val AxionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AxionPianoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AxionDarkColorScheme,
        typography = AxionTypography,
        shapes = AxionShapes,
        content = content
    )
}
