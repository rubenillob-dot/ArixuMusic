package com.imarixu.arixumusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import com.imarixu.arixumusic.core.dynamicGreetingForHour
import com.imarixu.arixumusic.domain.settings.FontPresetOption
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.domain.settings.ThemePresetOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ArixuThemeContrastTest {

    private fun contrastRatio(fg: Color, surface: Color): Float {
        val l1 = maxOf(fg.luminance(), surface.luminance())
        val l2 = minOf(fg.luminance(), surface.luminance())
        return (l1 + 0.05f) / (l2 + 0.05f)
    }

    @Test
    fun contrastingInkUsesDarkInkOnBrightAccents() {
        // Morado claro (modo oscuro), cian brillante y rosa luminoso obtienen mayor contraste WCAG con tinta oscura
        assertEquals(Color(0xFF160A26), contrastingInkOn(DarkArixuPalette.accentActive))
        assertEquals(Color(0xFF160A26), contrastingInkOn(Color(0xFF00E5FF)))
        assertEquals(Color(0xFF160A26), contrastingInkOn(ArixuColors.AccentCommunity))
    }

    @Test
    fun contrastingInkUsesWhiteInkOnDeepAccents() {
        // Morado intenso (modo claro) y violeta profundo de Batalla obtienen mayor contraste WCAG con blanco
        assertEquals(Color(0xFFFFFFFF), contrastingInkOn(LightArixuPalette.accentActive))
        assertEquals(Color(0xFFFFFFFF), contrastingInkOn(Color(0xFF7C4DFF)))
    }

    @Test
    fun palettesExposeAccessibleInfoAccentPerMode() {
        assertEquals(Color(0xFF00E5FF), DarkArixuPalette.accentInfo)
        assertEquals(Color(0xFF007C91), LightArixuPalette.accentInfo)
        assertEquals(Color(0xFFC084FC), DarkArixuPalette.accentActive)
        assertEquals(Color(0xFF8E44EC), LightArixuPalette.accentActive)
    }

    @Test
    fun darkAndLightEditorialPalettesMeetAccessibleContrast() {
        val darkBg = DarkArixuPalette.background
        val darkSurface = DarkArixuPalette.surface
        assertEquals(Color(0xFF050506), darkBg)
        assertEquals(Color(0xFF101014), darkSurface)

        assertTrue(contrastRatio(DarkArixuPalette.textPrimary, darkBg) >= 15f)
        assertTrue(contrastRatio(DarkArixuPalette.textSecondary, darkBg) >= 8f)
        assertTrue(contrastRatio(DarkArixuPalette.textMuted, DarkArixuPalette.surfaceElevated) >= 4.5f)
        assertTrue(contrastRatio(DarkArixuPalette.accentActive, DarkArixuPalette.surfaceElevated) >= 4.5f)

        val lightBg = LightArixuPalette.background
        assertEquals(Color(0xFFF7F7F9), lightBg)
        assertTrue(contrastRatio(LightArixuPalette.textPrimary, lightBg) >= 14f)
        assertTrue(contrastRatio(LightArixuPalette.textSecondary, lightBg) >= 7f)
        assertTrue(contrastRatio(LightArixuPalette.textMuted, LightArixuPalette.surfaceElevated) >= 4.5f)
        assertTrue(contrastRatio(LightArixuPalette.accentActive, LightArixuPalette.surface) >= 4.5f)
    }

    @Test
    fun dynamicGreetingChangesByLocalHourAndIncludesArixulito() {
        (5..12).forEach { hour ->
            assertEquals("Buenos días, Arixulito", dynamicGreetingForHour(hour))
        }
        (13..20).forEach { hour ->
            assertEquals("Buenas tardes, Arixulito", dynamicGreetingForHour(hour))
        }
        (listOf(21, 22, 23, 0, 1, 2, 3, 4)).forEach { hour ->
            assertEquals("Buenas noches, Arixulito", dynamicGreetingForHour(hour))
        }
        // Normaliza horas fuera de rango de forma segura
        assertEquals("Buenos días, Arixulito", dynamicGreetingForHour(29))
    }

    @Test
    fun allThemeVibePresetsMeetWcagContrastForTextButtonsAndBars() {
        assertEquals(5, ThemePresetOption.entries.size)

        ThemePresetOption.entries.forEach { preset ->
            val palette = paletteForPreset(preset)
            assertEquals(preset.isDarkPreset, palette.isDark, "isDark no coincide en $preset")
            assertTrue(palette.backgroundHex.startsWith("#"), "backgroundHex inválido en $preset")

            // Texto principal y secundario sobre fondo y tarjeta
            assertTrue(
                contrastRatio(palette.textPrimary, palette.background) >= 13f,
                "Contraste textPrimary/background insuficiente en $preset",
            )
            assertTrue(
                contrastRatio(palette.textPrimary, palette.surface) >= 12f,
                "Contraste textPrimary/surface insuficiente en $preset",
            )
            assertTrue(
                contrastRatio(palette.textSecondary, palette.background) >= 7f,
                "Contraste textSecondary/background insuficiente en $preset",
            )
            assertTrue(
                contrastRatio(palette.textMuted, palette.surfaceElevated) >= 4.5f,
                "Contraste textMuted/surfaceElevated insuficiente en $preset",
            )

            // Acento activo sobre tarjetas/superficies y tinta sobre botón activo
            val minAccentOnElevated = if (palette.isDark) 4.5f else 4.2f
            assertTrue(
                contrastRatio(palette.accentActive, palette.surfaceElevated) >= minAccentOnElevated,
                "Contraste accentActive/surfaceElevated insuficiente en $preset",
            )
            assertTrue(
                contrastRatio(palette.accentActive, palette.surface) >= 4.5f,
                "Contraste accentActive/surface insuficiente en $preset",
            )
            assertTrue(
                contrastRatio(palette.onAccentActive, palette.accentActive) >= 4.5f,
                "Contraste onAccentActive/accentActive insuficiente en $preset",
            )
        }
    }

    @Test
    fun resolveEffectiveThemePresetRespectsModeLastDarkAndSystem() {
        assertEquals(
            ThemePresetOption.EMERALD,
            resolveEffectiveThemePreset(
                themeMode = ThemeModeOption.DARK,
                themePreset = ThemePresetOption.EMERALD,
                lastDarkThemePreset = ThemePresetOption.EMERALD,
            ),
        )
        assertEquals(
            ThemePresetOption.LIGHT_EDITORIAL,
            resolveEffectiveThemePreset(
                themeMode = ThemeModeOption.LIGHT,
                themePreset = ThemePresetOption.EMERALD,
                lastDarkThemePreset = ThemePresetOption.EMERALD,
            ),
        )
        assertEquals(
            ThemePresetOption.METEOR_SHOWER,
            resolveEffectiveThemePreset(
                themeMode = ThemeModeOption.SYSTEM,
                themePreset = ThemePresetOption.LIGHT_EDITORIAL,
                lastDarkThemePreset = ThemePresetOption.METEOR_SHOWER,
                systemIsDark = true,
            ),
        )
        assertEquals(
            ThemePresetOption.LIGHT_EDITORIAL,
            resolveEffectiveThemePreset(
                themeMode = ThemeModeOption.SYSTEM,
                themePreset = ThemePresetOption.METEOR_SHOWER,
                lastDarkThemePreset = ThemePresetOption.METEOR_SHOWER,
                systemIsDark = false,
            ),
        )
        assertEquals(
            ThemePresetOption.EMERALD,
            ThemePresetOption.LIGHT_EDITORIAL.darkCounterpart(preferredDark = ThemePresetOption.EMERALD),
        )
    }

    @Test
    fun allTypographyPresetsPopulateCompleteMaterialScaleWithDistinctMetrics() {
        assertEquals(4, FontPresetOption.entries.size)

        val scales = FontPresetOption.entries.associateWith { preset ->
            buildArixuTypography(
                preset = preset,
                headingFont = FontFamily.Serif,
                bodyFont = FontFamily.SansSerif,
            )
        }

        scales.forEach { (preset, typography) ->
            assertEquals(FontFamily.Serif, typography.headlineLarge.fontFamily, "headlineLarge sin fuente en $preset")
            assertEquals(FontFamily.Serif, typography.titleMedium.fontFamily, "titleMedium sin fuente en $preset")
            assertEquals(FontFamily.SansSerif, typography.bodyLarge.fontFamily, "bodyLarge sin fuente en $preset")
            assertEquals(FontFamily.SansSerif, typography.bodySmall.fontFamily, "bodySmall sin fuente en $preset")
            assertTrue(typography.headlineLarge.fontSize > typography.titleMedium.fontSize)
            assertTrue(typography.bodyLarge.fontSize > typography.labelSmall.fontSize)
        }

        // La opción Compacta / Técnica reduce ligeramente el cuerpo para ofrecer mayor densidad técnica
        assertTrue(
            scales.getValue(FontPresetOption.COMPACT_TECH).bodyLarge.fontSize <
                scales.getValue(FontPresetOption.EDITORIAL_SANS).bodyLarge.fontSize,
        )
        assertNotEquals(
            scales.getValue(FontPresetOption.DISPLAY_BOLD).headlineLarge,
            scales.getValue(FontPresetOption.GEOMETRIC_MODERN).headlineLarge,
        )
    }
}
