package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow

private val CapsuleShape = RoundedCornerShape(999.dp)

/**
 * Cápsula semitransparente de controles principales (`Anterior · Play/Pausa · Siguiente`),
 * inspirada en las referencias visuales con botón central destacado de alto contraste.
 */
@Composable
fun PlaybackCapsuleControls(
    playbackMeta: PlaybackMetaState,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val accent = ArixuColors.AccentActive
    val capsuleHeight = if (compact) 52.dp else 64.dp
    val playSize = if (compact) 42.dp else 52.dp
    val skipButtonSize = if (compact) 38.dp else 44.dp
    val skipIconSize = if (compact) 23.dp else 26.dp
    val playIconSize = if (compact) 24.dp else 28.dp

    Surface(
        modifier = modifier.height(capsuleHeight),
        shape = CapsuleShape,
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.size(skipButtonSize),
            ) {
                Icon(
                    imageVector = ArixuIcons.SkipPrevious,
                    contentDescription = "Anterior",
                    tint = Color.White,
                    modifier = Modifier.size(skipIconSize),
                )
            }

            // Botón Play / Pause protagonista
            Surface(
                modifier = Modifier
                    .size(playSize)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onTogglePlayPause),
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 6.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val iconTint = Color(0xFF0C0C10)
                    if (playbackMeta.isBuffering) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(if (compact) 20.dp else 24.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackMeta.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                            contentDescription = if (playbackMeta.isPlaying) "Pausar" else "Reproducir",
                            tint = iconTint,
                            modifier = Modifier.size(playIconSize),
                        )
                    }
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.size(skipButtonSize),
            ) {
                Icon(
                    imageVector = ArixuIcons.SkipNext,
                    contentDescription = "Siguiente",
                    tint = Color.White,
                    modifier = Modifier.size(skipIconSize),
                )
            }
        }
    }
}

/**
 * Slider de volumen vertical translúcido con botones `+` / `-` y arrastre táctil/ratón continuo,
 * conectado de forma reactiva a [volumeStateFlow] sin recomponer el resto de `NowPlayingScreen`.
 */
