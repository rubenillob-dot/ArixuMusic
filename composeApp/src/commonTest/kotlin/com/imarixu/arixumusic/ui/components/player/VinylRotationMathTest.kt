package com.imarixu.arixumusic.ui.components.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VinylRotationMathTest {

    @Test
    fun vinylOnlySpinsWhenPlayingAndNotBuffering() {
        assertTrue(VinylRotationMath.shouldSpin(isPlaying = true, isBuffering = false))
        assertFalse(VinylRotationMath.shouldSpin(isPlaying = false, isBuffering = false))
        assertFalse(VinylRotationMath.shouldSpin(isPlaying = true, isBuffering = true))
        assertFalse(VinylRotationMath.shouldSpin(isPlaying = false, isBuffering = true))
    }

    @Test
    fun tonearmEngagesOnlyWhileActivelySpinning() {
        assertEquals(
            VinylRotationMath.TONEARM_PLAYING_DEGREES,
            VinylRotationMath.targetTonearmDegrees(isPlaying = true, isBuffering = false),
        )
        assertEquals(
            VinylRotationMath.TONEARM_PARKED_DEGREES,
            VinylRotationMath.targetTonearmDegrees(isPlaying = false, isBuffering = false),
        )
        assertEquals(
            VinylRotationMath.TONEARM_PARKED_DEGREES,
            VinylRotationMath.targetTonearmDegrees(isPlaying = true, isBuffering = true),
        )
    }

    @Test
    fun advanceAngleProgressesSmoothlyClampsLagSpikesAndWrapsAt360() {
        // 16 ms a 22°/s = 0.352°
        val step = VinylRotationMath.advanceAngle(
            currentDegrees = 10f,
            deltaNanos = 16_000_000L,
            degreesPerSecond = 22f,
        )
        assertEquals(10.352f, step, absoluteTolerance = 0.001f)

        // Salto largo (p. ej. app en segundo plano 2 s) se limita a MAX_FRAME_DELTA_SECONDS (0.05 s)
        val clamped = VinylRotationMath.advanceAngle(
            currentDegrees = 100f,
            deltaNanos = 2_000_000_000L,
            degreesPerSecond = 22f,
        )
        assertEquals(101.1f, clamped, absoluteTolerance = 0.001f)

        // Envuelve limpiamente al cruzar 360°
        val wrapped = VinylRotationMath.advanceAngle(
            currentDegrees = 359.5f,
            deltaNanos = 50_000_000L,
            degreesPerSecond = 22f,
        )
        assertEquals(0.6f, wrapped, absoluteTolerance = 0.001f)

        // Delta cero o negativo mantiene el ángulo exacto (congelado al pausar)
        assertEquals(
            217.4f,
            VinylRotationMath.advanceAngle(currentDegrees = 217.4f, deltaNanos = 0L),
            absoluteTolerance = 0.001f,
        )
    }

    @Test
    fun curvedProgressArcStaysStrictlyInsideBoundsAndMapsEndpointsAccurately() {
        assertEquals(0f, CurvedProgressMath.fractionFromHorizontalPosition(xPx = 10f, widthPx = 300f, horizontalInsetPx = 20f))
        assertEquals(1f, CurvedProgressMath.fractionFromHorizontalPosition(xPx = 290f, widthPx = 300f, horizontalInsetPx = 20f))
        assertEquals(0.5f, CurvedProgressMath.fractionFromHorizontalPosition(xPx = 150f, widthPx = 300f, horizontalInsetPx = 20f), absoluteTolerance = 0.001f)

        val widths = listOf(320f, 390f, 430f, 844f)
        widths.forEach { w ->
            val geometry = CurvedProgressMath.resolveArcGeometry(
                widthPx = w,
                heightPx = 48f,
                horizontalInsetPx = 22f,
                topPaddingPx = 8f,
                bottomPaddingPx = 20f,
                maxSagittaPx = 18f,
            )

            // Extremos exactos dentro del ancho útil y sin salirse jamás por arriba ni por abajo
            val startPt = geometry.pointAt(0f)
            val midPt = geometry.pointAt(0.5f)
            val endPt = geometry.pointAt(1f)

            assertEquals(22f, startPt.x, absoluteTolerance = 0.05f)
            assertEquals(8f, startPt.y, absoluteTolerance = 0.05f)
            assertEquals(w / 2f, midPt.x, absoluteTolerance = 0.05f)
            assertEquals(geometry.bottomY, midPt.y, absoluteTolerance = 0.05f)
            assertEquals(w - 22f, endPt.x, absoluteTolerance = 0.05f)
            assertEquals(8f, endPt.y, absoluteTolerance = 0.05f)
            assertEquals(90f, geometry.angleDegreesAt(0.5f), absoluteTolerance = 0.01f)

            // Verifica cada muestra a lo largo de [0f..1f]: 100% contenida en el lienzo
            for (step in 0..48) {
                val t = step / 48f
                val pt = geometry.pointAt(t)
                assertTrue(pt.x in 21.9f..(w - 21.9f), "x fuera de rango en t=$t para ancho=$w: ${pt.x}")
                assertTrue(pt.y in 7.9f..28.1f, "y fuera de rango en t=$t para ancho=$w: ${pt.y}")
            }
        }
    }

    @Test
    fun coverToDiscRatioPrioritizesCoverArtworkOverVinylRim() {
        assertTrue(VinylRotationMath.COVER_TO_DISC_RATIO in 0.75f..0.85f)
        assertEquals(0.80f, VinylRotationMath.COVER_TO_DISC_RATIO, absoluteTolerance = 0.001f)
    }
}
