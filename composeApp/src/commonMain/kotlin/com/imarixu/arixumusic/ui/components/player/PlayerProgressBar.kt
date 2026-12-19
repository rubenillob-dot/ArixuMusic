package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.ui.components.formatTimeSeconds
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Matemáticas puras del progreso curvo (arco inferior acompañando el borde del vinilo gigante).
 * Verificable en tests multiplataforma.
 */
object CurvedProgressMath {
    /** Ángulo inicial en el extremo inferior izquierdo (en grados de Canvas: 0°=derecha, 90°=abajo). */
    const val ARC_START_DEGREES: Float = 132f

    /** Barrido negativo (antihorario) para avanzar de izquierda (132°) a derecha (48°) pasando por abajo (90°). */
    const val ARC_SWEEP_DEGREES: Float = -84f

    fun fractionFromHorizontalPosition(xPx: Float, widthPx: Float, horizontalInsetPx: Float = 0f): Float {
        val usable = (widthPx - horizontalInsetPx * 2f).coerceAtLeast(1f)
        return ((xPx - horizontalInsetPx) / usable).coerceIn(0f, 1f)
    }

    fun angleDegreesForFraction(fraction: Float): Float =
        ARC_START_DEGREES + ARC_SWEEP_DEGREES * fraction.coerceIn(0f, 1f)

    fun pointOnArc(
        center: Offset,
        radius: Float,
        angleDegrees: Float,
    ): Offset {
        val rad = angleDegrees * (PI / 180.0)
        return Offset(
            x = center.x + (radius * cos(rad)).toFloat(),
            y = center.y + (radius * sin(rad)).toFloat(),
        )
    }
}

/**
 * Barra de progreso limpia, fina e integrada (sustituye el bloque grueso de Slider tradicional):
 * pista estilizada de 3 dp con punto luminoso interactivo, soporte táctil/ratón (tap y arrastre)
 * y contadores de tiempo nítidos sin recomponer el resto del reproductor.
 */
