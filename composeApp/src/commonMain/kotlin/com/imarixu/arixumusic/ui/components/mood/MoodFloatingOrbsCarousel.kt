package com.imarixu.arixumusic.ui.components.mood

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.imarixu.arixumusic.domain.mood.MoodEmotion
import com.imarixu.arixumusic.ui.theme.LocalDataSaverMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Carrusel interactivo en arco de orbes flotantes:
 * - Cada emoción flota suavemente con desfase propio (`infiniteRepeatable` ligero, pausado en modo ahorro).
 * - El orbe centrado crece con escala elástica, halo propio y esfera luminosa 3D con expresión facial.
 * - Los orbes vecinos adoptan estética de cápsula oscura con borde brillante de su color e icono lineal.
 * - Soporta toque directo en cualquier orbe y deslizamiento horizontal suave.
 */
@Composable
fun MoodFloatingOrbsCarousel(
    emotions: List<MoodEmotion>,
    selectedIndex: Int,
    onFocusIndex: (Int) -> Unit,
    onConfirmMood: (MoodEmotion) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (emotions.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, emotions.lastIndex)
    val selectedMood = emotions[safeIndex]
    val selectedPalette = remember(selectedMood) { moodVisualPaletteFor(selectedMood) }
    val dataSaverMode = LocalDataSaverMode.current

    val floatCycle = if (dataSaverMode) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "MoodOrbsFloat")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "MoodOrbsPhase",
        )
        value
    }

    val haloPulse = if (dataSaverMode) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "MoodHaloPulse")
        val value by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "MoodHaloScale",
        )
        value
    }

    val pillStartColor by animateColorAsState(
        targetValue = selectedPalette.pillAccentStart,
        animationSpec = tween(320),
        label = "PillStart",
    )
    val pillEndColor by animateColorAsState(
        targetValue = selectedPalette.pillAccentEnd,
        animationSpec = tween(320),
        label = "PillEnd",
    )

    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(safeIndex, emotions.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onDragEnd = { dragAccumulator = 0f },
                        onDragCancel = { dragAccumulator = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulator += dragAmount
                            val thresholdPx = 68f
                            if (dragAccumulator <= -thresholdPx) {
                                val next = (safeIndex + 1) % emotions.size
                                dragAccumulator = 0f
                                onFocusIndex(next)
                            } else if (dragAccumulator >= thresholdPx) {
                                val prev = (safeIndex - 1 + emotions.size) % emotions.size
                                dragAccumulator = 0f
                                onFocusIndex(prev)
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val containerWidth = maxWidth
            val sideSpread = (containerWidth * 0.305f).coerceIn(104.dp, 152.dp)
            val outerSpread = (containerWidth * 0.525f).coerceIn(182.dp, 260.dp)

            emotions.forEachIndexed { index, emotion ->
                val rel = circularRelativeOffset(index = index, center = safeIndex, count = emotions.size)
                val absRel = abs(rel)
                if (absRel <= 2) {
                    val isCenter = rel == 0
                    val palette = remember(emotion) { moodVisualPaletteFor(emotion) }

                    val targetOffsetX = when (rel) {
                        0 -> 0.dp
                        -1 -> -sideSpread
                        1 -> sideSpread
                        -2 -> -outerSpread
                        else -> outerSpread
                    }
                    val targetOffsetY = when (absRel) {
                        0 -> (-10).dp
                        1 -> 18.dp
                        else -> 46.dp
                    }
                    val targetScale = when (absRel) {
                        0 -> 1f
                        1 -> 0.96f
                        else -> 0.80f
                    }
                    val targetAlpha = when (absRel) {
                        0 -> 1f
                        1 -> 0.94f
                        else -> 0.56f
                    }

                    val animatedX by animateDpAsState(
                        targetValue = targetOffsetX,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "OrbX_${emotion.id}",
                    )
                    val animatedY by animateDpAsState(
                        targetValue = targetOffsetY,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "OrbY_${emotion.id}",
                    )
                    val animatedScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "OrbScale_${emotion.id}",
                    )
                    val animatedAlpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = tween(260),
                        label = "OrbAlpha_${emotion.id}",
                    )

                    val floatAmplitudePx = if (isCenter) 7.5f else 5.0f
                    val floatOffsetPx = if (dataSaverMode) {
                        0f
                    } else {
                        sin(floatCycle + index * 1.15f) * floatAmplitudePx
                    }

                    MoodOrbNode(
                        emotion = emotion,
                        palette = palette,
                        isCenter = isCenter,
                        haloPulse = haloPulse,
                        onClick = {
                            if (isCenter) {
                                onConfirmMood(emotion)
                            } else {
                                onFocusIndex(index)
                            }
                        },
                        modifier = Modifier
                            .zIndex(if (isCenter) 3f else if (absRel == 1) 2f else 1f)
                            .offset(x = animatedX, y = animatedY)
                            .graphicsLayer {
                                translationY = floatOffsetPx
                                scaleX = animatedScale
                                scaleY = animatedScale
                                alpha = animatedAlpha
                            },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Píldora del mood enfocado (estilo brillante de la referencia; también clicable para confirmar)
        val pillShape = RoundedCornerShape(999.dp)
        val pillBorderBrush = remember(pillStartColor, pillEndColor) {
            Brush.horizontalGradient(
                colors = listOf(
                    pillStartColor.copy(alpha = 0.92f),
                    pillEndColor.copy(alpha = 0.85f),
                ),
            )
        }
        val pillFillBrush = remember(pillStartColor, pillEndColor) {
            Brush.horizontalGradient(
                colors = listOf(
                    pillStartColor.copy(alpha = 0.34f),
                    Color(0xFF171324).copy(alpha = 0.86f),
                    pillEndColor.copy(alpha = 0.24f),
                ),
            )
        }

        Surface(
            modifier = Modifier
                .clip(pillShape)
                .clickable(
                    role = Role.Button,
                    onClick = { onConfirmMood(selectedMood) },
                ),
            shape = pillShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, pillBorderBrush),
        ) {
            Box(
                modifier = Modifier
                    .background(brush = pillFillBrush)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = selectedMood.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Indicador vertical nítido apuntando al dial curvo inferior
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.92f)),
        )
    }
}

