package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BarberiaDarkColorScheme = darkColorScheme(
    primary = BarberiaPalette.CrimsonPrimary,
    onPrimary = BarberiaPalette.PureWhite,
    primaryContainer = BarberiaPalette.CrimsonContainer,
    onPrimaryContainer = BarberiaPalette.PureWhite,
    secondary = BarberiaPalette.WhatsAppGreen,
    onSecondary = BarberiaPalette.ObsidianBg,
    secondaryContainer = BarberiaPalette.WhatsAppDark,
    onSecondaryContainer = BarberiaPalette.WhatsAppGreen,
    tertiary = BarberiaPalette.StarGold,
    onTertiary = BarberiaPalette.ObsidianBg,
    background = BarberiaPalette.ObsidianBg,
    onBackground = BarberiaPalette.PureWhite,
    surface = BarberiaPalette.CharcoalSurface,
    onSurface = BarberiaPalette.PureWhite,
    surfaceVariant = BarberiaPalette.CharcoalCard,
    onSurfaceVariant = BarberiaPalette.TextSecondary,
    surfaceContainerLowest = BarberiaPalette.ObsidianBg,
    surfaceContainerLow = BarberiaPalette.CharcoalSurface,
    surfaceContainer = BarberiaPalette.CharcoalCard,
    surfaceContainerHigh = BarberiaPalette.CharcoalElevated,
    outline = BarberiaPalette.BorderSubtle,
    outlineVariant = BarberiaPalette.BorderSubtle,
    error = BarberiaPalette.StatusCancelled,
    onError = BarberiaPalette.PureWhite,
    errorContainer = BarberiaPalette.StatusCancelledBg,
    onErrorContainer = BarberiaPalette.PureWhite
)

private val BarberiaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BarberiaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BarberiaDarkColorScheme,
        typography = BarberiaTypography,
        shapes = BarberiaShapes,
        content = content
    )
}
