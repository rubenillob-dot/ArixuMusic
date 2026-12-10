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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow

private val MiniPlayerShape = RoundedCornerShape(16.dp)

/**
 * Barra persistente del reproductor situada justo encima de la navegación inferior.
 *
 * Optimizada para aislar las actualizaciones frecuentes de progreso únicamente en
 * [MiniPlayerSubtitle] y [MiniPlayerProgressLine] (esta última dibujada en fase Draw),
 * evitando recomponer portada, título ni controles en cada tick de audio.
 */
@Composable
fun MiniPlayerBar(
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playbackMeta.currentTrack ?: return
    val briefCredits = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(MiniPlayerShape)
            .clickable(onClick = onOpenNowPlaying),
        shape = MiniPlayerShape,
        color = ArixuColors.SurfaceElevated,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f)),
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArtwork(
                    title = track.title,
                    coverUrl = track.coverUrl,
                    accentColor = accentColor,
                    size = 42.dp,
                    cornerRadius = 10.dp,
                    isPlayingIndicator = playbackMeta.isPlaying,
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ArixuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MiniPlayerSubtitle(
                        briefCredits = briefCredits,
                        progressStateFlow = progressStateFlow,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier.size(38.dp),
                ) {
                    IconButton(onClick = onTogglePlayPause) {
                        if (playbackMeta.isBuffering) {
                            CircularProgressIndicator(
                                color = ArixuColors.Background,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackMeta.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                                contentDescription = if (playbackMeta.isPlaying) "Pausar" else "Reproducir",
                                tint = ArixuColors.Background,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            MiniPlayerProgressLine(
                progressStateFlow = progressStateFlow,
                accentColor = accentColor,
            )
        }
    }
}

@Composable
private fun MiniPlayerSubtitle(
    briefCredits: String,
    progressStateFlow: StateFlow<PlaybackProgressState>,
) {
    val progress by progressStateFlow.collectAsState()
    val elapsedSeconds = (progress.progressMs / 1_000L).toInt()
    val totalSeconds = (progress.durationMs / 1_000L).toInt()
    val label = remember(briefCredits, elapsedSeconds, totalSeconds) {
        "$briefCredits · ${formatTimeSeconds(elapsedSeconds)} / ${formatTimeSeconds(totalSeconds)}"
    }

    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = ArixuColors.TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun MiniPlayerProgressLine(
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
) {
    val progressState = progressStateFlow.collectAsState()

    // Lectura diferida dentro de drawBehind: actualiza la barra en fase Draw sin relayout.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .drawBehind {
                drawRect(color = ArixuColors.SurfaceHighlight)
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