@Composable
private fun MoodOrbNode(
    emotion: MoodEmotion,
    palette: MoodVisualPalette,
    isCenter: Boolean,
    haloPulse: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outerSize = if (isCenter) 118.dp else 68.dp
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(outerSize)
            .semantics {
                contentDescription = if (isCenter) {
                    "Emoción seleccionada: ${emotion.label}. Pulsar para ver recomendación"
                } else {
                    "Seleccionar emoción ${emotion.label}"
                }
            }
            .drawBehind {
                val glowRadius = size.minDimension * if (isCenter) 0.92f * haloPulse else 0.72f
                val glowAlpha = if (isCenter) 0.34f else 0.16f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.halo.copy(alpha = glowAlpha),
                            palette.primary.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                )
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isCenter) {
            // Anillo exterior de cristal con borde degradado
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.22f),
                                Color(0xFF141122).copy(alpha = 0.78f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.4.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.pillAccentStart.copy(alpha = 0.85f),
                                Color.White.copy(alpha = 0.24f),
                                palette.pillAccentEnd.copy(alpha = 0.85f),
                            ),
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Esfera luminosa 3D interna con brillo especular superior + expresión minimalista
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    palette.orbTop,
                                    palette.halo,
                                    palette.orbBottom,
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(120f, 220f),
                            ),
                        )
                        .drawBehind {
                            // Brillo especular suave para efecto de orbe tridimensional
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.34f, size.height * 0.24f),
                                    radius = size.width * 0.48f,
                                ),
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    MoodOrbExpressionGlyph(
                        mood = emotion,
                        tint = Color(0xFF111322),
                        size = 48.dp,
                    )
                }
            }
        } else {
            // Orbe lateral oscuro con aro luminoso individual e icono lineal blanco
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF181525).copy(alpha = 0.90f),
                                Color(0xFF0C0A13).copy(alpha = 0.94f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.82f),
                                palette.secondary.copy(alpha = 0.72f),
                            ),
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                MoodOrbLineIcon(
                    mood = emotion,
                    tint = Color.White.copy(alpha = 0.94f),
                    size = 28.dp,
                )
            }
        }
    }
}

private fun circularRelativeOffset(index: Int, center: Int, count: Int): Int {
    if (count <= 0) return 0
    var diff = (index - center) % count
    if (diff > count / 2) diff -= count
    if (diff < -count / 2) diff += count
    return diff
}
