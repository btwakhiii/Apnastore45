package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ApnaLightColorScheme = lightColorScheme(
    primary = ApnaGreen,
    onPrimary = Color.White,
    primaryContainer = ApnaGreenSoft,
    onPrimaryContainer = ApnaGreenDark,
    secondary = ApnaYellow,
    onSecondary = ApnaInk,
    secondaryContainer = ApnaYellowTint,
    onSecondaryContainer = ApnaInk,
    tertiary = ApnaDiscountBlue,
    onTertiary = Color.White,
    tertiaryContainer = ApnaDiscountBlueSoft,
    onTertiaryContainer = ApnaDiscountBlue,
    background = ApnaBackground,
    onBackground = ApnaInk,
    surface = ApnaSurface,
    onSurface = ApnaInk,
    surfaceVariant = ApnaCardStage,
    onSurfaceVariant = ApnaInkMuted,
    outline = ApnaBorder,
    outlineVariant = ApnaBorder,
    error = ApnaDanger,
    onError = Color.White,
    errorContainer = ApnaDangerSoft,
    onErrorContainer = ApnaDanger
)

val ApnaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ApnaStoreTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ApnaLightColorScheme,
        typography = Typography,
        shapes = ApnaShapes,
        content = content
    )
}
