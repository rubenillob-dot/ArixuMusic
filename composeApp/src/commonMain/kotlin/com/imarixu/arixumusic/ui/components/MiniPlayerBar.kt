package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow

private val MiniPlayerShape = RoundedCornerShape(10.dp)

/**
 * Barra flotante del reproductor estilo Spotify situada justo encima de la barra de navegación inferior:
 * fondo tintado oscuro derivado del color de la Era, miniatura de portada a la izquierda,
 * título + autores en el centro, botón play/pause a la derecha y línea fina de progreso en el borde inferior.
 */
@Composable
fun MiniPlayerBar(
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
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
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArtwork(
                    title = track.title,
                    coverUrl = track.coverUrl,
                    accentColor = accentColor,
                    size = 42.dp,
                    cornerRadius = 6.dp,
                    isPlayingIndicator = playbackMeta.isPlaying,
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = briefCredits,
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextPrimary.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(38.dp),
                    ) {
                        ArixuFavoriteIcon(
                            isFavorite = isFavorite,
                            size = 28.dp,
                            activeAccentColor = ArixuColors.AccentActive,
                        )
                    }
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(40.dp),
                ) {
                    if (playbackMeta.isBuffering) {
                        CircularProgressIndicator(
                            color = ArixuColors.TextPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackMeta.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                            contentDescription = if (playbackMeta.isPlaying) "Pausar" else "Reproducir",
                            tint = ArixuColors.TextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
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
