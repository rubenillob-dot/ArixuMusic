package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuFavoriteIcon
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.contrastingInkOn
import kotlinx.coroutines.flow.StateFlow

/**
 * Distribución horizontal / apaisada (**Sideways**) rediseñada al estilo editorial de referencia:
 * - **Izquierda:** Portada enmarcada o vinilo giratorio de gran presencia con recorte editorial limpio
 *   y botón discreto de colapsar en la esquina superior segura.
 * - **Derecha:**
 *   - Arriba: selector minimalista (`Portada` · `Vinilo` · `Letras`) + accesos rápidos
 *     (favorito, cola, aleatorio, repetir, comunidad y cambio de vista) + metadatos compactos.
 *   - Centro: panel translúcido con letras sincronizadas (o estado rico sin letra / mini-anuncio con `X` / cola).
 *   - Abajo: barra de progreso fina integrada + cápsula semitransparente (`Anterior · Play/Pausa · Siguiente`)
 *     junto al control de volumen sincronizado con la plataforma.
 */
@Composable
fun SidewaysPlayerLayout(
    layoutSpec: PlayerLayoutSpec,
    track: Track,
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    volumeStateFlow: StateFlow<Float>,
    era: Era?,
    accentColor: Color,
    isFavorite: Boolean,
    selectedVisualTab: PlayerVisualTab,
    isVinylArtwork: Boolean,
    vinylRotationDegreesState: State<Float>,
    isQueueOpen: Boolean,
    isPromoOpen: Boolean,
    showPromoAction: Boolean,
    onCollapse: () -> Unit,
    onSelectVisualTab: (PlayerVisualTab) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetVolume: (Float) -> Unit,
    onToggleQueue: () -> Unit,
    onOpenPromoAd: (() -> Unit)?,
    onToggleSidewaysLayout: () -> Unit,
    errorBanner: (@Composable () -> Unit)?,
    headerDragModifier: Modifier,
    rightPaneContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCompact = layoutSpec.density == SidewaysDensity.COMPACT_LANDSCAPE
    val horizontalPad = if (isCompact) 14.dp else 26.dp
    val verticalPad = if (isCompact) 8.dp else 18.dp
    val paneSpacing = if (isCompact) 14.dp else 26.dp
    val lyricistsText = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPad, vertical = verticalPad),
        horizontalArrangement = Arrangement.spacedBy(paneSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // ZONA IZQUIERDA: Protagonismo total para la portada enmarcada o el vinilo giratorio
        BoxWithConstraints(
            modifier = Modifier
                .weight(layoutSpec.leftPaneWeight)
                .fillMaxHeight()
                .clip(RoundedCornerShape(if (isCompact) 18.dp else 24.dp))
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            val containerWidth = maxWidth
            val containerHeight = maxHeight

            Crossfade(
                targetState = isVinylArtwork,
                animationSpec = tween(durationMillis = 240),
                label = "SidewaysLeftArtworkCrossfade",
                modifier = Modifier.fillMaxSize(),
            ) { showingVinyl ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (showingVinyl) {
                        // Vinilo de gran presencia con 80% de portada protagonista y recorte hacia la izquierda
                        // manteniendo margen limpio respecto a la columna de letras de la derecha.
                        val discSize = minOf(containerWidth * 1.04f, containerHeight * 0.94f, 424.dp)
                            .coerceAtLeast(180.dp)
                        val leftBleed = (discSize * 0.12f).coerceAtMost(36.dp)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(discSize * 0.94f)
                                    .offset(x = -leftBleed)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                accentColor.copy(alpha = if (playbackMeta.isPlaying) 0.24f else 0.14f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )

                            VinylDiscPlatter(
                                title = track.title,
                                coverUrl = track.coverUrl,
                                accentColor = accentColor,
                                isPlaying = playbackMeta.isPlaying,
                                isBuffering = playbackMeta.isBuffering,
                                rotationDegreesState = vinylRotationDegreesState,
                                discSize = discSize,
                                modifier = Modifier.offset(x = -leftBleed),
                            )
                        }
                    } else {
                        val coverSize = minOf(containerWidth * 0.88f, containerHeight * 0.86f, 360.dp)
                            .coerceAtLeast(156.dp)
                        val cornerRadius = if (isCompact) 16.dp else 22.dp
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(coverSize + 54.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                accentColor.copy(alpha = 0.28f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                            FramedSidewaysArtwork(
                                title = track.title,
                                coverUrl = track.coverUrl,
                                accentColor = accentColor,
                                isPlaying = playbackMeta.isPlaying,
                                size = coverSize,
                                cornerRadius = cornerRadius,
                            )
                        }
                    }
                }
            }

            // Botón discreto de colapsar en la esquina superior izquierda (dentro de safe areas)
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.36f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = headerDragModifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(if (isCompact) 34.dp else 38.dp),
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = ArixuIcons.ChevronDown,
                        contentDescription = "Minimizar reproductor",
                        tint = Color.White,
                        modifier = Modifier.size(if (isCompact) 20.dp else 22.dp),
                    )
                }
            }
        }

        // ZONA DERECHA: Selector minimalista + metadatos + letras/contenido + progreso + cápsula + volumen
        Column(
            modifier = Modifier
                .weight(layoutSpec.rightPaneWeight)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
        ) {
            // 1. Cabecera superior: selector Portada | Vinilo | Letras + accesos rápidos
            Row(
                modifier = headerDragModifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerVisualModeSwitcher(
                    selectedTab = selectedVisualTab,
                    onSelectTab = onSelectVisualTab,
                    compact = isCompact,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
                ) {
                    val btnSize = if (isCompact) 30.dp else 34.dp
                    val iconSize = if (isCompact) 15.dp else 17.dp
                    val repeatActive = playbackMeta.repeatMode != RepeatMode.OFF
                    val repeatIcon = if (playbackMeta.repeatMode == RepeatMode.ONE) {
                        ArixuIcons.RepeatOne
                    } else {
                        ArixuIcons.Repeat
                    }
                    val toggleActiveColor = playbackToggleActiveColor()
                    val repeatActiveColor = playbackRepeatActiveColor(playbackMeta.repeatMode)

                    // Favorito Arixu
                    Surface(
                        shape = CircleShape,
                        color = if (isFavorite) {
                            toggleActiveColor.copy(alpha = 0.20f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isFavorite) toggleActiveColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier
                            .size(btnSize)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onToggleFavorite),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ArixuFavoriteIcon(
                                isFavorite = isFavorite,
                                size = if (isCompact) 18.dp else 20.dp,
                                activeAccentColor = toggleActiveColor,
                            )
                        }
                    }

                    SidewaysHeaderIconButton(
                        icon = ArixuIcons.Shuffle,
                        contentDescription = shuffleContentDescription(playbackMeta.shuffleEnabled),
                        active = playbackMeta.shuffleEnabled,
                        activeColor = toggleActiveColor,
                        size = btnSize,
                        iconSize = iconSize,
                        onClick = onToggleShuffle,
                    )

                    SidewaysHeaderIconButton(
                        icon = repeatIcon,
                        contentDescription = repeatModeContentDescription(playbackMeta.repeatMode),
                        active = repeatActive,
                        activeColor = repeatActiveColor,
                        size = btnSize,
                        iconSize = iconSize,
                        onClick = onCycleRepeatMode,
                    )

                    SidewaysHeaderIconButton(
                        icon = ArixuIcons.QueueMusic,
                        contentDescription = if (isQueueOpen) "Cerrar cola" else "Ver cola",
                        active = isQueueOpen,
                        activeColor = toggleActiveColor,
                        size = btnSize,
                        iconSize = iconSize,
                        onClick = onToggleQueue,
                    )

                    if (showPromoAction && onOpenPromoAd != null) {
                        SidewaysHeaderIconButton(
                            icon = ArixuIcons.Sparkles,
                            contentDescription = "Anuncios comunidad",
                            active = isPromoOpen,
                            activeColor = accentColor,
                            size = btnSize,
                            iconSize = iconSize,
                            onClick = onOpenPromoAd,
                        )
                    }

                    SidewaysHeaderIconButton(
                        icon = ArixuIcons.SplitLayout,
                        contentDescription = "Cambiar a vista vertical centrada",
                        active = false,
                        activeColor = ArixuColors.AccentActive,
                        size = btnSize,
                        iconSize = iconSize,
                        onClick = onToggleSidewaysLayout,
                    )
                }
            }

            // 2. Franja compacta de metadatos (título, artista/comunidad y Era)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (isCompact) 16.sp else 20.sp,
                            lineHeight = if (isCompact) 20.sp else 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = lyricistsText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (isCompact) 11.5.sp else 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                era?.name?.takeIf { it.isNotBlank() }?.let { eraName ->
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
                    ) {
                        Text(
                            text = eraName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (isCompact) 8.5.sp else 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // 3. Zona central: letras sincronizadas / estado sin letra / mini-anuncio / cola
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(if (isCompact) 14.dp else 18.dp),
                color = ArixuColors.Surface.copy(alpha = 0.44f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isCompact) 10.dp else 16.dp,
                            vertical = if (isCompact) 6.dp else 12.dp,
                        ),
                ) {
                    rightPaneContent()
                }
            }

            if (errorBanner != null) {
                errorBanner()
            }

            // 4. Zona inferior: progreso fino + cápsula principal + control de volumen
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp),
            ) {
                PlayerProgressBar(
                    trackId = track.id,
                    fallbackDurationSec = track.durationSec,
                    progressStateFlow = progressStateFlow,
                    activeColor = ArixuColors.AccentActive,
                    onSeekTo = onSeekTo,
                    compact = isCompact,
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val showInlineVolume = maxWidth >= 340.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (showInlineVolume) {
                            Arrangement.SpaceBetween
                        } else {
                            Arrangement.Center
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlaybackCapsuleControls(
                            playbackMeta = playbackMeta,
                            onPrevious = onPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            compact = isCompact,
                        )

                        if (showInlineVolume) {
                            CompactHorizontalVolumeControl(
                                volumeStateFlow = volumeStateFlow,
                                onSetVolume = onSetVolume,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidewaysHeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (active) activeColor else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "SidewaysHeaderIconContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "SidewaysHeaderIconBorder",
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) contrastingInkOn(activeColor) else Color.White.copy(alpha = 0.78f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "SidewaysHeaderIconTint",
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = borderColor,
        ),
        modifier = Modifier.size(size),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun FramedSidewaysArtwork(
    title: String,
    coverUrl: String,
    accentColor: Color,
    isPlaying: Boolean,
    size: Dp,
    cornerRadius: Dp,
) {
    val frameShape = RoundedCornerShape(cornerRadius)
    CoverArtwork(
        title = title,
        coverUrl = coverUrl,
        accentColor = accentColor,
        size = size,
        cornerRadius = cornerRadius,
        isPlayingIndicator = isPlaying,
        modifier = Modifier
            .shadow(elevation = 18.dp, shape = frameShape)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = frameShape,
            ),
    )
}
