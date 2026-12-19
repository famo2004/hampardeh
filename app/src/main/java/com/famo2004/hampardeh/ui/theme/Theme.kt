package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Classic cinema palette: deep charcoal, warm gold and cream.
val BrandBlue = Color(0xFFC9A24B)
val BrandIndigo = Color(0xFF8E6B24)
val BrandPurple = Color(0xFF6B4E1C)
val BrandViolet = Color(0xFFD9B86A)
val BrandCyan = Color(0xFF8C9A8E)

val ClassicGold = Color(0xFFE4C47E)
val ClassicGoldDim = Color(0xFF9C7A35)
val ClassicBg = Color(0xFF0B0B0D)
val ClassicSurface = Color(0xFF151416)
val ClassicCream = Color(0xFFF7F3EA)

fun brandGradient(start: Color = BrandBlue, end: Color = BrandPurple): Brush =
    Brush.linearGradient(listOf(start, BrandIndigo, end))

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE4C47E),
    onPrimary = Color(0xFF241A06),
    primaryContainer = Color(0xFF3B2D12),
    onPrimaryContainer = Color(0xFFF8E9C8),
    secondary = Color(0xFFB9A27A),
    onSecondary = Color(0xFF241D10),
    secondaryContainer = Color(0xFF2E281E),
    onSecondaryContainer = Color(0xFFEFE3CC),
    tertiary = Color(0xFF9FB3A8),
    onTertiary = Color(0xFF0E1F18),
    tertiaryContainer = Color(0xFF22352C),
    onTertiaryContainer = Color(0xFFD8EBE0),
    background = Color(0xFF0B0B0D),
    onBackground = Color(0xFFF7F3EA),
    surface = Color(0xFF151416),
    onSurface = Color(0xFFF7F3EA),
    surfaceVariant = Color(0xFF232124),
    onSurfaceVariant = Color(0xFFCFC7B8),
    outline = Color(0xFF8E8678),
    outlineVariant = Color(0xFF3B3630),
    error = Color(0xFFE57373),
    onError = Color(0xFF3A0808),
    errorContainer = Color(0xFF5C1616),
    onErrorContainer = Color(0xFFFFD9D9)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun AppTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
