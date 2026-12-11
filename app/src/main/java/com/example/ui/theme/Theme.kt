package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = PulseCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF42111B),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = PulseCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF331B16),
    onSecondaryContainer = Color(0xFFFFDBD2),
    tertiary = PulseCyan,
    onTertiary = Color(0xFF002333),
    background = ObsidianBackground,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = ObsidianOnSurfaceMuted,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2D2D3B),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF3B000B)
)

private val LightColorScheme = lightColorScheme(
    primary = PulseCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E9),
    onPrimaryContainer = Color(0xFF540014),
    secondary = PulseCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEAE4),
    onSecondaryContainer = Color(0xFF4D1405),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = AlabasterBackground,
    onBackground = AlabasterOnSurface,
    surface = AlabasterSurface,
    onSurface = AlabasterOnSurface,
    surfaceVariant = AlabasterSurfaceContainer,
    onSurfaceVariant = AlabasterOnSurfaceMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AlabasterBackground,
    surfaceContainer = AlabasterSurfaceContainer,
    surfaceContainerHigh = AlabasterSurfaceHigh,
    surfaceContainerHighest = Color(0xFFDCE0EC),
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineVariant,
    error = Color(0xFFD92638),
    onError = Color.White
)

private val StreamPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StreamPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StreamPulseTypography,
        shapes = StreamPulseShapes,
        content = content
    )
}
