package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF6C4CE0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DEFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFFD93A72),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E3),
    onSecondaryContainer = Color(0xFF3E0018),
    tertiary = Color(0xFF2E8B8B),
    onTertiary = Color.White,
    background = Color(0xFFFDFBFF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFFDFBFF),
    onSurface = Color(0xFF1C1B20),
    surfaceVariant = Color(0xFFEAE6F0),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF7A757F),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC9B8FF),
    onPrimary = Color(0xFF2B1A6B),
    primaryContainer = Color(0xFF45309E),
    onPrimaryContainer = Color(0xFFE7DEFF),
    secondary = Color(0xFFFFB1C7),
    onSecondary = Color(0xFF66002B),
    secondaryContainer = Color(0xFF8B1245),
    onSecondaryContainer = Color(0xFFFFD9E3),
    tertiary = Color(0xFF86D6D6),
    onTertiary = Color(0xFF003737),
    background = Color(0xFF121016),
    onBackground = Color(0xFFE8E1EA),
    surface = Color(0xFF121016),
    onSurface = Color(0xFFE8E1EA),
    surfaceVariant = Color(0xFF2A2733),
    onSurfaceVariant = Color(0xFFCBC4D0),
    outline = Color(0xFF958F9A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
