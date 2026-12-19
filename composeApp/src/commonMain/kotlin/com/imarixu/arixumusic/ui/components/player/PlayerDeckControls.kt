package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.imarixu.arixumusic.domain.settings.ThemePresetOption
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuPalette
import com.imarixu.arixumusic.ui.theme.LocalArixuPalette
import com.imarixu.arixumusic.ui.theme.LocalArixuThemePreset
import com.imarixu.arixumusic.ui.theme.contrastingInkOn
import kotlinx.coroutines.flow.StateFlow

/**
 * Resuelve un color cromático de alto contraste para marcar controles activos de reproducción
 * (como Aleatorio o Repetir cola). En el tema Negro Puro, donde `accentActive` es platino casi blanco,
 * recurre a `accentInfo` para que el estado activo siempre se distinga por color frente a iconos blancos.
 */
fun resolvePlaybackToggleActiveColor(
    preset: ThemePresetOption,
    palette: ArixuPalette,
): Color = when (preset) {
    ThemePresetOption.PURE_BLACK -> palette.accentInfo
    else -> palette.accentActive
}

/**
 * Resuelve el color activo del botón de repetición según [repeatMode]:
 * - [RepeatMode.ALL]: color principal activo del tema (o `accentInfo` en Negro Puro).
 * - [RepeatMode.ONE]: color secundario diferenciado (`accentInfo`, o morado Arixu en Negro Puro)
 *   para distinguir de un vistazo bucle de cola vs bucle de una sola pista.
 */
fun resolveRepeatModeActiveColor(
    repeatMode: RepeatMode,
    preset: ThemePresetOption,
    palette: ArixuPalette,
): Color = when (repeatMode) {
    RepeatMode.ONE -> when (preset) {
        ThemePresetOption.PURE_BLACK -> ArixuColors.AccentDefault
        else -> palette.accentInfo
    }
    RepeatMode.ALL,
    RepeatMode.OFF,
    -> resolvePlaybackToggleActiveColor(preset = preset, palette = palette)
}

@Composable
fun playbackToggleActiveColor(): Color = resolvePlaybackToggleActiveColor(
    preset = LocalArixuThemePreset.current,
    palette = LocalArixuPalette.current,
)

@Composable
fun playbackRepeatActiveColor(repeatMode: RepeatMode): Color = resolveRepeatModeActiveColor(
    repeatMode = repeatMode,
    preset = LocalArixuThemePreset.current,
    palette = LocalArixuPalette.current,
)

fun repeatModeContentDescription(repeatMode: RepeatMode): String = when (repeatMode) {
    RepeatMode.OFF -> "Repetir desactivado"
    RepeatMode.ALL -> "Repetir cola en bucle"
    RepeatMode.ONE -> "Repetir canción en bucle"
}

fun shuffleContentDescription(shuffleEnabled: Boolean): String =
    if (shuffleEnabled) "Aleatorio activado" else "Aleatorio desactivado"

private val CapsuleShape = RoundedCornerShape(999.dp)
private val PlaybackDeckShape = RoundedCornerShape(24.dp)
private val PlaySquircleShape = RoundedCornerShape(17.dp)

/**
 * Cápsula semitransparente oscura de controles principales (`Anterior · Play/Pausa · Siguiente`),
 * con botón central cuadrado redondeado (*squircle*) en el color de acento activo — fiel a la referencia visual.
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
    val onAccent = ArixuColors.OnAccentActive
    val capsuleHeight = if (compact) 56.dp else 70.dp
    val playWidth = if (compact) 48.dp else 62.dp
    val playHeight = if (compact) 44.dp else 54.dp
    val skipButtonSize = if (compact) 42.dp else 48.dp
    val skipIconSize = if (compact) 24.dp else 28.dp
    val playIconSize = if (compact) 25.dp else 30.dp

    Surface(
        modifier = modifier.height(capsuleHeight),
        shape = PlaybackDeckShape,
        color = Color.Black.copy(alpha = 0.32f),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 14.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp),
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

            // Botón Play / Pause protagonista tipo squircle en el acento del tema
            Surface(
                modifier = Modifier
                    .width(playWidth)
                    .height(playHeight)
                    .clip(PlaySquircleShape)
                    .clickable(role = Role.Button, onClick = onTogglePlayPause),
                shape = PlaySquircleShape,
                color = accent,
                shadowElevation = 6.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (playbackMeta.isBuffering) {
                        CircularProgressIndicator(
                            color = onAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(if (compact) 20.dp else 24.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackMeta.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                            contentDescription = if (playbackMeta.isPlaying) "Pausar" else "Reproducir",
                            tint = onAccent,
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
 * Barra vertical minimalista y flotante de volumen (`+` / barra fina blanca / `-`) sin caja pesada,
 * fiel a la estética de la referencia y conectada en tiempo real a [volumeStateFlow].
 */
