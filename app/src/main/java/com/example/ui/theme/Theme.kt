package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberDarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = CyberBackground,
    primaryContainer = CyberCyanContainer,
    onPrimaryContainer = CyberCyan,
    secondary = CyberNeonGreen,
    onSecondary = CyberBackground,
    secondaryContainer = CyberGreenContainer,
    onSecondaryContainer = CyberNeonGreen,
    tertiary = CyberAmber,
    onTertiary = CyberBackground,
    tertiaryContainer = CyberAmberContainer,
    onTertiaryContainer = CyberAmber,
    background = CyberBackground,
    onBackground = CyberTextPrimary,
    surface = CyberSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = CyberTextSecondary,
    surfaceContainerLowest = CyberBackground,
    surfaceContainerLow = CyberSurface,
    surfaceContainer = CyberSurfaceElevated,
    surfaceContainerHigh = CyberSurfaceHigh,
    outline = CyberBorder,
    outlineVariant = CyberBorderGlow,
    error = CyberError,
    onError = CyberBackground,
    errorContainer = CyberErrorContainer,
    onErrorContainer = CyberError
)

private val CyberShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TechSoporteTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = TechSoporteTypography,
        shapes = CyberShapes,
        content = content
    )
}
