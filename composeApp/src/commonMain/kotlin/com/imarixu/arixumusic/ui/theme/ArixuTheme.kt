package com.imarixu.arixumusic.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sistema de diseño oscuro de ArixuMusic inspirado en el dark mode de Spotify:
 * - Fondo principal negro carbón (`#121212`)
 * - Tarjetas y controles elevados (`#181818`, `#242424`, `#2A2A2A`)
 * - Verde vibrante (`#1ED760`) para acciones y estados activos + acentos dinámicos por `Era.accentHex`
 */
object ArixuColors {
    val Background = Color(0xFF121212)
    val Surface = Color(0xFF181818)
    val SurfaceElevated = Color(0xFF242424)
    val SurfaceHighlight = Color(0xFF2A2A2A)
    val SurfacePressed = Color(0xFF343434)
    val BorderSubtle = Color(0xFF2E2E2E)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB3B3B3)
    val TextMuted = Color(0xFF7A7A7A)

    val AccentDefault = Color(0xFF1ED760)
    val AccentCommunity = Color(0xFFFF4D8D)
    val AccentSecondary = Color(0xFF7C4DFF)
    val AccentCyan = Color(0xFF00E5FF)
    val Error = Color(0xFFFF5C77)
}

/**
 * Convierte un color hexadecimal (`#RRGGBB` o `#AARRGGBB`) proveniente de [com.imarixu.arixumusic.domain.model.Era.accentHex]
 * en un [Color] de Compose de forma segura.
 */
fun parseAccentHex(
    hex: String?,
    fallback: Color = ArixuColors.AccentDefault,
): Color {
    if (hex.isNullOrBlank()) return fallback
    val cleaned = hex.trim().removePrefix("#")
    return when (cleaned.length) {
        6 -> cleaned.toLongOrNull(16)?.let { rgb -> Color(0xFF000000L or rgb) } ?: fallback
        8 -> cleaned.toLongOrNull(16)?.let { argb -> Color(argb) } ?: fallback
        else -> fallback
    }
}

private val ArixuDarkColorScheme = darkColorScheme(
    primary = ArixuColors.AccentDefault,
    onPrimary = Color(0xFF07170C),
    secondary = ArixuColors.AccentSecondary,
    onSecondary = ArixuColors.TextPrimary,
    tertiary = ArixuColors.AccentCyan,
    onTertiary = Color(0xFF041418),
    background = ArixuColors.Background,
    onBackground = ArixuColors.TextPrimary,
    surface = ArixuColors.Surface,
    onSurface = ArixuColors.TextPrimary,
    surfaceVariant = ArixuColors.SurfaceElevated,
    onSurfaceVariant = ArixuColors.TextSecondary,
    outline = ArixuColors.BorderSubtle,
    error = ArixuColors.Error,
    onError = Color(0xFF1D0409),
)

private val ArixuTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
    ),
)

private val ArixuShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun ArixuTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ArixuDarkColorScheme,
        typography = ArixuTypography,
        shapes = ArixuShapes,
        content = content,
    )
}
