package com.imarixu.arixumusic.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.settings.FontPresetOption
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.domain.settings.ThemePresetOption

/**
 * Paleta semántica inmutable con estética editorial/comunitaria propia.
 * Soporta los 5 presets seleccionables de ArixuMusic asegurando contraste WCAG en
 * tarjetas, botones, barras y textos.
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
    val backgroundHex: String = "#050506",
)

/** Preset 1: Clásico / Arixu Morado — negro grafito editorial con acento morado controlado. */
val DarkArixuPalette = ArixuPalette(
    isDark = true,
    background = Color(0xFF050506),
    surface = Color(0xFF101014),
    surfaceElevated = Color(0xFF16161C),
    surfaceHighlight = Color(0xFF1E1E26),
    surfacePressed = Color(0xFF272732),
    borderSubtle = Color(0xFF262630),
    textPrimary = Color(0xFFF6F6F9),
    textSecondary = Color(0xFFB3B3C2),
    textMuted = Color(0xFF8C8C9E),
    accentActive = Color(0xFFC084FC),
    onAccentActive = Color(0xFF160A26),
    accentInfo = Color(0xFF00E5FF),
    backgroundHex = "#050506",
)

/** Preset 2: Negro Puro — AMOLED minimalista con bordes nítidos y acento platino luminoso. */
val PureBlackArixuPalette = ArixuPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0C),
    surfaceElevated = Color(0xFF121216),
    surfaceHighlight = Color(0xFF1B1B21),
    surfacePressed = Color(0xFF24242C),
    borderSubtle = Color(0xFF262630),
    textPrimary = Color(0xFFFAFAFC),
    textSecondary = Color(0xFFB6B6C4),
    textMuted = Color(0xFF8F8F9E),
    accentActive = Color(0xFFE4E4F0),
    onAccentActive = Color(0xFF0B0B10),
    accentInfo = Color(0xFF7DD3FC),
    backgroundHex = "#000000",
)

/** Preset 3: Esmeralda / Green — obsidiana profunda con acento esmeralda de estudio. */
val EmeraldArixuPalette = ArixuPalette(
    isDark = true,
    background = Color(0xFF040A08),
    surface = Color(0xFF0A1410),
    surfaceElevated = Color(0xFF101F19),
    surfaceHighlight = Color(0xFF172C24),
    surfacePressed = Color(0xFF1F392F),
    borderSubtle = Color(0xFF213A30),
    textPrimary = Color(0xFFF1F9F5),
    textSecondary = Color(0xFFA7C4B7),
    textMuted = Color(0xFF81A696),
    accentActive = Color(0xFF34D399),
    onAccentActive = Color(0xFF041B12),
    accentInfo = Color(0xFF5EEAD4),
    backgroundHex = "#040A08",
)

/** Preset 4: Lluvia de Meteoros / Nocturno — azul astral profundo con destello celeste. */
val MeteorShowerArixuPalette = ArixuPalette(
    isDark = true,
    background = Color(0xFF050814),
    surface = Color(0xFF0C1224),
    surfaceElevated = Color(0xFF131B33),
    surfaceHighlight = Color(0xFF1B2645),
    surfacePressed = Color(0xFF233157),
    borderSubtle = Color(0xFF26355C),
    textPrimary = Color(0xFFF2F6FF),
    textSecondary = Color(0xFFAEBCE0),
    textMuted = Color(0xFF8A9BC2),
    accentActive = Color(0xFF7DD3FC),
    onAccentActive = Color(0xFF061326),
    accentInfo = Color(0xFFA5B4FC),
    backgroundHex = "#050814",
)

/** Preset 5: Claro Editorial — blanco roto limpio con tarjetas nítidas y contraste alto. */
val LightArixuPalette = ArixuPalette(
    isDark = false,
    background = Color(0xFFF7F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEFEFF4),
    surfaceHighlight = Color(0xFFE5E5EE),
    surfacePressed = Color(0xFFD9D9E4),
    borderSubtle = Color(0xFFDCDCE6),
    textPrimary = Color(0xFF0E0E12),
    textSecondary = Color(0xFF4B4B5B),
    textMuted = Color(0xFF5D5D6F),
    accentActive = Color(0xFF8E44EC),
    onAccentActive = Color(0xFFFFFFFF),
    accentInfo = Color(0xFF007C91),
    backgroundHex = "#F7F7F9",
)

val LocalArixuPalette = compositionLocalOf { DarkArixuPalette }
val LocalArixuThemePreset = staticCompositionLocalOf { ThemePresetOption.CLASSIC_PURPLE }
val LocalArixuLastDarkPreset = staticCompositionLocalOf { ThemePresetOption.CLASSIC_PURPLE }
val LocalArixuFontPreset = staticCompositionLocalOf { FontPresetOption.EDITORIAL_SANS }
val LocalDataSaverMode = staticCompositionLocalOf { false }

/**
 * Punto de acceso reactivo a los colores del tema/vibe activo.
 * Todas las pantallas que consumen `ArixuColors.*` se actualizan con transición suave al cambiar el preset.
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
 * Devuelve la paleta asociada a cada [ThemePresetOption].
 */
fun paletteForPreset(preset: ThemePresetOption): ArixuPalette = when (preset) {
    ThemePresetOption.CLASSIC_PURPLE -> DarkArixuPalette
    ThemePresetOption.PURE_BLACK -> PureBlackArixuPalette
    ThemePresetOption.EMERALD -> EmeraldArixuPalette
    ThemePresetOption.METEOR_SHOWER -> MeteorShowerArixuPalette
    ThemePresetOption.LIGHT_EDITORIAL -> LightArixuPalette
}

