package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DaylightColorScheme = lightColorScheme(
    primary = SlateNavy900,
    onPrimary = Color.White,
    primaryContainer = SlateDivider,
    onPrimaryContainer = SlateNavy950,
    secondary = SafetyOrange700,
    onSecondary = Color.White,
    secondaryContainer = SafetyOrange100,
    onSecondaryContainer = SafetyOrange700,
    tertiary = AmberWarning700,
    onTertiary = Color.White,
    tertiaryContainer = AmberWarning100,
    onTertiaryContainer = AmberWarning700,
    background = ConcreteCanvas,
    onBackground = SlateNavy950,
    surface = SurfaceWhite,
    onSurface = SlateNavy950,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = SlateGray600,
    outline = SlateBorder,
    outlineVariant = SlateDivider,
    error = CrimsonError700,
    onError = Color.White,
    errorContainer = CrimsonError100,
    onErrorContainer = CrimsonError700
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SantiyeProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DaylightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
