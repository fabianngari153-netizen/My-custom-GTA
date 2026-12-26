package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SolanaDarkColorScheme = darkColorScheme(
    primary = NeonCoral,
    onPrimary = IvoryLight,
    primaryContainer = TwilightCard,
    onPrimaryContainer = NeonCoralSoft,
    secondary = ElectricTurquoise,
    onSecondary = TwilightNight,
    secondaryContainer = TwilightSurface,
    onSecondaryContainer = ElectricTurquoise,
    tertiary = SunsetAmber,
    onTertiary = TwilightNight,
    background = TwilightNight,
    onBackground = IvoryLight,
    surface = TwilightDeep,
    onSurface = IvoryLight,
    surfaceVariant = TwilightCard,
    onSurfaceVariant = MistLavender,
    outline = TwilightOutline,
    error = AlertRed,
    onError = IvoryLight
)

val SolanaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun SolanaDriftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SolanaDarkColorScheme,
        typography = SolanaTypography,
        shapes = SolanaShapes,
        content = content
    )
}
