package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow

/**
 * Distribución horizontal / apaisada (**Sideways**) de `NowPlayingScreen`:
 * - **Columna izquierda:** Cabecera discreta (minimizar, Era, accesos rápidos), portada del temazo
 *   con marco elegante, título + autores/comunidad, barra de progreso interactiva y controles completos.
 * - **Columna derecha:** Panel editorial translúcido con contraste cuidado para letras sincronizadas,
 *   ficha de lore y créditos, mini-anuncio comunitario (con cierre `X`) o cola en curso.
 */
@Composable
fun SidewaysPlayerLayout(
    layoutSpec: PlayerLayoutSpec,
    track: Track,
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    era: Era?,
    accentColor: Color,
    isFavorite: Boolean,
    isLyricsHighlighted: Boolean,
    isVinylMode: Boolean,
    vinylRotationDegreesState: State<Float>,
    isQueueOpen: Boolean,
    isPromoOpen: Boolean,
    showPromoAction: Boolean,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleVinylMode: () -> Unit,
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
    val verticalPad = if (isCompact) 8.dp else 16.dp
    val paneSpacing = if (isCompact) 14.dp else 24.dp

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPad, vertical = verticalPad),
        horizontalArrangement = Arrangement.spacedBy(paneSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // COLUMNA IZQUIERDA: Portada + metadatos + progreso + controles
        BoxWithConstraints(
            modifier = Modifier
                .weight(layoutSpec.leftPaneWeight)
                .fillMaxHeight(),
        ) {
            val useCompactControls = isCompact || maxWidth < 332.dp
            val lyricistsText = remember(track.credits.lyricists) {
                track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
            }
            val secondaryMeta = remember(track.credits.featuredIn, track.credits.producersOrTools, track.style) {
                buildList {
                    track.credits.featuredIn?.takeIf { it.isNotBlank() }?.let(::add)
                    val tools = track.credits.producersOrTools
                        .filter { it.isNotBlank() && !it.equals("Comunidad ImArixu", ignoreCase = true) }
                    if (tools.isNotEmpty()) {
                        add(tools.joinToString(", "))
                    } else if (isEmpty() && track.style.isNotBlank()) {
                        add(track.style)
                    }
                }.joinToString(" · ")
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // 1. Cabecera discreta con gesto de arrastre vertical para minimizar
                SidewaysLeftHeaderBar(
                    eraName = era?.name,
                    accentColor = accentColor,
                    isCompact = isCompact,
                    isVinylMode = isVinylMode,
                    isQueueOpen = isQueueOpen,
                    isPromoOpen = isPromoOpen,
                    showPromoAction = showPromoAction,
                    onCollapse = onCollapse,
                    onToggleVinylMode = onToggleVinylMode,
                    onToggleQueue = onToggleQueue,
                    onOpenPromoAd = onOpenPromoAd,
                    onToggleSidewaysLayout = onToggleSidewaysLayout,
                    modifier = headerDragModifier,
                )

                // 2. Portada enmarcada o vinilo giratorio + título + autores/comunidad
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = if (isCompact) 6.dp else 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (isCompact) {
                        val coverSize = minOf(maxHeight * 0.88f, maxWidth * 0.36f, 126.dp).coerceAtLeast(78.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Crossfade(
                                targetState = isVinylMode,
                                animationSpec = tween(durationMillis = 220),
                                label = "SidewaysCompactArtworkCrossfade",
                            ) { showingVinyl ->
                                if (showingVinyl) {
                                    VinylTurntableArtwork(
                                        title = track.title,
                                        coverUrl = track.coverUrl,
                                        accentColor = accentColor,
                                        isPlaying = playbackMeta.isPlaying,
                                        isBuffering = playbackMeta.isBuffering,
                                        rotationDegreesState = vinylRotationDegreesState,
                                        discSize = coverSize,
                                        showTonearm = false,
                                    )
                                } else {
                                    FramedSidewaysArtwork(
                                        title = track.title,
                                        coverUrl = track.coverUrl,
                                        accentColor = accentColor,
                                        isPlaying = playbackMeta.isPlaying,
                                        size = coverSize,
                                        cornerRadius = 13.dp,
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = lyricistsText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = Color.White.copy(alpha = 0.84f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (secondaryMeta.isNotBlank()) {
                                    Text(
                                        text = secondaryMeta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.58f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    } else {
                        val coverSize = minOf(maxHeight * 0.62f, maxWidth * 0.72f, 256.dp).coerceAtLeast(148.dp)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Crossfade(
                                    targetState = isVinylMode,
                                    animationSpec = tween(durationMillis = 240),
                                    label = "SidewaysWideArtworkCrossfade",
                                ) { showingVinyl ->
                                    if (showingVinyl) {
                                        VinylTurntableArtwork(
                                            title = track.title,
                                            coverUrl = track.coverUrl,
                                            accentColor = accentColor,
                                            isPlaying = playbackMeta.isPlaying,
                                            isBuffering = playbackMeta.isBuffering,
                                            rotationDegreesState = vinylRotationDegreesState,
                                            discSize = coverSize,
                                            showTonearm = coverSize >= 158.dp,
                                        )
                                    } else {
                                        Box(contentAlignment = Alignment.Center) {
                                            Box(
                                                modifier = Modifier
                                                    .size(coverSize + 52.dp)
                                                    .background(
                                                        brush = Brush.radialGradient(
                                                            colors = listOf(
                                                                accentColor.copy(alpha = 0.26f),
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
                                                cornerRadius = 18.dp,
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        lineHeight = 29.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = lyricistsText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = Color.White.copy(alpha = 0.86f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (secondaryMeta.isNotBlank()) {
                                    Text(
                                        text = secondaryMeta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.60f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Banner de error opcional + barra de progreso + controles completos
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp),
                ) {
                    if (errorBanner != null) {
                        errorBanner()
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    PlayerProgressBar(
                        trackId = track.id,
                        fallbackDurationSec = track.durationSec,
                        progressStateFlow = progressStateFlow,
                        activeColor = ArixuColors.AccentActive,
                        onSeekTo = onSeekTo,
                        compact = isCompact,
                    )

                    PlayerControlBar(
                        playbackMeta = playbackMeta,
                        isFavorite = isFavorite,
                        isLyricsVisible = isLyricsHighlighted,
                        activeColor = ArixuColors.AccentActive,
                        onToggleFavorite = onToggleFavorite,
                        onToggleShuffle = onToggleShuffle,
                        onPrevious = onPrevious,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext,
                        onCycleRepeatMode = onCycleRepeatMode,
                        onToggleLyrics = onToggleLyrics,
                        compact = useCompactControls,
                    )
                }
            }
        }

        // COLUMNA DERECHA: Panel editorial translúcido para letras / lore / promo / cola
        Surface(
            modifier = Modifier
                .weight(layoutSpec.rightPaneWeight)
                .fillMaxHeight(),
            shape = RoundedCornerShape(if (isCompact) 16.dp else 20.dp),
            color = ArixuColors.Surface.copy(alpha = 0.54f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isCompact) 12.dp else 18.dp,
                        vertical = if (isCompact) 8.dp else 14.dp,
                    ),
            ) {
                rightPaneContent()
            }
        }
    }
}

@Composable
private fun SidewaysLeftHeaderBar(
    eraName: String?,
    accentColor: Color,
    isCompact: Boolean,
    isVinylMode: Boolean,
    isQueueOpen: Boolean,
    isPromoOpen: Boolean,
    showPromoAction: Boolean,
    onCollapse: () -> Unit,
    onToggleVinylMode: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenPromoAd: (() -> Unit)?,
    onToggleSidewaysLayout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionSize = if (isCompact) 34.dp else 38.dp
    val iconSize = if (isCompact) 17.dp else 19.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                shape = CircleShape,
                color = ArixuColors.Surface.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.size(actionSize),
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

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ArixuColors.Surface.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = eraName?.uppercase() ?: "ARIXUMUSIC",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 9.sp else 10.sp,
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        horizontal = if (isCompact) 9.dp else 11.dp,
                        vertical = if (isCompact) 4.dp else 5.dp,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SidewaysHeaderIconButton(
                icon = ArixuIcons.VinylDisc,
                contentDescription = if (isVinylMode) "Cambiar a portada estándar" else "Activar estilo vinilo",
                active = isVinylMode,
                activeColor = ArixuColors.AccentActive,
                size = actionSize,
                iconSize = iconSize,
                onClick = onToggleVinylMode,
            )

            if (showPromoAction && onOpenPromoAd != null) {
                SidewaysHeaderIconButton(
                    icon = ArixuIcons.Sparkles,
                    contentDescription = "Ver tarjeta promocional de ImArixu",
                    active = isPromoOpen,
                    activeColor = accentColor,
                    size = actionSize,
                    iconSize = iconSize,
                    onClick = onOpenPromoAd,
                )
            }

            SidewaysHeaderIconButton(
                icon = ArixuIcons.QueueMusic,
                contentDescription = if (isQueueOpen) "Cerrar cola" else "Ver cola de reproducción",
                active = isQueueOpen,
                activeColor = ArixuColors.AccentActive,
                size = actionSize,
                iconSize = iconSize,
                onClick = onToggleQueue,
            )

            SidewaysHeaderIconButton(
                icon = ArixuIcons.SplitLayout,
                contentDescription = "Cambiar a vista vertical centrada",
                active = true,
                activeColor = ArixuColors.AccentActive,
                size = actionSize,
                iconSize = iconSize,
                onClick = onToggleSidewaysLayout,
            )
        }
    }
}

@Composable
private fun SidewaysHeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (active) {
            activeColor.copy(alpha = 0.22f)
        } else {
            ArixuColors.Surface.copy(alpha = 0.62f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (active) activeColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
        ),
        modifier = Modifier.size(size),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeColor else Color.White.copy(alpha = 0.90f),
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
    size: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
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
            .shadow(elevation = 16.dp, shape = frameShape)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = frameShape,
            ),
    )
}
