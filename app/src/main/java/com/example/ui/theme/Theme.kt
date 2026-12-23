package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OmegaColorScheme = darkColorScheme(
    primary = OmegaVioletBright,
    onPrimary = OmegaTextPrimary,
    primaryContainer = OmegaViolet,
    onPrimaryContainer = OmegaTextPrimary,
    secondary = OmegaSuccess,
    onSecondary = OmegaVoidBg,
    tertiary = OmegaCrownGold,
    onTertiary = OmegaObsidianText,
    background = OmegaVoidBg,
    onBackground = OmegaTextPrimary,
    surface = OmegaGlassCard,
    onSurface = OmegaTextPrimary,
    surfaceVariant = OmegaGlassCardElevated,
    onSurfaceVariant = OmegaTextSecondary,
    outline = OmegaGlassBorder,
    outlineVariant = OmegaGlassBorderViolet,
    error = OmegaError,
    onError = OmegaTextPrimary
)

val OmegaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OmegaColorScheme,
        typography = Typography,
        shapes = OmegaShapes,
        content = content
    )
}
