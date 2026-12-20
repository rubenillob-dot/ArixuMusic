package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow

private val MiniPlayerShape = RoundedCornerShape(12.dp)

/** Umbral de ancho (en dp) a partir del cual el mini-reproductor alinea los 4 controles en una sola fila. */
const val MINI_PLAYER_WIDE_BREAKPOINT_DP: Float = 460f

/**
 * Distribución adaptativa del mini-reproductor según el espacio horizontal disponible:
 * - [COMPACT_TWO_ROW]: móvil estrecho (`< 460dp`), prioriza el espacio completo para título/artista + favorito
 *   arriba y ofrece una franja inferior limpia con **Anterior · Play/Pausa · Siguiente** sin aplastar textos.
 * - [WIDE_SINGLE_ROW]: pantallas anchas, tablets o Web (`>= 460dp`), alinea portada, identidad y los 4 controles
 *   (**Favoritos · Anterior · Play/Pausa · Siguiente**) en una única fila con áreas táctiles cómodas.
 */
enum class MiniPlayerLayoutMode {
    COMPACT_TWO_ROW,
    WIDE_SINGLE_ROW,
}

fun resolveMiniPlayerLayoutMode(availableWidthDp: Float): MiniPlayerLayoutMode =
    if (availableWidthDp >= MINI_PLAYER_WIDE_BREAKPOINT_DP) {
        MiniPlayerLayoutMode.WIDE_SINGLE_ROW
    } else {
        MiniPlayerLayoutMode.COMPACT_TWO_ROW
    }

/**
 * Barra flotante editorial del reproductor situada sobre la navegación inferior:
 * - Estética oscura/clara adaptada al tema activo con acento morado controlado de ArixuMusic.
 * - Controles de **Anterior**, **Play/Pausa**, **Siguiente** y **Favoritos** conectados al estado real de la cola
 *   (respetando modo aleatorio y repetición sin cortar la reproducción).
 * - Tocar la barra abre el reproductor completo (`NowPlayingScreen`).
 */