@Composable
fun MinimalVerticalVolumeBar(
    volumeStateFlow: StateFlow<Float>,
    onSetVolume: (Float) -> Unit,
    height: Dp = 224.dp,
    modifier: Modifier = Modifier,
) {
    val volume by volumeStateFlow.collectAsState()
    val clampedVolume = volume.coerceIn(0f, 1f)
    var trackHeightPx by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = modifier
            .width(42.dp)
            .height(height),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Icono + arriba (+10%)
        Box(
            modifier = Modifier
                .size(32.dp)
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

        // Barra vertical estilizada y luminosa con área táctil amplia (42 dp)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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
                    .width(5.5.dp)
                    .fillMaxHeight(),
            ) {
                val corner = CornerRadius(size.width / 2f, size.width / 2f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner,
                )
                val fillHeight = (size.height * clampedVolume).coerceIn(0f, size.height)
                if (fillHeight > 1f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.96f),
                        topLeft = Offset(0f, size.height - fillHeight),
                        size = Size(size.width, fillHeight),
                        cornerRadius = corner,
                    )
                }
            }
        }

        // Icono - abajo (-10%)
        Box(
            modifier = Modifier
                .size(32.dp)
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
                tint = Color.White.copy(alpha = if (clampedVolume <= 0.01f) 0.50f else 0.82f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

/**
 * Columna izquierda de iconos flotantes minimalistas sin caja (Letras, Cola, Aleatorio, Repetir),
 * fiel al margen izquierdo de la referencia visual.
 */
@Composable
fun FloatingSideActionsColumn(
    isLyricsActive: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    height: Dp = 200.dp,
    modifier: Modifier = Modifier,
) {
    val repeatActive = repeatMode != RepeatMode.OFF
    val repeatIcon = if (repeatMode == RepeatMode.ONE) ArixuIcons.RepeatOne else ArixuIcons.Repeat
    val toggleActiveColor = playbackToggleActiveColor()
    val repeatActiveColor = playbackRepeatActiveColor(repeatMode)

    Column(
        modifier = modifier
            .width(42.dp)
            .height(height),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        FloatingSideIconButton(
            icon = ArixuIcons.LyricsLines,
            contentDescription = "Letras",
            active = isLyricsActive,
            activeColor = toggleActiveColor,
            onClick = onToggleLyrics,
        )
        FloatingSideIconButton(
            icon = ArixuIcons.QueueMusic,
            contentDescription = "Cola de reproducción",
            active = false,
            activeColor = toggleActiveColor,
            onClick = onOpenQueue,
        )
        FloatingSideIconButton(
            icon = ArixuIcons.Shuffle,
            contentDescription = shuffleContentDescription(shuffleEnabled),
            active = shuffleEnabled,
            activeColor = toggleActiveColor,
            onClick = onToggleShuffle,
        )
        FloatingSideIconButton(
            icon = repeatIcon,
            contentDescription = repeatModeContentDescription(repeatMode),
            active = repeatActive,
            activeColor = repeatActiveColor,
            onClick = onCycleRepeatMode,
        )
    }
}

@Composable
private fun FloatingSideIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (active) activeColor else Color.Transparent,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "FloatingSideIconContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) Color.White.copy(alpha = 0.36f) else Color.Transparent,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "FloatingSideIconBorder",
    )
    val tint by animateColorAsState(
        targetValue = if (active) contrastingInkOn(activeColor) else Color.White.copy(alpha = 0.72f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "FloatingSideIconTint",
    )

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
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
    val toggleActiveColor = playbackToggleActiveColor()
    val repeatActiveColor = playbackRepeatActiveColor(repeatMode)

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
                activeColor = toggleActiveColor,
                onClick = onToggleLyrics,
            )
            RailActionButton(
                icon = ArixuIcons.QueueMusic,
                contentDescription = "Cola de reproducción",
                active = false,
                activeColor = toggleActiveColor,
                onClick = onOpenQueue,
            )
            RailActionButton(
                icon = ArixuIcons.Shuffle,
                contentDescription = shuffleContentDescription(shuffleEnabled),
                active = shuffleEnabled,
                activeColor = toggleActiveColor,
                onClick = onToggleShuffle,
            )
            RailActionButton(
                icon = repeatIcon,
                contentDescription = repeatModeContentDescription(repeatMode),
                active = repeatActive,
                activeColor = repeatActiveColor,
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
    activeColor: Color,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (active) activeColor else Color.Transparent,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "RailIconContainer",
    )
    val tint by animateColorAsState(
        targetValue = if (active) contrastingInkOn(activeColor) else Color.White.copy(alpha = 0.72f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "RailIconTint",
    )

    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(containerColor)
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
