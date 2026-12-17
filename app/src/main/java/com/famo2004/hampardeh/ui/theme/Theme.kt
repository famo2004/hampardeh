package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val BrandBlue = Color(0xFF2563EB)
val BrandIndigo = Color(0xFF4F46E5)
val BrandPurple = Color(0xFF7C3AED)
val BrandViolet = Color(0xFF9333EA)
val BrandCyan = Color(0xFF06B6D4)

fun brandGradient(start: Color = BrandBlue, end: Color = BrandPurple): Brush =
    Brush.linearGradient(listOf(start, BrandIndigo, end))

private val LightColors = lightColorScheme(
    primary = Color(0xFF3B4FE8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E8FF),
    onPrimaryContainer = Color(0xFF0F1B66),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFE5FF),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF083344),
    background = Color(0xFFF6F7FF),
    onBackground = Color(0xFF111527),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111527),
    surfaceVariant = Color(0xFFE9EBF7),
    onSurfaceVariant = Color(0xFF4B5168),
    outline = Color(0xFF7B8199),
    outlineVariant = Color(0xFFD5D9EC),
    error = Color(0xFFD92D4A),
    onError = Color.White,
    errorContainer = Color(0xFFFFE1E6),
    onErrorContainer = Color(0xFF5C0014)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DB2FF),
    onPrimary = Color(0xFF0B1B6B),
    primaryContainer = Color(0xFF2B3BB8),
    onPrimaryContainer = Color(0xFFE3E8FF),
    secondary = Color(0xFFC9B0FF),
    onSecondary = Color(0xFF35127A),
    secondaryContainer = Color(0xFF4E259E),
    onSecondaryContainer = Color(0xFFEFE5FF),
    tertiary = Color(0xFF67E8F9),
    onTertiary = Color(0xFF00363F),
    tertiaryContainer = Color(0xFF0E4F5C),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = Color(0xFF070B18),
    onBackground = Color(0xFFE6E9F7),
    surface = Color(0xFF101528),
    onSurface = Color(0xFFE6E9F7),
    surfaceVariant = Color(0xFF1B2238),
    onSurfaceVariant = Color(0xFFB7BED8),
    outline = Color(0xFF8892B0),
    outlineVariant = Color(0xFF2A3350),
    error = Color(0xFFFF8A9B),
    onError = Color(0xFF5C0014),
    errorContainer = Color(0xFF6B1024),
    onErrorContainer = Color(0xFFFFE1E6)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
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
