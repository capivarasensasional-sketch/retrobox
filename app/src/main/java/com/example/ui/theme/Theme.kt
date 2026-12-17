package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RetroboxDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = RetroTextPrimary,
    primaryContainer = NeonPurpleDeep,
    onPrimaryContainer = IceBlue,
    secondary = NeonBlue,
    onSecondary = VoidBlack,
    secondaryContainer = NeonBlueDeep,
    onSecondaryContainer = IceBlueSoft,
    tertiary = IceBlue,
    onTertiary = VoidBlack,
    tertiaryContainer = NeonMagentaDeep,
    onTertiaryContainer = IceBlueSoft,
    background = VoidBlack,
    onBackground = RetroTextPrimary,
    surface = RetroSurface,
    onSurface = RetroTextPrimary,
    surfaceVariant = RetroSurfaceHigh,
    onSurfaceVariant = RetroTextSecondary,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = RetroSurface,
    surfaceContainerHigh = RetroSurfaceHigh,
    surfaceContainerHighest = RetroSurfaceHighest,
    outline = RetroBorderSubtle,
    outlineVariant = RetroSurfaceHighest,
    error = StatusRed,
    onError = RetroTextPrimary
)

val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RetroboxTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RetroboxDarkColorScheme,
        typography = RetroTypography,
        shapes = RetroShapes,
        content = content
    )
}
