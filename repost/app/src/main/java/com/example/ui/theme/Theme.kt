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

private val RpostDarkColorScheme = darkColorScheme(
    primary = RpostVioletLight,
    onPrimary = Color(0xFF1B0942),
    primaryContainer = RpostVioletContainerDark,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = RpostCyanLight,
    onSecondary = Color(0xFF042430),
    secondaryContainer = RpostCyanContainerDark,
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = RpostIndigo,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = ErrorRed,
    onError = Color.White
)

private val RpostLightColorScheme = lightColorScheme(
    primary = RpostViolet,
    onPrimary = Color.White,
    primaryContainer = RpostVioletContainerLight,
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = RpostCyan,
    onSecondary = Color.White,
    secondaryContainer = RpostCyanContainerLight,
    onSecondaryContainer = Color(0xFF083344),
    tertiary = RpostIndigo,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = ErrorRed,
    onError = Color.White
)

val RpostShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RpostTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RpostDarkColorScheme else RpostLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RpostTypography,
        shapes = RpostShapes,
        content = content
    )
}
