package com.imarixu.arixumusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.imarixu.arixumusic.core.dynamicGreetingForHour
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
