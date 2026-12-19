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
}
