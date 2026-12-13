package com.imarixu.arixumusic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.settings.ThemeModeOption

/**
 * Paleta semántica inmutable que soporta tanto el tema oscuro (`#121212`) con acento morado claro
 * como el tema claro de alto contraste alineado con el logo claro de ArixuMusic (`#F4F5F9`).
 */
@Immutable
data class ArixuPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val surfacePressed: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentActive: Color,
    val onAccentActive: Color,
    val accentInfo: Color,
)

val DarkArixuPalette = ArixuPalette(
    isDark = true,
    background = Color(0xFF121212),
    surface = Color(0xFF181818),
    surfaceElevated = Color(0xFF242424),
    surfaceHighlight = Color(0xFF2A2A2A),
    surfacePressed = Color(0xFF343434),
    borderSubtle = Color(0xFF2E2E2E),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFB3B3B3),
    textMuted = Color(0xFF7A7A7A),
    accentActive = Color(0xFFC084FC),
    onAccentActive = Color(0xFF160A26),
    accentInfo = Color(0xFF00E5FF),
)

val LightArixuPalette = ArixuPalette(
    isDark = false,
    background = Color(0xFFF4F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE9ECF2),
    surfaceHighlight = Color(0xFFDFE3EC),
    surfacePressed = Color(0xFFD2D7E4),
    borderSubtle = Color(0xFFD4D8E4),
    textPrimary = Color(0xFF11131A),
    textSecondary = Color(0xFF4F5468),
    textMuted = Color(0xFF7B8096),
    accentActive = Color(0xFF8E44EC),
    onAccentActive = Color(0xFFFFFFFF),
    accentInfo = Color(0xFF007C91),
)

val LocalArixuPalette = staticCompositionLocalOf { DarkArixuPalette }
val LocalDataSaverMode = staticCompositionLocalOf { false }

/**
 * Punto de acceso reactivo a los colores del tema activo (`Oscuro` o `Claro`).
 * Todas las pantallas que consumen `ArixuColors.*` se actualizan instantáneamente al alternar el tema.
 */
object ArixuColors {
    val IsDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.isDark

    val Background: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.background

    val Surface: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.surface

    val SurfaceElevated: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.surfaceElevated

    val SurfaceHighlight: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.surfaceHighlight

    val SurfacePressed: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.surfacePressed

    val BorderSubtle: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.borderSubtle

    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.textPrimary

    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.textSecondary

    val TextMuted: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.textMuted

    val AccentActive: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.accentActive

    val OnAccentActive: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.onAccentActive

    val AccentInfo: Color
        @Composable @ReadOnlyComposable get() = LocalArixuPalette.current.accentInfo

    // Constantes de marca utilizables también fuera de composables (ej. CatalogUiModel)
    val AccentDefault = Color(0xFFC084FC)
    val AccentCommunity = Color(0xFFFF4D8D)
    val AccentSecondary = Color(0xFF7C4DFF)
    val AccentCyan = Color(0xFF00E5FF)
    val Error = Color(0xFFE53955)
}

/**
 * Devuelve la tinta de mayor contraste WCAG (`#160A26` o `#FFFFFF`) para texto/iconos situados
 * sobre cualquier color de acento (incluidos colores dinámicos de Era como cian, rosa o morado).
 */
fun contrastingInkOn(background: Color): Color {
    val bgLum = background.luminance()
    val darkInk = Color(0xFF160A26)
    val lightInk = Color(0xFFFFFFFF)
    val darkContrast = (bgLum + 0.05f) / (darkInk.luminance() + 0.05f)
    val lightContrast = (lightInk.luminance() + 0.05f) / (bgLum + 0.05f)
    return if (darkContrast >= lightContrast) darkInk else lightInk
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
    primary = DarkArixuPalette.accentActive,
    onPrimary = DarkArixuPalette.onAccentActive,
    secondary = ArixuColors.AccentSecondary,
    onSecondary = DarkArixuPalette.textPrimary,
    tertiary = ArixuColors.AccentCyan,
    onTertiary = Color(0xFF041418),
    background = DarkArixuPalette.background,
    onBackground = DarkArixuPalette.textPrimary,
    surface = DarkArixuPalette.surface,
    onSurface = DarkArixuPalette.textPrimary,
    surfaceVariant = DarkArixuPalette.surfaceElevated,
    onSurfaceVariant = DarkArixuPalette.textSecondary,
    outline = DarkArixuPalette.borderSubtle,
    error = ArixuColors.Error,
    onError = Color(0xFFFFFFFF),
)

private val ArixuLightColorScheme = lightColorScheme(
    primary = LightArixuPalette.accentActive,
    onPrimary = LightArixuPalette.onAccentActive,
    secondary = ArixuColors.AccentSecondary,
    onSecondary = Color(0xFFFFFFFF),
    tertiary = LightArixuPalette.accentInfo,
    onTertiary = Color(0xFFFFFFFF),
    background = LightArixuPalette.background,
    onBackground = LightArixuPalette.textPrimary,
    surface = LightArixuPalette.surface,
    onSurface = LightArixuPalette.textPrimary,
    surfaceVariant = LightArixuPalette.surfaceElevated,
    onSurfaceVariant = LightArixuPalette.textSecondary,
    outline = LightArixuPalette.borderSubtle,
    error = ArixuColors.Error,
    onError = Color(0xFFFFFFFF),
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
fun resolveIsDarkTheme(themeMode: ThemeModeOption): Boolean = when (themeMode) {
    ThemeModeOption.DARK -> true
    ThemeModeOption.LIGHT -> false
    ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun ArixuTheme(
    themeMode: ThemeModeOption = ThemeModeOption.DARK,
    dataSaverMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = resolveIsDarkTheme(themeMode)
    val palette = if (isDark) DarkArixuPalette else LightArixuPalette
    val colorScheme = if (isDark) ArixuDarkColorScheme else ArixuLightColorScheme

    CompositionLocalProvider(
        LocalArixuPalette provides palette,
        LocalDataSaverMode provides dataSaverMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ArixuTypography,
            shapes = ArixuShapes,
            content = content,
        )
    }
}
