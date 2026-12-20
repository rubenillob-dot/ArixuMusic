package com.imarixu.arixumusic.ui.components.mood

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.mood.MoodEmotion
import com.imarixu.arixumusic.ui.components.ArixuIcons
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dial semicircular radial con marcas finas, arco luminoso de progreso teñido por la emoción
 * y botón circular central para confirmar el mood y revelar el temazo recomendado.
 */
@Composable
fun MoodCurvedDialSelector(
    selectedIndex: Int,
    totalCount: Int,
    selectedMood: MoodEmotion,
    palette: MoodVisualPalette,
    brandPurple: Color,
    onSelectIndex: (Int) -> Unit,
    onConfirmSelectedMood: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val targetFraction = if (safeTotal <= 1) {
        0.5f
    } else {
        (selectedIndex.coerceIn(0, safeTotal - 1) + 1f) / safeTotal.toFloat()
    }

    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "MoodDialFraction",
    )

    val arcStart by animateColorAsState(
        targetValue = brandPurple,
        animationSpec = tween(360),
        label = "DialArcStart",
    )
    val arcMid by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(360),
        label = "DialArcMid",
    )
    val arcEnd by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(360),
        label = "DialArcEnd",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(174.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Arco radial interactivo con ticks y barra luminosa curva
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp)
                    .pointerInput(safeTotal) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val targetIdx = (frac * (safeTotal - 1)).roundToInt().coerceIn(0, safeTotal - 1)
                            onSelectIndex(targetIdx)
                        }
                    }
                    .pointerInput(safeTotal) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val targetIdx = (frac * (safeTotal - 1)).roundToInt().coerceIn(0, safeTotal - 1)
                            onSelectIndex(targetIdx)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val radius = (w * 0.62f).coerceAtLeast(h * 1.45f)
                val centerX = w * 0.5f
                val centerY = radius + h * 0.14f
                val startDeg = 216f
                val totalSweepDeg = 108f

                // 1. Marcas radiales finas del dial
                val tickCount = 38
                val tickOuterR = radius + 11.dp.toPx()
                val tickInnerR = radius - 11.dp.toPx()
                for (i in 0..tickCount) {
                    val t = i.toFloat() / tickCount.toFloat()
                    val deg = startDeg + t * totalSweepDeg
                    val rad = deg * (PI / 180.0)
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    val p1 = Offset(centerX + tickInnerR * cosA, centerY + tickInnerR * sinA)
                    val p2 = Offset(centerX + tickOuterR * cosA, centerY + tickOuterR * sinA)
                    val isTickMajor = i % 6 == 0
                    drawLine(
                        color = Color.White.copy(alpha = if (isTickMajor) 0.28f else 0.16f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (isTickMajor) 2.2.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // 2. Arco luminoso de selección (glow + barra sólida redondeada)
                val arcRectTopLeft = Offset(centerX - radius, centerY - radius)
                val arcRectSize = Size(radius * 2f, radius * 2f)
                val sweepDeg = (totalSweepDeg * animatedFraction.coerceIn(0.14f, 1f))
                val arcBrush = Brush.horizontalGradient(
                    colors = listOf(
                        arcStart,
                        arcMid,
                        arcEnd,
                    ),
                    startX = 0f,
                    endX = w,
                )

                drawArc(
                    brush = arcBrush,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcRectSize,
                    alpha = 0.24f,
                    style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round),
                )

                drawArc(
                    brush = arcBrush,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcRectSize,
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Botón circular central luminoso (eco directo del botón focal de la referencia)
            Box(
                modifier = Modifier
                    .padding(bottom = 14.dp)
                    .size(80.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    arcMid.copy(alpha = 0.42f),
                                    arcStart.copy(alpha = 0.18f),
                                    Color.Transparent,
                                ),
                                radius = size.minDimension * 0.95f,
                            ),
                            radius = size.minDimension * 0.95f,
                        )
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.88f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.95f), CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = onConfirmSelectedMood,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    arcStart,
                                    arcMid,
                                    arcEnd,
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ArixuIcons.Sparkles,
                        contentDescription = "Elegir ${selectedMood.label} y ver mi temazo",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "Toca para ver tu frase y temazo · ${selectedMood.shortLabel}",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
            ),
            color = Color.White.copy(alpha = 0.78f),
        )
    }
}
