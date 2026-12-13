package com.imarixu.arixumusic.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