@Composable
fun PlayerProgressBar(
    trackId: String,
    fallbackDurationSec: Int,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    activeColor: Color = ArixuColors.AccentActive,
    onSeekTo: (Long) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val progress by progressStateFlow.collectAsState()
    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    var scrubbingFraction by remember(trackId) { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val effectiveDurationMs = if (progress.durationMs > 0L) {
        progress.durationMs
    } else {
        fallbackDurationSec.coerceAtLeast(0) * 1_000L
    }
    val displayedFraction = if (isScrubbing) {
        scrubbingFraction
    } else if (effectiveDurationMs > 0L) {
        (progress.progressMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedProgressMs = if (isScrubbing) {
        (scrubbingFraction * effectiveDurationMs).toLong()
    } else {
        progress.progressMs
    }

    val elapsedSec = (displayedProgressMs / 1_000L).toInt()
    val totalSec = (effectiveDurationMs / 1_000L).toInt()
    val elapsedText = remember(elapsedSec) { formatTimeSeconds(elapsedSec) }
    val totalText = remember(totalSec) { formatTimeSeconds(totalSec) }
    val trackInactiveColor = Color.White.copy(alpha = 0.22f)
    val thumbGlowColor = activeColor.copy(alpha = 0.34f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 22.dp else 26.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(trackId, effectiveDurationMs) {
                    detectTapGestures { offset ->
                        val frac = CurvedProgressMath.fractionFromHorizontalPosition(
                            xPx = offset.x,
                            widthPx = trackWidthPx,
                            horizontalInsetPx = 8.dp.toPx(),
                        )
                        onSeekTo((frac * effectiveDurationMs).toLong())
                    }
                }
                .pointerInput(trackId, effectiveDurationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            isScrubbing = true
                            scrubbingFraction = CurvedProgressMath.fractionFromHorizontalPosition(
                                xPx = start.x,
                                widthPx = trackWidthPx,
                                horizontalInsetPx = 8.dp.toPx(),
                            )
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            scrubbingFraction = CurvedProgressMath.fractionFromHorizontalPosition(
                                xPx = change.position.x,
                                widthPx = trackWidthPx,
                                horizontalInsetPx = 8.dp.toPx(),
                            )
                        },
                        onDragEnd = {
                            val targetMs = (scrubbingFraction * effectiveDurationMs).toLong()
                            isScrubbing = false
                            onSeekTo(targetMs)
                        },
                        onDragCancel = {
                            isScrubbing = false
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 8.dp.toPx()
                val startX = inset
                val endX = (size.width - inset).coerceAtLeast(startX + 1f)
                val centerY = size.height / 2f
                val strokeWidth = if (compact) 2.6.dp.toPx() else 3.dp.toPx()
                val fillX = startX + (endX - startX) * displayedFraction.coerceIn(0f, 1f)

                drawLine(
                    color = trackInactiveColor,
                    start = Offset(startX, centerY),
                    end = Offset(endX, centerY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = activeColor,
                    start = Offset(startX, centerY),
                    end = Offset(fillX, centerY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )

                val thumbRadius = if (isScrubbing) 6.5.dp.toPx() else 4.8.dp.toPx()
                drawCircle(
                    color = thumbGlowColor,
                    radius = thumbRadius * 1.9f,
                    center = Offset(fillX, centerY),
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbRadius,
                    center = Offset(fillX, centerY),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = elapsedText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.72f),
            )
            Text(
                text = totalText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.56f),
            )
        }
    }
}

/**
 * Barra de progreso curva editorial que envuelve el borde inferior del vinilo gigante sangrado:
 * trazo fino semitransparente, progreso luminoso con punto deslizable y tiempos flanqueando el arco.
 */
@Composable
fun CurvedVinylProgressBar(
    trackId: String,
    fallbackDurationSec: Int,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    activeColor: Color = ArixuColors.AccentActive,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by progressStateFlow.collectAsState()
    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    var scrubbingFraction by remember(trackId) { mutableFloatStateOf(0f) }
    var boxWidthPx by remember { mutableFloatStateOf(1f) }

    val effectiveDurationMs = if (progress.durationMs > 0L) {
        progress.durationMs
    } else {
        fallbackDurationSec.coerceAtLeast(0) * 1_000L
    }
    val displayedFraction = if (isScrubbing) {
        scrubbingFraction
    } else if (effectiveDurationMs > 0L) {
        (progress.progressMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedProgressMs = if (isScrubbing) {
        (scrubbingFraction * effectiveDurationMs).toLong()
    } else {
        progress.progressMs
    }

    val elapsedSec = (displayedProgressMs / 1_000L).toInt()
    val totalSec = (effectiveDurationMs / 1_000L).toInt()
    val elapsedText = remember(elapsedSec) { formatTimeSeconds(elapsedSec) }
    val totalText = remember(totalSec) { formatTimeSeconds(totalSec) }
    val inactiveTrackColor = Color.White.copy(alpha = 0.22f)
    val thumbGlowColor = activeColor.copy(alpha = 0.36f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .onSizeChanged { boxWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(trackId, effectiveDurationMs) {
                detectTapGestures { offset ->
                    val frac = CurvedProgressMath.fractionFromHorizontalPosition(
                        xPx = offset.x,
                        widthPx = boxWidthPx,
                        horizontalInsetPx = 30.dp.toPx(),
                    )
                    onSeekTo((frac * effectiveDurationMs).toLong())
                }
            }
            .pointerInput(trackId, effectiveDurationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        isScrubbing = true
                        scrubbingFraction = CurvedProgressMath.fractionFromHorizontalPosition(
                            xPx = start.x,
                            widthPx = boxWidthPx,
                            horizontalInsetPx = 30.dp.toPx(),
                        )
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        scrubbingFraction = CurvedProgressMath.fractionFromHorizontalPosition(
                            xPx = change.position.x,
                            widthPx = boxWidthPx,
                            horizontalInsetPx = 30.dp.toPx(),
                        )
                    },
                    onDragEnd = {
                        val targetMs = (scrubbingFraction * effectiveDurationMs).toLong()
                        isScrubbing = false
                        onSeekTo(targetMs)
                    },
                    onDragCancel = {
                        isScrubbing = false
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val insetX = 30.dp.toPx()
            val chordHalf = ((size.width - insetX * 2f) / 2f).coerceAtLeast(40f)
            // Radio derivado del ancho con barrido más sutil (84°) para abrazar el vinilo sin recargar
            val halfSweepRad = ((84.0 / 2.0) * PI / 180.0)
            val radius = (chordHalf / sin(halfSweepRad)).toFloat()
            val bottomY = size.height - 9.dp.toPx()
            val center = Offset(size.width / 2f, bottomY - radius)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            val trackStroke = 1.75.dp.toPx()
            val activeStroke = 2.25.dp.toPx()

            // Arco completo inactivo (de izquierda 132° a derecha 48° pasando por 90°)
            drawArc(
                color = inactiveTrackColor,
                startAngle = CurvedProgressMath.ARC_START_DEGREES,
                sweepAngle = CurvedProgressMath.ARC_SWEEP_DEGREES,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = trackStroke, cap = StrokeCap.Round),
            )

            // Arco activo de progreso
            val clampedFrac = displayedFraction.coerceIn(0f, 1f)
            if (clampedFrac > 0.001f) {
                drawArc(
                    color = activeColor,
                    startAngle = CurvedProgressMath.ARC_START_DEGREES,
                    sweepAngle = CurvedProgressMath.ARC_SWEEP_DEGREES * clampedFrac,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = activeStroke, cap = StrokeCap.Round),
                )
            }

            // Punto deslizable ligero y luminoso exacto sobre el arco
            val thumbAngle = CurvedProgressMath.angleDegreesForFraction(clampedFrac)
            val thumbCenter = CurvedProgressMath.pointOnArc(
                center = center,
                radius = radius,
                angleDegrees = thumbAngle,
            )
            val thumbR = if (isScrubbing) 5.8.dp.toPx() else 4.0.dp.toPx()
            drawCircle(
                color = thumbGlowColor,
                radius = thumbR * 1.75f,
                center = thumbCenter,
            )
            drawCircle(
                color = Color.White,
                radius = thumbR,
                center = thumbCenter,
            )
        }

        // Tiempos flanqueando con discreción los extremos superiores del arco
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = elapsedText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White.copy(alpha = 0.78f),
            )
            Text(
                text = totalText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.56f),
            )
        }
    }
}
