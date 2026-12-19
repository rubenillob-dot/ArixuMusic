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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Geometría exacta y acotada de un arco circular inferior (sonrisa sutil bajo el vinilo):
 * se calcula a partir de la semicuerda `w` y la flecha (sagitta) `h` para garantizar que el arco
 * completo (extremos `0f`, centro `0.5f` y `1f`) permanezca siempre 100 % dentro del Canvas
 * sin recortes ni segmentos rectos sueltos en ningún tamaño de pantalla.
 */
data class CurvedArcGeometry(
    val center: Offset,
    val radius: Float,
    val startAngleDegrees: Float,
    val sweepAngleDegrees: Float,
    val leftX: Float,
    val rightX: Float,
    val topY: Float,
    val bottomY: Float,
) {
    fun angleDegreesAt(fraction: Float): Float =
        startAngleDegrees + sweepAngleDegrees * fraction.coerceIn(0f, 1f)

    fun pointAt(fraction: Float): Offset {
        val rad = angleDegreesAt(fraction) * (PI / 180.0)
        return Offset(
            x = center.x + (radius * cos(rad)).toFloat(),
            y = center.y + (radius * sin(rad)).toFloat(),
        )
    }

    fun fractionFromX(xPx: Float): Float {
        val span = (rightX - leftX).coerceAtLeast(1f)
        return ((xPx - leftX) / span).coerceIn(0f, 1f)
    }
}

/**
 * Matemáticas puras del progreso curvo (arco inferior acompañando la silueta del vinilo).
 * Verificable en tests multiplataforma.
 */
object CurvedProgressMath {
    const val ARC_SAMPLE_SEGMENTS: Int = 48

    fun resolveArcGeometry(
        widthPx: Float,
        heightPx: Float,
        horizontalInsetPx: Float,
        topPaddingPx: Float,
        bottomPaddingPx: Float,
        maxSagittaPx: Float,
    ): CurvedArcGeometry {
        val safeWidth = widthPx.coerceAtLeast(4f)
        val safeHeight = heightPx.coerceAtLeast(4f)
        val clampedInset = horizontalInsetPx.coerceIn(0f, (safeWidth / 2f) - 2f)
        val leftX = clampedInset
        val rightX = (safeWidth - clampedInset).coerceAtLeast(leftX + 2f)
        val chordHalf = ((rightX - leftX) / 2f).coerceAtLeast(1f)

        val availableSagitta = (safeHeight - topPaddingPx - bottomPaddingPx).coerceAtLeast(2f)
        val sagitta = minOf(maxSagittaPx.coerceAtLeast(2f), availableSagitta, chordHalf * 0.45f)
        val topY = topPaddingPx
        val bottomY = topY + sagitta

        // Radio exacto del círculo único que pasa por (leftX, topY), (midX, bottomY) y (rightX, topY)
        val radius = (chordHalf * chordHalf + sagitta * sagitta) / (2f * sagitta)
        val center = Offset(x = safeWidth / 2f, y = bottomY - radius)
        val halfSweepDegrees = (atan2(chordHalf.toDouble(), (radius - sagitta).toDouble()) * (180.0 / PI)).toFloat()

        return CurvedArcGeometry(
            center = center,
            radius = radius,
            startAngleDegrees = 90f + halfSweepDegrees,
            sweepAngleDegrees = -2f * halfSweepDegrees,
            leftX = leftX,
            rightX = rightX,
            topY = topY,
            bottomY = bottomY,
        )
    }

    fun fractionFromHorizontalPosition(xPx: Float, widthPx: Float, horizontalInsetPx: Float = 0f): Float {
        val usable = (widthPx - horizontalInsetPx * 2f).coerceAtLeast(1f)
        return ((xPx - horizontalInsetPx) / usable).coerceIn(0f, 1f)
    }

    fun buildArcPath(
        geometry: CurvedArcGeometry,
        endFraction: Float,
        segments: Int = ARC_SAMPLE_SEGMENTS,
    ): Path {
        val clampedEnd = endFraction.coerceIn(0f, 1f)
        val path = Path()
        val start = geometry.pointAt(0f)
        path.moveTo(start.x, start.y)
        if (clampedEnd <= 0.0001f) {
            return path
        }
        val steps = (segments * clampedEnd).toInt().coerceAtLeast(2)
        for (i in 1..steps) {
            val t = clampedEnd * (i.toFloat() / steps.toFloat())
            val pt = geometry.pointAt(t)
            path.lineTo(pt.x, pt.y)
        }
        return path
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
    val thumbGlowColor = activeColor.copy(alpha = 0.34f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { boxWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(trackId, effectiveDurationMs) {
                detectTapGestures { offset ->
                    val frac = CurvedProgressMath.fractionFromHorizontalPosition(
                        xPx = offset.x,
                        widthPx = boxWidthPx,
                        horizontalInsetPx = 22.dp.toPx(),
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
                            horizontalInsetPx = 22.dp.toPx(),
                        )
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        scrubbingFraction = CurvedProgressMath.fractionFromHorizontalPosition(
                            xPx = change.position.x,
                            widthPx = boxWidthPx,
                            horizontalInsetPx = 22.dp.toPx(),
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
            val geometry = CurvedProgressMath.resolveArcGeometry(
                widthPx = size.width,
                heightPx = size.height,
                horizontalInsetPx = 22.dp.toPx(),
                topPaddingPx = 8.dp.toPx(),
                bottomPaddingPx = 20.dp.toPx(),
                maxSagittaPx = 18.dp.toPx(),
            )

            val trackStroke = Stroke(
                width = 1.75.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            val activeStroke = Stroke(
                width = 2.25.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )

            // Tramo completo inactivo y tramo activo compartiendo exactamente el mismo Path paramétrico
            val fullArcPath = CurvedProgressMath.buildArcPath(geometry, endFraction = 1f)
            drawPath(
                path = fullArcPath,
                color = inactiveTrackColor,
                style = trackStroke,
            )

            val clampedFrac = displayedFraction.coerceIn(0f, 1f)
            if (clampedFrac > 0.002f) {
                val activeArcPath = CurvedProgressMath.buildArcPath(geometry, endFraction = clampedFrac)
                drawPath(
                    path = activeArcPath,
                    color = activeColor,
                    style = activeStroke,
                )
            }

            // Punto deslizable ligero y exacto sobre el mismo arco
            val thumbCenter = geometry.pointAt(clampedFrac)
            val thumbR = if (isScrubbing) 5.6.dp.toPx() else 4.0.dp.toPx()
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

        // Tiempos alineados con limpieza justo debajo de los extremos izquierdo y derecho del arco
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = elapsedText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White.copy(alpha = 0.80f),
            )
            Text(
                text = totalText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.58f),
            )
        }
    }
}
