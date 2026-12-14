package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZacDarkColorScheme = darkColorScheme(
    primary = ZacCyan,
    onPrimary = ZacBgPrimary,
    primaryContainer = ZacBlue.copy(alpha = 0.22f),
    onPrimaryContainer = ZacCyan,
    secondary = ZacViolet,
    onSecondary = ZacTextPrimary,
    secondaryContainer = ZacViolet.copy(alpha = 0.22f),
    onSecondaryContainer = ZacTextPrimary,
    tertiary = ZacEmerald,
    onTertiary = ZacBgPrimary,
    tertiaryContainer = ZacEmerald.copy(alpha = 0.18f),
    onTertiaryContainer = ZacEmerald,
    background = ZacBgPrimary,
    onBackground = ZacTextPrimary,
    surface = ZacBgSecondary,
    onSurface = ZacTextPrimary,
    surfaceVariant = ZacSurface,
    onSurfaceVariant = ZacTextSecondary,
    outline = ZacBorder,
    outlineVariant = ZacBorderGlow,
    error = ZacCrimson,
    onError = ZacTextPrimary
)

val ZacShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ZacOSTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZacDarkColorScheme,
        typography = Typography,
        shapes = ZacShapes,
        content = content
    )
}
