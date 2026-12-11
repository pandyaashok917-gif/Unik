package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ViraXDarkColorScheme = darkColorScheme(
    primary = ViraXPurple,
    onPrimary = ViraXTextPrimary,
    primaryContainer = ViraXPurpleDeep,
    onPrimaryContainer = ViraXPurpleGlow,
    secondary = ViraXElectricBlue,
    onSecondary = ViraXBlack,
    secondaryContainer = ViraXBlueDeep,
    onSecondaryContainer = ViraXTextPrimary,
    tertiary = ViraXElectricBlue,
    background = ViraXBlack,
    onBackground = ViraXTextPrimary,
    surface = ViraXSurface,
    onSurface = ViraXTextPrimary,
    surfaceVariant = ViraXSurfaceElevated,
    onSurfaceVariant = ViraXTextSecondary,
    surfaceContainerLow = ViraXSurface,
    surfaceContainer = ViraXSurfaceElevated,
    surfaceContainerHigh = ViraXSurfaceBright,
    outline = ViraXOutline,
    outlineVariant = ViraXOutline,
    error = ViraXError,
    onError = ViraXTextPrimary
)

private val ViraXShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ViraXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ViraXDarkColorScheme,
        typography = ViraXTypography,
        shapes = ViraXShapes,
        content = content
    )
}
