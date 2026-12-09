package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PaprGoLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavySoft,
    onPrimaryContainer = Color.White,
    secondary = ActionOrange,
    onSecondary = NavyDeep,
    secondaryContainer = ActionOrangeSoft,
    onSecondaryContainer = NavyPrimary,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessGreenSoft,
    onTertiaryContainer = DarkGreenCollected,
    background = SurfaceBackground,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedSoft,
    onErrorContainer = ErrorRed
)

val PaprGoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PaprGoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PaprGoLightColorScheme,
        typography = PaprGoTypography,
        shapes = PaprGoShapes,
        content = content
    )
}
