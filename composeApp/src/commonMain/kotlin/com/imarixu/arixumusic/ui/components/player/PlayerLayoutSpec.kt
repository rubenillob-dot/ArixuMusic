package com.imarixu.arixumusic.ui.components.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Modo de distribución espacial de `NowPlayingScreen`:
 * - [PORTRAIT]: pila vertical clásica (portada panorámica o letras a pantalla completa + dock inferior).
 * - [SIDEWAYS]: vista horizontal / apaisada de dos columnas lado a lado (portada + controles a la izquierda,
 *   letras / lore / anuncio / cola a la derecha).
 */
enum class PlayerLayoutMode {
    PORTRAIT,
    SIDEWAYS,
}

/**
 * Densidad vertical del modo [PlayerLayoutMode.SIDEWAYS]:
 * - [COMPACT_LANDSCAPE]: teléfonos en horizontal (altura < 520 dp), con cabecera compacta y carátula+título en fila.
 * - [EXPANDED_WIDE]: tablets apaisadas y ventanas Web/escritorio amplias (altura >= 520 dp), con portada grande centrada.
 */
enum class SidewaysDensity {
    COMPACT_LANDSCAPE,
    EXPANDED_WIDE,
}

@Immutable
data class PlayerLayoutSpec(
    val mode: PlayerLayoutMode,
    val density: SidewaysDensity,
    val isSidewaysEligible: Boolean,
    val isAutoSideways: Boolean,
    val leftPaneWeight: Float,
    val rightPaneWeight: Float,
    val maxContentWidth: Dp,
) {
    val isSideways: Boolean
        get() = mode == PlayerLayoutMode.SIDEWAYS
}

/**
 * Breakpoints deterministas para activar la vista horizontal (*Sideways*) tanto en móviles rotados
 * como en ventanas Web/escritorio anchas:
 * - **Elegible para Sideways** (muestra también el botón de alternancia manual): `width >= 560.dp`.
 * - **Activación automática en móvil apaisado:** `width >= 560.dp` y relación de aspecto horizontal
 *   (`width > height * 1.15f`).
 * - **Activación automática en tablet / Web escritorio:** `width >= 780.dp` y `width >= height`.
 */
object PlayerLayoutBreakpoints {
    val MIN_SIDEWAYS_WIDTH: Dp = 560.dp
    val MIN_WIDE_DESKTOP_WIDTH: Dp = 780.dp
    val COMPACT_LANDSCAPE_MAX_HEIGHT: Dp = 520.dp
    const val MIN_LANDSCAPE_ASPECT_RATIO: Float = 1.15f

    fun resolve(
        maxWidth: Dp,
        maxHeight: Dp,
        manualSidewaysOverride: Boolean? = null,
    ): PlayerLayoutSpec {
        val widthVal = maxWidth.value.coerceAtLeast(1f)
        val heightVal = maxHeight.value.coerceAtLeast(1f)
        val isEligible = maxWidth >= MIN_SIDEWAYS_WIDTH
        val isAutoSideways = isEligible && (
            widthVal > heightVal * MIN_LANDSCAPE_ASPECT_RATIO ||
                (maxWidth >= MIN_WIDE_DESKTOP_WIDTH && widthVal >= heightVal)
            )
        val useSideways = if (!isEligible) {
            false
        } else {
            manualSidewaysOverride ?: isAutoSideways
        }
        val density = if (maxHeight < COMPACT_LANDSCAPE_MAX_HEIGHT) {
            SidewaysDensity.COMPACT_LANDSCAPE
        } else {
            SidewaysDensity.EXPANDED_WIDE
        }

        // En pantallas muy compactas damos algo más de respiro a la columna izquierda para los controles;
        // en pantallas amplias equilibramos 44% portada/controles y 56% letras.
        val leftWeight = when {
            !useSideways -> 1f
            maxWidth < 720.dp -> 0.47f
            maxWidth < 1024.dp -> 0.45f
            else -> 0.43f
        }
        val rightWeight = (1f - leftWeight).coerceAtLeast(0.50f)

        return PlayerLayoutSpec(
            mode = if (useSideways) PlayerLayoutMode.SIDEWAYS else PlayerLayoutMode.PORTRAIT,
            density = density,
            isSidewaysEligible = isEligible,
            isAutoSideways = isAutoSideways,
            leftPaneWeight = leftWeight,
            rightPaneWeight = rightWeight,
            maxContentWidth = if (useSideways) 1280.dp else 980.dp,
        )
    }
}
