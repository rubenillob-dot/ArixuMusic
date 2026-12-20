package com.imarixu.arixumusic.ui.components.mood

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.imarixu.arixumusic.ui.theme.LocalDataSaverMode
import kotlin.math.PI
import kotlin.math.sin

/**
 * Fondo editorial oscuro con resplandor reactivo a la emoción activa, trama superior punteada sutil
 * y onda luminosa sinusoidal multicapa en la zona inferior (inspirado directamente en la referencia).
 */
@Composable
fun MoodAtmosphericBackdrop(
    palette: MoodVisualPalette,
    baseBackground: Color,
    brandPurple: Color,
    modifier: Modifier = Modifier,
) {
    val dataSaverMode = LocalDataSaverMode.current
    val colorSpec = remember { tween<Color>(durationMillis = 480, easing = FastOutSlowInEasing) }

    val activePrimary by animateColorAsState(palette.primary, colorSpec, label = "MoodBgPrimary")
    val activeSecondary by animateColorAsState(palette.secondary, colorSpec, label = "MoodBgSecondary")
    val activeHalo by animateColorAsState(palette.halo, colorSpec, label = "MoodBgHalo")
    val activeWavePrimary by animateColorAsState(palette.wavePrimary, colorSpec, label = "MoodWavePrimary")
    val activeWaveSecondary by animateColorAsState(palette.waveSecondary, colorSpec, label = "MoodWaveSecondary")

    val wavePhase = if (dataSaverMode) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "MoodWaveMotion")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "MoodWavePhase",
        )
        animated
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBackground),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // 1. Halo morado superior editorial (identidad controlada de ArixuMusic)
            val topGlowColor = lerp(brandPurple, activePrimary, 0.25f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        topGlowColor.copy(alpha = 0.26f),
                        topGlowColor.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.50f, h * 0.04f),
                    radius = w * 0.95f,
                ),
            )

            // 2. Micro-trama punteada superior desvanecida (estética editorial de la referencia)
            val dotSpacing = (w / 34f).coerceIn(10f, 18f)
            val dotMaxY = h * 0.34f
            var y = dotSpacing * 0.6f
            while (y < dotMaxY) {
                val verticalFade = (1f - (y / dotMaxY)).coerceIn(0f, 1f)
                val dotAlpha = 0.11f * verticalFade * verticalFade
                var x = dotSpacing * 0.5f
                while (x < w) {
                    drawCircle(
                        color = Color.White.copy(alpha = dotAlpha),
                        radius = 1.05f,
                        center = Offset(x, y),
                    )
                    x += dotSpacing
                }
                y += dotSpacing
            }

            // 3. Resplandores ambientales laterales teñidos por la emoción seleccionada
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeSecondary.copy(alpha = 0.20f),
                        activePrimary.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.12f, h * 0.52f),
                    radius = w * 0.72f,
                ),
                center = Offset(w * 0.12f, h * 0.52f),
                radius = w * 0.72f,
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeHalo.copy(alpha = 0.18f),
                        brandPurple.copy(alpha = 0.07f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.88f, h * 0.56f),
                    radius = w * 0.68f,
                ),
                center = Offset(w * 0.88f, h * 0.56f),
                radius = w * 0.68f,
            )

            // 4. Resplandor difuso base bajo la onda inferior
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeWavePrimary.copy(alpha = 0.32f),
                        brandPurple.copy(alpha = 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.50f, h * 0.98f),
                    radius = w * 0.92f,
                ),
            )

            // 5. Onda sedosa multicapa inferior teñida dinámicamente por la emoción + morado Arixu
            val ribbonSpecs = listOf(
                RibbonSpec(baseY = 0.905f, amp = 0.036f, freq = 1.9f, phaseShift = 0.0f, alpha = 0.32f, strokePx = 3.2f, fillAlpha = 0.18f),
                RibbonSpec(baseY = 0.925f, amp = 0.044f, freq = 2.3f, phaseShift = 1.15f, alpha = 0.44f, strokePx = 2.6f, fillAlpha = 0.16f),
                RibbonSpec(baseY = 0.945f, amp = 0.032f, freq = 1.55f, phaseShift = 2.4f, alpha = 0.52f, strokePx = 2.2f, fillAlpha = 0.14f),
                RibbonSpec(baseY = 0.960f, amp = 0.028f, freq = 2.8f, phaseShift = 3.7f, alpha = 0.36f, strokePx = 1.8f, fillAlpha = 0.10f),
            )

            val steps = 42
            ribbonSpecs.forEachIndexed { index, spec ->
                val strokePath = Path()
                val fillPath = Path()
                val stepX = w / steps.toFloat()

                for (i in 0..steps) {
                    val x = i * stepX
                    val nx = i.toFloat() / steps.toFloat()
                    // Curvatura envolvente que sube suavemente en los laterales como en la referencia
                    val edgeLift = (1f - sin(nx * PI.toFloat())) * (h * 0.028f)
                    val wave1 = sin((nx * spec.freq * 2.0 * PI + wavePhase + spec.phaseShift)).toFloat()
                    val wave2 = sin((nx * (spec.freq * 0.6f) * 2.0 * PI - wavePhase * 0.7f + index)).toFloat()
                    val py = h * spec.baseY - edgeLift + (wave1 * 0.65f + wave2 * 0.35f) * (h * spec.amp)

                    if (i == 0) {
                        strokePath.moveTo(x, py)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, py)
                    } else {
                        strokePath.lineTo(x, py)
                        fillPath.lineTo(x, py)
                    }
                }
                fillPath.lineTo(w, h)
                fillPath.close()

                val ribbonColorA = if (index % 2 == 0) activeWavePrimary else brandPurple
                val ribbonColorB = if (index % 2 == 0) activeWaveSecondary else activePrimary

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ribbonColorA.copy(alpha = spec.fillAlpha),
                            ribbonColorB.copy(alpha = spec.fillAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        startY = h * 0.82f,
                        endY = h,
                    ),
                )

                drawPath(
                    path = strokePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            ribbonColorB.copy(alpha = spec.alpha * 0.55f),
                            ribbonColorA.copy(alpha = spec.alpha),
                            ribbonColorB.copy(alpha = spec.alpha * 0.9f),
                            brandPurple.copy(alpha = spec.alpha * 0.65f),
                        ),
                    ),
                    style = Stroke(width = spec.strokePx, cap = StrokeCap.Round),
                )
            }
        }
    }
}

private data class RibbonSpec(
    val baseY: Float,
    val amp: Float,
    val freq: Float,
    val phaseShift: Float,
    val alpha: Float,
    val strokePx: Float,
    val fillAlpha: Float,
)
