package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SolidCadDarkColorScheme = darkColorScheme(
    primary = CadCyanPrimary,
    onPrimary = Color(0xFF041E2B),
    primaryContainer = CadCyanContainer,
    onPrimaryContainer = CadOnCyanContainer,
    secondary = CadAmberSecondary,
    onSecondary = Color(0xFF281800),
    secondaryContainer = CadAmberContainer,
    onSecondaryContainer = CadOnAmberContainer,
    tertiary = CadEmeraldTertiary,
    onTertiary = Color(0xFF03210F),
    background = CadBgDeep,
    onBackground = CadTextPrimary,
    surface = CadSurfaceBase,
    onSurface = CadTextPrimary,
    surfaceVariant = CadSurfaceElevated,
    onSurfaceVariant = CadTextSecondary,
    surfaceContainerLowest = CadBgDeep,
    surfaceContainerLow = CadSurfaceBase,
    surfaceContainer = CadSurfaceElevated,
    surfaceContainerHigh = CadSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2D3C54),
    outline = CadBorderSubtle,
    outlineVariant = Color(0xFF1F2B3D),
    error = CadErrorRed,
    onError = Color.White
)

private val SolidCadShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun SolidCadTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SolidCadDarkColorScheme,
        typography = SolidCadTypography,
        shapes = SolidCadShapes,
        content = content
    )
}