/**
 * Resuelve qué [ThemePresetOption] está efectivamente activo considerando [themeMode],
 * [themePreset], el último preset oscuro elegido y el estado del sistema operativo.
 */
fun resolveEffectiveThemePreset(
    themeMode: ThemeModeOption,
    themePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
    lastDarkThemePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
    systemIsDark: Boolean = true,
): ThemePresetOption {
    val safeDark = when {
        themePreset.isDarkPreset -> themePreset
        lastDarkThemePreset.isDarkPreset -> lastDarkThemePreset
        else -> ThemePresetOption.CLASSIC_PURPLE
    }
    return when (themeMode) {
        ThemeModeOption.LIGHT -> ThemePresetOption.LIGHT_EDITORIAL
        ThemeModeOption.DARK -> safeDark
        ThemeModeOption.SYSTEM -> if (systemIsDark) safeDark else ThemePresetOption.LIGHT_EDITORIAL
    }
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

private fun buildMaterialColorScheme(palette: ArixuPalette): ColorScheme =
    if (palette.isDark) {
        darkColorScheme(
            primary = palette.accentActive,
            onPrimary = palette.onAccentActive,
            secondary = ArixuColors.AccentSecondary,
            onSecondary = palette.textPrimary,
            tertiary = palette.accentInfo,
            onTertiary = Color(0xFF041418),
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = ArixuColors.Error,
            onError = Color(0xFFFFFFFF),
        )
    } else {
        lightColorScheme(
            primary = palette.accentActive,
            onPrimary = palette.onAccentActive,
            secondary = ArixuColors.AccentSecondary,
            onSecondary = Color(0xFFFFFFFF),
            tertiary = palette.accentInfo,
            onTertiary = Color(0xFFFFFFFF),
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = ArixuColors.Error,
            onError = Color(0xFFFFFFFF),
        )
    }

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
fun resolveCurrentThemePreset(
    themeMode: ThemeModeOption,
    themePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
    lastDarkThemePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
): ThemePresetOption = resolveEffectiveThemePreset(
    themeMode = themeMode,
    themePreset = themePreset,
    lastDarkThemePreset = lastDarkThemePreset,
    systemIsDark = isSystemInDarkTheme(),
)

@Composable
private fun animateArixuPalette(
    target: ArixuPalette,
    animate: Boolean,
): ArixuPalette {
    if (!animate) return target
    val spec = remember { tween<Color>(durationMillis = 240, easing = FastOutSlowInEasing) }
    val background by animateColorAsState(target.background, spec, label = "ArixuBg")
    val surface by animateColorAsState(target.surface, spec, label = "ArixuSurface")
    val surfaceElevated by animateColorAsState(target.surfaceElevated, spec, label = "ArixuSurfaceElev")
    val surfaceHighlight by animateColorAsState(target.surfaceHighlight, spec, label = "ArixuSurfaceHi")
    val surfacePressed by animateColorAsState(target.surfacePressed, spec, label = "ArixuSurfacePress")
    val borderSubtle by animateColorAsState(target.borderSubtle, spec, label = "ArixuBorder")
    val textPrimary by animateColorAsState(target.textPrimary, spec, label = "ArixuTextPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, spec, label = "ArixuTextSecondary")
    val textMuted by animateColorAsState(target.textMuted, spec, label = "ArixuTextMuted")
    val accentActive by animateColorAsState(target.accentActive, spec, label = "ArixuAccent")
    val onAccentActive by animateColorAsState(target.onAccentActive, spec, label = "ArixuOnAccent")
    val accentInfo by animateColorAsState(target.accentInfo, spec, label = "ArixuAccentInfo")

    return ArixuPalette(
        isDark = target.isDark,
        background = background,
        surface = surface,
        surfaceElevated = surfaceElevated,
        surfaceHighlight = surfaceHighlight,
        surfacePressed = surfacePressed,
        borderSubtle = borderSubtle,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        accentActive = accentActive,
        onAccentActive = onAccentActive,
        accentInfo = accentInfo,
        backgroundHex = target.backgroundHex,
    )
}

@Composable
fun ArixuTheme(
    themeMode: ThemeModeOption = ThemeModeOption.DARK,
    themePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
    lastDarkThemePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
    fontPreset: FontPresetOption = FontPresetOption.EDITORIAL_SANS,
    dataSaverMode: Boolean = false,
    animateColors: Boolean = !dataSaverMode,
    content: @Composable () -> Unit,
) {
    val effectivePreset = resolveCurrentThemePreset(
        themeMode = themeMode,
        themePreset = themePreset,
        lastDarkThemePreset = lastDarkThemePreset,
    )
    val targetPalette = paletteForPreset(effectivePreset)
    val palette = animateArixuPalette(target = targetPalette, animate = animateColors)
    val colorScheme = remember(palette) { buildMaterialColorScheme(palette) }
    val typography = rememberArixuTypography(fontPreset)

    CompositionLocalProvider(
        LocalArixuPalette provides palette,
        LocalArixuThemePreset provides effectivePreset,
        LocalArixuLastDarkPreset provides lastDarkThemePreset,
        LocalArixuFontPreset provides fontPreset,
        LocalDataSaverMode provides dataSaverMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = ArixuShapes,
            content = content,
        )
    }
}
