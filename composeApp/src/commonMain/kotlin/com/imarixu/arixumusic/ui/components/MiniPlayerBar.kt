package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.PlayerState
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Barra persistente del reproductor situada justo encima de la navegación inferior.
 * Permite pausar/reanudar, consultar el progreso y abrir `NowPlayingScreen`.
 */
@Composable
fun MiniPlayerBar(
    playerState: PlayerState,
    accentColor: Color,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playerState.currentTrack ?: return
    val shape = RoundedCornerShape(16.dp)
    val briefCredits = track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(shape)
            .clickable(onClick = onOpenNowPlaying),
        shape = shape,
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
                    accentColor = accentColor,
                    size = 42.dp,
                    cornerRadius = 10.dp,
                    isPlayingIndicator = playerState.isPlaying,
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
                    Text(
                        text = "$briefCredits · ${formatTimeMs(playerState.progressMs)} / ${formatTimeMs(playerState.durationMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier.size(38.dp),
                ) {
                    IconButton(onClick = onTogglePlayPause) {
                        if (playerState.isBuffering) {
                            CircularProgressIndicator(
                                color = ArixuColors.Background,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (playerState.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                                contentDescription = if (playerState.isPlaying) "Pausar" else "Reproducir",
                                tint = ArixuColors.Background,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Barra de progreso fina en el borde inferior del mini-reproductor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(ArixuColors.SurfaceHighlight),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(playerState.progressFraction.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(accentColor),
                )
            }
        }
    }
}
