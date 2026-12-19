package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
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
    onBackground = Color.White,
    surface = Color(0xFF101528),
    onSurface = Color.White,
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
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // The whole app is a cinema-style dark UI; always use the dark palette so every
    // label stays white and readable regardless of the phone's light/dark setting.
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