@Composable
fun MiniPlayerBar(
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val track = playbackMeta.currentTrack ?: return
    val briefCredits = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val isDark = ArixuColors.IsDark
    val surfaceColor = ArixuColors.Surface
    val borderSubtle = ArixuColors.BorderSubtle
    val tintedContainerColor = remember(accentColor, isDark, surfaceColor) {
        lerp(surfaceColor, accentColor, if (isDark) 0.08f else 0.04f)
    }
    val containerBorder = remember(accentColor, borderSubtle, isDark) {
        lerp(borderSubtle, accentColor, if (isDark) 0.30f else 0.22f)
    }
    val progressActive = ArixuColors.AccentActive
    val progressTrack = ArixuColors.TextPrimary.copy(alpha = if (isDark) 0.16f else 0.12f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clip(MiniPlayerShape)
            .clickable(onClick = onOpenNowPlaying),
        shape = MiniPlayerShape,
        color = tintedContainerColor,
        border = BorderStroke(1.dp, containerBorder),
        shadowElevation = if (isDark) 6.dp else 3.dp,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val layoutMode = remember(maxWidth) {
                resolveMiniPlayerLayoutMode(maxWidth.value)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                when (layoutMode) {
                    MiniPlayerLayoutMode.WIDE_SINGLE_ROW -> {
                        WideSingleRowMiniPlayerContent(
                            title = track.title,
                            credits = briefCredits,
                            coverUrl = track.coverUrl,
                            accentColor = accentColor,
                            playbackMeta = playbackMeta,
                            isFavorite = isFavorite,
                            onToggleFavorite = onToggleFavorite,
                            onPrevious = onPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                        )
                    }

                    MiniPlayerLayoutMode.COMPACT_TWO_ROW -> {
                        CompactTwoRowMiniPlayerContent(
                            title = track.title,
                            credits = briefCredits,
                            coverUrl = track.coverUrl,
                            accentColor = accentColor,
                            playbackMeta = playbackMeta,
                            isFavorite = isFavorite,
                            onToggleFavorite = onToggleFavorite,
                            onPrevious = onPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                        )
                    }
                }

                MiniPlayerProgressLine(
                    progressStateFlow = progressStateFlow,
                    accentColor = progressActive,
                    trackColor = progressTrack,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun WideSingleRowMiniPlayerContent(
    title: String,
    credits: String,
    coverUrl: String?,
    accentColor: Color,
    playbackMeta: PlaybackMetaState,
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)?,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverArtwork(
            title = title,
            coverUrl = coverUrl,
            accentColor = accentColor,
            size = 46.dp,
            cornerRadius = 8.dp,
            isPlayingIndicator = playbackMeta.isPlaying,
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ArixuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = credits,
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (onToggleFavorite != null) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(40.dp),
                ) {
                    ArixuFavoriteIcon(
                        isFavorite = isFavorite,
                        size = 26.dp,
                        activeAccentColor = ArixuColors.AccentActive,
                    )
                }
            }

            MiniTransportSkipButton(
                icon = ArixuIcons.SkipPrevious,
                contentDescription = "Canción anterior",
                enabled = playbackMeta.canSkipPrevious,
                buttonSize = 40.dp,
                iconSize = 23.dp,
                onClick = onPrevious,
            )

            MiniPlayPauseButton(
                isPlaying = playbackMeta.isPlaying,
                isBuffering = playbackMeta.isBuffering,
                buttonSize = 42.dp,
                iconSize = 22.dp,
                onClick = onTogglePlayPause,
            )

            MiniTransportSkipButton(
                icon = ArixuIcons.SkipNext,
                contentDescription = "Siguiente canción",
                enabled = playbackMeta.canSkipNext,
                buttonSize = 40.dp,
                iconSize = 23.dp,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun CompactTwoRowMiniPlayerContent(
    title: String,
    credits: String,
    coverUrl: String?,
    accentColor: Color,
    playbackMeta: PlaybackMetaState,
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)?,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    // Fila superior: portada + título/artista con todo el ancho disponible + favorito accesible
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 6.dp, top = 7.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverArtwork(
            title = title,
            coverUrl = coverUrl,
            accentColor = accentColor,
            size = 40.dp,
            cornerRadius = 7.dp,
            isPlayingIndicator = playbackMeta.isPlaying,
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ArixuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = credits,
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (onToggleFavorite != null) {
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(36.dp),
            ) {
                ArixuFavoriteIcon(
                    isFavorite = isFavorite,
                    size = 25.dp,
                    activeAccentColor = ArixuColors.AccentActive,
                )
            }
        }
    }

    HorizontalDivider(
        thickness = 0.5.dp,
        color = ArixuColors.BorderSubtle.copy(alpha = 0.55f),
        modifier = Modifier.padding(horizontal = 10.dp),
    )

    // Fila inferior compacta: indicador sutil de cola/modos a la izquierda + Anterior / Play-Pausa / Siguiente
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 6.dp, top = 3.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompactQueueContextBadge(playbackMeta = playbackMeta)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MiniTransportSkipButton(
                icon = ArixuIcons.SkipPrevious,
                contentDescription = "Canción anterior",
                enabled = playbackMeta.canSkipPrevious,
                buttonSize = 36.dp,
                iconSize = 22.dp,
                onClick = onPrevious,
            )

            MiniPlayPauseButton(
                isPlaying = playbackMeta.isPlaying,
                isBuffering = playbackMeta.isBuffering,
                buttonSize = 38.dp,
                iconSize = 20.dp,
                onClick = onTogglePlayPause,
            )

            MiniTransportSkipButton(
                icon = ArixuIcons.SkipNext,
                contentDescription = "Siguiente canción",
                enabled = playbackMeta.canSkipNext,
                buttonSize = 36.dp,
                iconSize = 22.dp,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun CompactQueueContextBadge(
    playbackMeta: PlaybackMetaState,
) {
    val queueLabel = remember(playbackMeta.effectiveQueueIndex, playbackMeta.effectiveQueueSize) {
        if (playbackMeta.effectiveQueueSize > 1 && playbackMeta.effectiveQueueIndex >= 0) {
            val pos = (playbackMeta.effectiveQueueIndex + 1).toString().padStart(2, '0')
            val total = playbackMeta.effectiveQueueSize.toString().padStart(2, '0')
            "$pos / $total"
        } else {
            "EN REPRODUCCIÓN"
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = queueLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.7.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = ArixuColors.TextMuted,
            maxLines = 1,
        )

        if (playbackMeta.shuffleEnabled) {
            Icon(
                imageVector = ArixuIcons.Shuffle,
                contentDescription = "Modo aleatorio activo",
                tint = ArixuColors.AccentActive,
                modifier = Modifier.size(13.dp),
            )
        }

        if (playbackMeta.repeatMode != RepeatMode.OFF) {
            Icon(
                imageVector = if (playbackMeta.repeatMode == RepeatMode.ONE) {
                    ArixuIcons.RepeatOne
                } else {
                    ArixuIcons.Repeat
                },
                contentDescription = if (playbackMeta.repeatMode == RepeatMode.ONE) {
                    "Repetir canción activo"
                } else {
                    "Repetir cola activo"
                },
                tint = ArixuColors.AccentActive,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
private fun MiniTransportSkipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    buttonSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(buttonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) {
                ArixuColors.TextPrimary
            } else {
                ArixuColors.TextPrimary.copy(alpha = 0.30f)
            },
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun MiniPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    buttonSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(ArixuColors.AccentActive),
    ) {
        if (isBuffering) {
            CircularProgressIndicator(
                color = ArixuColors.OnAccentActive,
                strokeWidth = 2.dp,
                modifier = Modifier.size(iconSize - 2.dp),
            )
        } else {
            Icon(
                imageVector = if (isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                tint = ArixuColors.OnAccentActive,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun MiniPlayerProgressLine(
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val progressState = progressStateFlow.collectAsState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .drawBehind {
                drawRect(color = trackColor)
                val fraction = progressState.value.progressFraction.coerceIn(0f, 1f)
                if (fraction > 0f) {
                    drawRect(
                        color = accentColor,
                        size = Size(width = size.width * fraction, height = size.height),
                    )
                }
            },
    )
}
