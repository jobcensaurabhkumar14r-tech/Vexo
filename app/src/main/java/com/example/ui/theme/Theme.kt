package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = VexoEmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = VexoEmeraldContainer,
    onPrimaryContainer = VexoOnEmeraldContainer,
    secondary = VexoSolarBlue,
    onSecondary = Color.White,
    secondaryContainer = VexoSolarBlueContainer,
    onSecondaryContainer = VexoOnSolarBlueContainer,
    tertiary = VexoSolarAmber,
    onTertiary = Color.White,
    tertiaryContainer = VexoSolarAmberContainer,
    onTertiaryContainer = VexoOnSolarAmberContainer,
    background = VexoSurfaceLight,
    onBackground = VexoOnSurfaceLight,
    surface = VexoSurfaceLight,
    onSurface = VexoOnSurfaceLight,
    surfaceContainerLowest = VexoSurfaceCardLight,
    surfaceContainerLow = VexoSurfaceCardLight,
    surfaceContainer = VexoSurfaceCardLight,
    surfaceContainerHigh = VexoSurfaceVariantLight,
    surfaceVariant = VexoSurfaceVariantLight,
    onSurfaceVariant = VexoOnSurfaceVariantLight,
    outline = VexoOutlineLight,
    error = VexoError,
    onError = Color.White,
    errorContainer = VexoErrorContainer,
    onErrorContainer = VexoOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = VexoEmeraldPrimaryDark,
    onPrimary = VexoOnEmeraldDark,
    primaryContainer = VexoEmeraldContainerDark,
    onPrimaryContainer = VexoOnEmeraldContainerDark,
    secondary = VexoSolarBlueDark,
    onSecondary = VexoOnSolarBlueDark,
    secondaryContainer = VexoSolarBlueContainerDark,
    onSecondaryContainer = VexoOnSolarBlueContainerDark,
    tertiary = VexoSolarAmberDark,
    onTertiary = VexoOnSolarAmberDark,
    tertiaryContainer = VexoSolarAmberContainerDark,
    onTertiaryContainer = VexoOnSolarAmberContainerDark,
    background = VexoSurfaceDark,
    onBackground = VexoOnSurfaceDark,
    surface = VexoSurfaceDark,
    onSurface = VexoOnSurfaceDark,
    surfaceContainerLowest = VexoSurfaceDark,
    surfaceContainerLow = VexoSurfaceCardDark,
    surfaceContainer = VexoSurfaceCardDark,
    surfaceContainerHigh = VexoSurfaceVariantDark,
    surfaceVariant = VexoSurfaceVariantDark,
    onSurfaceVariant = VexoOnSurfaceVariantDark,
    outline = VexoOutlineDark,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val VexoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VexoAdminTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = VexoShapes,
        content = content
    )
}
