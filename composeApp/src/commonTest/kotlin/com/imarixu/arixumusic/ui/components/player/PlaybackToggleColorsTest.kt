package com.imarixu.arixumusic.ui.components.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.settings.ThemePresetOption
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.contrastingInkOn
import com.imarixu.arixumusic.ui.theme.paletteForPreset
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PlaybackToggleColorsTest {

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = maxOf(fg.luminance(), bg.luminance())
        val l2 = minOf(fg.luminance(), bg.luminance())
        return (l1 + 0.05f) / (l2 + 0.05f)
    }

    private fun colorChroma(color: Color): Float {
        val maxC = maxOf(color.red, color.green, color.blue)
        val minC = minOf(color.red, color.green, color.blue)
        return maxC - minC
    }

    @Test
    fun allThemePresetsResolveChromaticHighContrastActiveColors() {
        ThemePresetOption.entries.forEach { preset ->
            val palette = paletteForPreset(preset)
            val toggleColor = resolvePlaybackToggleActiveColor(preset = preset, palette = palette)
            val repeatAllColor = resolveRepeatModeActiveColor(
                repeatMode = RepeatMode.ALL,
                preset = preset,
                palette = palette,
            )
            val repeatOneColor = resolveRepeatModeActiveColor(
                repeatMode = RepeatMode.ONE,
                preset = preset,
                palette = palette,
            )

            assertEquals(toggleColor, repeatAllColor, "RepeatMode.ALL debe compartir acento base en $preset")
            assertNotEquals(
                repeatAllColor,
                repeatOneColor,
                "RepeatMode.ONE debe diferenciarse visualmente de RepeatMode.ALL en $preset",
            )

            // Ambos colores activos deben ser realmente cromáticos (nunca blanco/gris neutro)
            assertTrue(
                colorChroma(toggleColor) >= 0.30f,
                "Color activo de aleatorio/bucle demasiado neutro en $preset: $toggleColor",
            )
            assertTrue(
                colorChroma(repeatOneColor) >= 0.25f,
                "Color activo de repetir 1 demasiado neutro en $preset: $repeatOneColor",
            )

            // Contraste WCAG AA mínimo (>= 4.5:1) para el icono sobre el fondo activo
            assertTrue(
                contrastRatio(contrastingInkOn(toggleColor), toggleColor) >= 4.5f,
                "Contraste insuficiente en botón activo para $preset",
            )
            assertTrue(
                contrastRatio(contrastingInkOn(repeatOneColor), repeatOneColor) >= 4.5f,
                "Contraste insuficiente en botón RepeatMode.ONE para $preset",
            )
        }
    }

    @Test
    fun pureBlackPresetUsesChromaticInfoAndBrandAccentsInsteadOfPlatinumWhite() {
        val pureBlack = paletteForPreset(ThemePresetOption.PURE_BLACK)
        val toggleColor = resolvePlaybackToggleActiveColor(ThemePresetOption.PURE_BLACK, pureBlack)
        val repeatOneColor = resolveRepeatModeActiveColor(RepeatMode.ONE, ThemePresetOption.PURE_BLACK, pureBlack)

        assertEquals(pureBlack.accentInfo, toggleColor)
        assertEquals(ArixuColors.AccentDefault, repeatOneColor)
        assertTrue(abs(toggleColor.red - toggleColor.blue) > 0.2f)
    }

    @Test
    fun contentDescriptionsClearlyDistinguishPlaybackToggleStates() {
        assertEquals("Aleatorio activado", shuffleContentDescription(true))
        assertEquals("Aleatorio desactivado", shuffleContentDescription(false))
        assertEquals("Repetir desactivado", repeatModeContentDescription(RepeatMode.OFF))
        assertEquals("Repetir cola en bucle", repeatModeContentDescription(RepeatMode.ALL))
        assertEquals("Repetir canción en bucle", repeatModeContentDescription(RepeatMode.ONE))
    }
}
