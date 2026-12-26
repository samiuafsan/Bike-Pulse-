package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenHighest = androidx.compose.ui.graphics.Color(0xFF1D414E)

private val BikeCockpitColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = AbyssalBg,
    primaryContainer = CyanMuted,
    onPrimaryContainer = CyanGlow,
    secondary = DeepTeal,
    onSecondary = AbyssalBg,
    secondaryContainer = TealAccentContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalAmber,
    onTertiary = AbyssalBg,
    background = AbyssalBg,
    onBackground = TextPrimary,
    surface = TealSurface,
    onSurface = TextPrimary,
    surfaceVariant = TealSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AbyssalBg,
    surfaceContainerLow = TealSurface,
    surfaceContainer = TealSurfaceElevated,
    surfaceContainerHigh = TealSurfaceHigh,
    surfaceContainerHighest = ColorTokenHighest,
    outline = TealBorder,
    outlineVariant = TealBorderSubtle,
    error = SignalCoral,
    onError = AbyssalBg,
    errorContainer = CoralContainer,
    onErrorContainer = SignalCoral,
)

val BikeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BikeGpsMileageTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BikeCockpitColorScheme,
        typography = Typography,
        shapes = BikeShapes,
        content = content,
    )
}