@Composable
fun VerticalVolumeSlider(
    volumeStateFlow: StateFlow<Float>,
    onSetVolume: (Float) -> Unit,
    height: Dp = 178.dp,
    width: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val volume by volumeStateFlow.collectAsState()
    val clampedVolume = volume.coerceIn(0f, 1f)
    val accentColor = ArixuColors.AccentActive
    var trackHeightPx by remember { mutableFloatStateOf(1f) }

    Surface(
        modifier = modifier
            .width(width)
            .height(height),
        shape = CapsuleShape,
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Botón + (+10%)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Subir volumen",
                    ) {
                        onSetVolume((clampedVolume + 0.10f).coerceIn(0f, 1f))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ArixuIcons.Plus,
                    contentDescription = "Subir volumen",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(15.dp),
                )
            }

            // Pista vertical interactiva (arrastre y toque directo)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val next = (1f - (offset.y / trackHeightPx)).coerceIn(0f, 1f)
                            onSetVolume(next)
                        }
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { start ->
                                val next = (1f - (start.y / trackHeightPx)).coerceIn(0f, 1f)
                                onSetVolume(next)
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                val next = (1f - (change.position.y / trackHeightPx)).coerceIn(0f, 1f)
                                onSetVolume(next)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .width(10.dp)
                        .fillMaxHeight(),
                ) {
                    val corner = CornerRadius(size.width / 2f, size.width / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.18f),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = corner,
                    )
                    val fillHeight = (size.height * clampedVolume).coerceIn(0f, size.height)
                    if (fillHeight > 1f) {
                        val topY = size.height - fillHeight
                        drawRoundRect(
                            color = if (clampedVolume > 0.02f) Color.White.copy(alpha = 0.90f) else accentColor,
                            topLeft = Offset(0f, topY),
                            size = Size(size.width, fillHeight),
                            cornerRadius = corner,
                        )
                        // Pequeño detalle de acento en el borde superior del nivel
                        drawCircle(
                            color = accentColor,
                            radius = 2.5.dp.toPx(),
                            center = Offset(size.width / 2f, (topY + 3.dp.toPx()).coerceAtMost(size.height - 3.dp.toPx())),
                        )
                    }
                }
            }

            // Botón - (-10%)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Bajar volumen",
                    ) {
                        onSetVolume((clampedVolume - 0.10f).coerceIn(0f, 1f))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (clampedVolume <= 0.01f) ArixuIcons.VolumeOff else ArixuIcons.Minus,
                    contentDescription = "Bajar volumen",
                    tint = Color.White.copy(alpha = if (clampedVolume <= 0.01f) 0.50f else 0.80f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Control compacto de volumen horizontal para la zona inferior de la vista Sideways en escritorio/tablet.
 */
@Composable
fun CompactHorizontalVolumeControl(
    volumeStateFlow: StateFlow<Float>,
    onSetVolume: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val volume by volumeStateFlow.collectAsState()
    val clamped = volume.coerceIn(0f, 1f)
    val accent = ArixuColors.AccentActive
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    Surface(
        modifier = modifier.height(36.dp),
        shape = CapsuleShape,
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        onSetVolume(if (clamped > 0.02f) 0f else 0.75f)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (clamped <= 0.02f) ArixuIcons.VolumeOff else ArixuIcons.VolumeUp,
                    contentDescription = if (clamped <= 0.02f) "Activar sonido" else "Silenciar",
                    tint = Color.White.copy(alpha = 0.84f),
                    modifier = Modifier.size(16.dp),
                )
            }

            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(22.dp)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            onSetVolume((offset.x / barWidthPx).coerceIn(0f, 1f))
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { start ->
                                onSetVolume((start.x / barWidthPx).coerceIn(0f, 1f))
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                onSetVolume((change.position.x / barWidthPx).coerceIn(0f, 1f))
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height / 2f
                    val fillX = size.width * clamped
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.90f),
                        start = Offset(0f, cy),
                        end = Offset(fillX, cy),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = accent,
                        radius = 3.8.dp.toPx(),
                        center = Offset(fillX.coerceIn(3.dp.toPx(), size.width - 3.dp.toPx()), cy),
                    )
                }
            }
        }
    }
}

/**
 * Columna lateral compacta de acciones secundarias (Letras, Cola, Aleatorio, Repetir)
 * simétrica al slider vertical de volumen en la vista vertical del reproductor.
 */
@Composable
fun SecondaryActionsRail(
    isLyricsActive: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    height: Dp = 148.dp,
    modifier: Modifier = Modifier,
) {
    val repeatActive = repeatMode != RepeatMode.OFF
    val repeatIcon = if (repeatMode == RepeatMode.ONE) ArixuIcons.RepeatOne else ArixuIcons.Repeat

    Surface(
        modifier = modifier
            .width(42.dp)
            .height(height),
        shape = CapsuleShape,
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            RailActionButton(
                icon = ArixuIcons.LyricsLines,
                contentDescription = "Letras",
                active = isLyricsActive,
                onClick = onToggleLyrics,
            )
            RailActionButton(
                icon = ArixuIcons.QueueMusic,
                contentDescription = "Cola de reproducción",
                active = false,
                onClick = onOpenQueue,
            )
            RailActionButton(
                icon = ArixuIcons.Shuffle,
                contentDescription = "Aleatorio",
                active = shuffleEnabled,
                onClick = onToggleShuffle,
            )
            RailActionButton(
                icon = repeatIcon,
                contentDescription = "Repetir: ${repeatMode.name}",
                active = repeatActive,
                onClick = onCycleRepeatMode,
            )
        }
    }
}

@Composable
private fun RailActionButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (active) ArixuColors.AccentActive else Color.White.copy(alpha = 0.78f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "RailIconTint",
    )

    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (active) ArixuColors.AccentActive.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}
