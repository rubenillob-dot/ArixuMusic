package com.imarixu.arixumusic.ui.components.player

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerLayoutBreakpointsTest {

    @Test
    fun portraitPhoneStaysInPortraitAndDisablesManualSideways() {
        val spec = PlayerLayoutBreakpoints.resolve(
            maxWidth = 390.dp,
            maxHeight = 844.dp,
            manualSidewaysOverride = true,
        )
        assertEquals(PlayerLayoutMode.PORTRAIT, spec.mode)
        assertFalse(spec.isSideways)
        assertFalse(spec.isSidewaysEligible)
        assertFalse(spec.isAutoSideways)
    }

    @Test
    fun landscapePhoneActivatesCompactSidewaysAutomatically() {
        val spec = PlayerLayoutBreakpoints.resolve(
            maxWidth = 844.dp,
            maxHeight = 390.dp,
        )
        assertEquals(PlayerLayoutMode.SIDEWAYS, spec.mode)
        assertEquals(SidewaysDensity.COMPACT_LANDSCAPE, spec.density)
        assertTrue(spec.isSideways)
        assertTrue(spec.isSidewaysEligible)
        assertTrue(spec.isAutoSideways)
        assertTrue(spec.leftPaneWeight in 0.40f..0.50f)
        assertTrue(spec.rightPaneWeight in 0.50f..0.60f)
    }

    @Test
    fun smallLandscapePhoneActivatesCompactSidewaysWithBalancedWeights() {
        val spec = PlayerLayoutBreakpoints.resolve(
            maxWidth = 640.dp,
            maxHeight = 360.dp,
        )
        assertEquals(PlayerLayoutMode.SIDEWAYS, spec.mode)
        assertEquals(SidewaysDensity.COMPACT_LANDSCAPE, spec.density)
        assertEquals(0.47f, spec.leftPaneWeight)
    }

    @Test
    fun wideDesktopAndTabletActivateExpandedSidewaysAndSupportManualOverride() {
        val autoSpec = PlayerLayoutBreakpoints.resolve(
            maxWidth = 1280.dp,
            maxHeight = 720.dp,
        )
        assertEquals(PlayerLayoutMode.SIDEWAYS, autoSpec.mode)
        assertEquals(SidewaysDensity.EXPANDED_WIDE, autoSpec.density)
        assertTrue(autoSpec.isAutoSideways)
        assertEquals(1280.dp, autoSpec.maxContentWidth)

        // El usuario en escritorio/tablet puede volver a vista centrada sin perder la elegibilidad
        val manualPortrait = PlayerLayoutBreakpoints.resolve(
            maxWidth = 1280.dp,
            maxHeight = 720.dp,
            manualSidewaysOverride = false,
        )
        assertEquals(PlayerLayoutMode.PORTRAIT, manualPortrait.mode)
        assertTrue(manualPortrait.isSidewaysEligible)
        assertTrue(manualPortrait.isAutoSideways)
    }

    @Test
    fun portraitTabletStaysPortraitByDefaultButAllowsManualSideways() {
        val portraitTablet = PlayerLayoutBreakpoints.resolve(
            maxWidth = 640.dp,
            maxHeight = 960.dp,
        )
        assertEquals(PlayerLayoutMode.PORTRAIT, portraitTablet.mode)
        assertTrue(portraitTablet.isSidewaysEligible)
        assertFalse(portraitTablet.isAutoSideways)

        val forcedSideways = PlayerLayoutBreakpoints.resolve(
            maxWidth = 640.dp,
            maxHeight = 960.dp,
            manualSidewaysOverride = true,
        )
        assertEquals(PlayerLayoutMode.SIDEWAYS, forcedSideways.mode)
    }
}
