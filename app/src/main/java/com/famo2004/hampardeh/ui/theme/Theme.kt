package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Original blue/purple identity restored; theme chooser only changes palette if the user picks one.
val BrandBlue = Color(0xFF3B82F6)
val BrandIndigo = Color(0xFF4F46E5)
val BrandPurple = Color(0xFF7C3AED)
val BrandViolet = Color(0xFF9333EA)
val BrandCyan = Color(0xFF06B6D4)

fun brandGradient(start: Color = BrandBlue, end: Color = BrandPurple): Brush =
    Brush.linearGradient(listOf(start, BrandIndigo, end))

/** Gradient that follows the theme the user picked in Settings. */
@Composable
fun themeGradient(start: Color? = null, end: Color? = null): Brush {
    val c = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(
            start ?: c.primary,
            c.tertiary,
            end ?: c.secondary
        )
    )
}

/** Colourful app background derived from the active theme. */
@Composable
fun themeBackgroundBrush(strength: Float = 1f): Brush {
    val c = MaterialTheme.colorScheme
    return Brush.verticalGradient(
        listOf(
            c.background,
            c.primary.copy(alpha = (0.16f * strength).coerceIn(0f, 0.5f)),
            c.secondary.copy(alpha = (0.14f * strength).coerceIn(0f, 0.5f)),
            c.tertiary.copy(alpha = (0.08f * strength).coerceIn(0f, 0.35f)),
            c.background
        )
    )
}

data class WmtTheme(val id: Int, val name: String, val colors: androidx.compose.material3.ColorScheme)

private fun scheme(
    primary: Color, onPrimary: Color, primaryContainer: Color, onPrimaryContainer: Color,
    secondary: Color, onSecondary: Color, secondaryContainer: Color, onSecondaryContainer: Color,
    tertiary: Color, onTertiary: Color, background: Color, surface: Color, surfaceVariant: Color,
    onSurfaceVariant: Color, outline: Color, outlineVariant: Color, error: Color = Color(0xFFFF8A9B)
) = darkColorScheme(
    primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
    secondary = secondary, onSecondary = onSecondary, secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary, onTertiary = onTertiary, tertiaryContainer = background, onTertiaryContainer = Color.White,
    background = background, onBackground = Color.White, surface = surface, onSurface = Color.White,
    surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant, outline = outline, outlineVariant = outlineVariant,
    error = error, onError = Color(0xFF3A0808), errorContainer = Color(0xFF5C1616), onErrorContainer = Color(0xFFFFD9D9)
)

val WmtThemes: List<WmtTheme> = listOf(
    WmtTheme(
        0, "آبی-بنفش",
        scheme(
            Color(0xFF9DB2FF), Color(0xFF0B1B6B), Color(0xFF2B3BB8), Color(0xFFE3E8FF),
            Color(0xFFC9B0FF), Color(0xFF35127A), Color(0xFF4E259E), Color(0xFFEFE5FF),
            Color(0xFF67E8F9), Color(0xFF00363F), Color(0xFF070B18), Color(0xFF101528), Color(0xFF1B2238),
            Color(0xFFE6E9F7), Color(0xFF8892B0), Color(0xFF2A3350)
        )
    ),
    WmtTheme(
        1, "نئون آبی",
        scheme(
            Color(0xFF38BDF8), Color(0xFF06263A), Color(0xFF0C4A6E), Color(0xFFE0F2FE),
            Color(0xFF818CF8), Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFFE0E7FF),
            Color(0xFF22D3EE), Color(0xFF083344), Color(0xFF050B14), Color(0xFF0B1624), Color(0xFF15263A),
            Color(0xFFE2F1FF), Color(0xFF7DD3FC), Color(0xFF1E3A5F)
        )
    ),
    WmtTheme(
        2, "زمردی",
        scheme(
            Color(0xFF6EE7B7), Color(0xFF052E22), Color(0xFF065F46), Color(0xFFD1FAE5),
            Color(0xFFA7F3D0), Color(0xFF064E3B), Color(0xFF047857), Color(0xFFD1FAE5),
            Color(0xFFFDE68A), Color(0xFF3B2F05), Color(0xFF06120E), Color(0xFF0D1F18), Color(0xFF173329),
            Color(0xFFE5FFF3), Color(0xFF6EE7B7), Color(0xFF1E4D3B)
        )
    ),
    WmtTheme(
        3, "یاقوتی",
        scheme(
            Color(0xFFFDA4AF), Color(0xFF4C0519), Color(0xFF9F1239), Color(0xFFFFE4E6),
            Color(0xFFF0ABFC), Color(0xFF3B0764), Color(0xFF6B21A8), Color(0xFFFAE8FF),
            Color(0xFFFCA5A5), Color(0xFF450A0A), Color(0xFF12080B), Color(0xFF1E1015), Color(0xFF321A22),
            Color(0xFFFFE8EC), Color(0xFFFDA4AF), Color(0xFF5B2333)
        )
    ),
    WmtTheme(
        4, "نیمه‌شب",
        scheme(
            Color(0xFFB8C0FF), Color(0xFF151A40), Color(0xFF2A3570), Color(0xFFE6E9FF),
            Color(0xFFFFD6A5), Color(0xFF40230A), Color(0xFF6B3B12), Color(0xFFFFE8CC),
            Color(0xFF9AD0C2), Color(0xFF12332B), Color(0xFF090A12), Color(0xFF12131F), Color(0xFF1E2033),
            Color(0xFFE4E6F5), Color(0xFF9CA3C4), Color(0xFF2E3252)
        )
    ),
    WmtTheme(
        5, "مشکی خالص",
        scheme(
            Color(0xFFE5E7EB), Color(0xFF111111), Color(0xFF2A2A2A), Color(0xFFFFFFFF),
            Color(0xFFD1D5DB), Color(0xFF1F1F1F), Color(0xFF374151), Color(0xFFFFFFFF),
            Color(0xFF9CA3AF), Color(0xFF1F2937), Color(0xFF000000), Color(0xFF0A0A0A), Color(0xFF1A1A1A),
            Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF2E2E2E)
        )
    )
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun AppTheme(
    themeId: Int = 0,
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = WmtThemes.firstOrNull { it.id == themeId }?.colors ?: WmtThemes[0].colors
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
