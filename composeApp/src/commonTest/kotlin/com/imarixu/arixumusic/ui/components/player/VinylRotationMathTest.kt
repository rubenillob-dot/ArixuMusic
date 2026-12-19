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
        assertEquals(0.85f, CurvedProgressMath.COVER_TO_VINYL_RADIUS_RATIO, absoluteTolerance = 0.001f)
    }

    @Test
    fun concentricVinylGeometrySweepsDiagonallyFromLowerLeftToMidRightWithoutClipping() {
        val geom = CurvedProgressMath.resolveConcentricVinylGeometry(
            widthPx = 390f,
            heightPx = 844f,
            arcOffsetPx = 24f,
            minLowerZoneHeightPx = 306f,
        )

        assertTrue(geom.center.x < 0f, "El centro del vinilo debe quedar en el cuadrante superior izquierdo")
        assertTrue(geom.vinylRadiusPx > 390f, "El vinilo gigante debe abarcar el ancho con sangrado editorial")
        assertEquals(geom.vinylRadiusPx * 0.85f, geom.coverRadiusPx, absoluteTolerance = 0.01f)

        val pStart = geom.pointOnProgressArc(0f)
        val pMid = geom.pointOnProgressArc(0.5f)
        val pEnd = geom.pointOnProgressArc(1f)

        // Avanza diagonalmente de abajo-izquierda hacia centro-derecha (x crece, y sube)
        assertTrue(pStart.x < pMid.x && pMid.x < pEnd.x)
        assertTrue(pStart.y > pMid.y && pMid.y > pEnd.y)
        assertTrue(pStart.x in 40f..90f && pEnd.x in 300f..360f)
        assertTrue(pStart.y in 450f..600f && pEnd.y in 300f..480f)

        // El seek angular sobre el propio punto del arco devuelve la misma fracción exacta
        assertEquals(0f, geom.fractionFromTouch(pStart), absoluteTolerance = 0.01f)
        assertEquals(0.5f, geom.fractionFromTouch(pMid), absoluteTolerance = 0.01f)
        assertEquals(1f, geom.fractionFromTouch(pEnd), absoluteTolerance = 0.01f)
        assertEquals(0f, geom.distanceToProgressArc(pMid), absoluteTolerance = 0.1f)
    }

    @Test
    fun lowerDeckTopAnchorsNearArcWithoutMiddleVoidAndClampsSafelyOnShortScreens() {
        // Pantalla estándar (390x844): margen limpio respecto al vinilo y al arco sin hueco excesivo
        val standardGeom = CurvedProgressMath.resolveConcentricVinylGeometry(
            widthPx = 390f,
            heightPx = 844f,
            arcOffsetPx = 28f,
            minLowerZoneHeightPx = 318f,
        )
        assertEquals(28f, standardGeom.progressRadiusPx - standardGeom.vinylRadiusPx, absoluteTolerance = 0.01f)
        val standardStartY = standardGeom.pointOnProgressArc(0f).y
        val standardMidY = standardGeom.pointOnProgressArc(0.5f).y
        val standardMaxTop = 844f - 34f - 224f - 24f
        val standardTopY = CurvedProgressMath.resolveLowerDeckTopY(
            geometry = standardGeom,
            containerHeightPx = 844f,
            bottomInsetPx = 34f,
            lowerDeckHeightPx = 224f,
            gapBelowArcCenterPx = 88f,
            bottomMarginPx = 24f,
            minGapBelowArcStartPx = 24f,
            lowerSlackBias = 0.25f,
        )
        assertTrue(standardTopY >= standardMidY + 88f, "Debe dejar aire limpio bajo el centro de la curva")
        assertTrue(standardTopY >= standardStartY + 24f, "El bloque no debe meterse bajo el extremo izquierdo del arco")
        assertTrue(standardTopY <= standardMaxTop, "Debe respetar siempre el safe area inferior")

        // Pantalla alta (412x915): punto intermedio equilibrado entre el arco y el límite inferior
        val tallGeom = CurvedProgressMath.resolveConcentricVinylGeometry(
            widthPx = 412f,
            heightPx = 915f,
            arcOffsetPx = 28f,
            minLowerZoneHeightPx = 318f,
        )
        val tallMidY = tallGeom.pointOnProgressArc(0.5f).y
        val tallStartY = tallGeom.pointOnProgressArc(0f).y
        val tallMaxTop = 915f - 24f - 224f - 24f
        val tallBaseTop = maxOf(tallMidY + 88f, tallStartY + 24f)
        val tallTopY = CurvedProgressMath.resolveLowerDeckTopY(
            geometry = tallGeom,
            containerHeightPx = 915f,
            bottomInsetPx = 24f,
            lowerDeckHeightPx = 224f,
            gapBelowArcCenterPx = 88f,
            bottomMarginPx = 24f,
            minGapBelowArcStartPx = 24f,
            lowerSlackBias = 0.25f,
        )
        assertEquals(tallBaseTop + (tallMaxTop - tallBaseTop) * 0.25f, tallTopY, absoluteTolerance = 0.01f)
        assertTrue(tallTopY > tallBaseTop && tallTopY < tallMaxTop, "Debe quedar en punto medio sin hueco gigante ni apretujamiento")

        // Pantalla compacta (360x620) con inset grande: respeta la zona inferior y clampa si falta altura
        val shortGeom = CurvedProgressMath.resolveConcentricVinylGeometry(
            widthPx = 360f,
            heightPx = 620f,
            arcOffsetPx = 22f,
            minLowerZoneHeightPx = 268f,
        )
        val shortMaxTop = 620f - 40f - 196f - 16f
        val shortTopY = CurvedProgressMath.resolveLowerDeckTopY(
            geometry = shortGeom,
            containerHeightPx = 620f,
            bottomInsetPx = 40f,
            lowerDeckHeightPx = 196f,
            gapBelowArcCenterPx = 62f,
            bottomMarginPx = 16f,
            minGapBelowArcStartPx = 14f,
            lowerSlackBias = 0.25f,
        )
        assertTrue(shortTopY > shortGeom.pointOnProgressArc(0.5f).y, "Nunca debe pisar el arco de progreso")
        assertEquals(shortMaxTop, shortTopY, absoluteTolerance = 0.01f)
    }
}
