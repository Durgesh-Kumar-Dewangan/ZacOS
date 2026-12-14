package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZacDarkColorScheme = darkColorScheme(
    primary = ZacLime,
    onPrimary = ZacDarkOnAccent,
    primaryContainer = ZacLimeDeep,
    onPrimaryContainer = ZacLime,
    secondary = ZacWhitePill,
    onSecondary = ZacDarkOnAccent,
    secondaryContainer = ZacSurfaceElevated,
    onSecondaryContainer = ZacTextPrimary,
    tertiary = ZacEmerald,
    onTertiary = ZacDarkOnAccent,
    tertiaryContainer = ZacLimeDeep,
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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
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
