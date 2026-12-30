package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MetroDarkColorScheme = darkColorScheme(
    primary = MetroOrange,
    onPrimary = CrispWhite,
    primaryContainer = MetroOrangeDark,
    onPrimaryContainer = CrispWhite,
    secondary = PowerCyan,
    onSecondary = SlateInk,
    secondaryContainer = TransitBlue,
    onSecondaryContainer = CrispWhite,
    tertiary = CoinGold,
    onTertiary = SlateInk,
    background = SlateInk,
    onBackground = CrispWhite,
    surface = SlateSurface,
    onSurface = CrispWhite,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = MutedSilver,
    outline = SlateBorder,
    error = DangerRed,
    onError = CrispWhite
)

private val MetroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MetroDarkColorScheme,
        typography = Typography,
        shapes = MetroShapes,
        content = content
    )
}
