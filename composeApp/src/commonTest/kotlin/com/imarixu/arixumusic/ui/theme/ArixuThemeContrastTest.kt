package com.imarixu.arixumusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.imarixu.arixumusic.core.dynamicGreetingForHour
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArixuThemeContrastTest {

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
    fun darkPaletteUsesTwitchPurpleBackgroundWithAccessibleContrast() {
        val bg = DarkArixuPalette.background
        // Verifica identidad morada tipo Twitch (canal azul dominante, rojo mayor que verde)
        assertTrue(bg.blue > bg.red && bg.red > bg.green, "Dark background must be unmistakably purple")
        assertEquals(Color(0xFF180E2E), bg)

        fun contrastRatio(fg: Color, surface: Color): Float {
            val l1 = maxOf(fg.luminance(), surface.luminance())
            val l2 = minOf(fg.luminance(), surface.luminance())
            return (l1 + 0.05f) / (l2 + 0.05f)
        }

        assertTrue(contrastRatio(DarkArixuPalette.textPrimary, bg) >= 12f)
        assertTrue(contrastRatio(DarkArixuPalette.textSecondary, bg) >= 7f)
        assertTrue(contrastRatio(DarkArixuPalette.textMuted, DarkArixuPalette.surfaceElevated) >= 4.5f)
        assertTrue(contrastRatio(DarkArixuPalette.accentActive, DarkArixuPalette.surfaceElevated) >= 4.5f)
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
