package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.components.formatTimeSeconds
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val QueueRowShape = RoundedCornerShape(12.dp)

/**
 * Vista de cola de reproducción integrada en `NowPlayingScreen`:
 * permite inspeccionar y saltar a cualquier pista de la cola actual sin cortar el audio,
 * con botón `X` para regresar al instante a la vista anterior (letras o portada).
 */
@Composable
fun PlayerQueueView(
    currentTrack: Track,
    queue: List<Track>,
    accentColor: Color,
    isPlaying: Boolean,
    onSelectTrack: (Track) -> Unit,
    onClose: () -> Unit,
    headerModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val resolvedQueue = remember(queue, currentTrack) {
        if (queue.isNotEmpty()) queue else listOf(currentTrack)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = headerModifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "COLA EN CURSO · ${resolvedQueue.size.toString().padStart(2, '0')} PISTAS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accentColor,
                )
                Text(
                    text = "Siguiente en sonar",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
            }

            Surface(
                shape = CircleShape,
                color = ArixuColors.Surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.size(38.dp),
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = ArixuIcons.Close,
                        contentDescription = "Cerrar cola y volver",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.12f),
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(
                items = resolvedQueue,
                key = { _, item -> "queue-${item.id}" },
            ) { index, item ->
                val isCurrent = item.id == currentTrack.id
                val author = remember(item.credits.lyricists) {
                    item.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
                }
                val duration = remember(item.durationSec) {
                    formatTimeSeconds(item.durationSec)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(QueueRowShape)
                        .clickable { onSelectTrack(item) },
                    shape = QueueRowShape,
                    color = if (isCurrent) {
                        ArixuColors.Surface.copy(alpha = 0.88f)
                    } else {
                        Color.White.copy(alpha = 0.04f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isCurrent) {
                            accentColor.copy(alpha = 0.65f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.width(26.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (index + 1).toString().padStart(2, '0'),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) accentColor else Color.White.copy(alpha = 0.48f),
                                textAlign = TextAlign.Center,
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        CoverArtwork(
                            title = item.title,
                            coverUrl = item.coverUrl,
                            accentColor = accentColor,
                            size = 42.dp,
                            cornerRadius = 8.dp,
                            isPlayingIndicator = isCurrent && isPlaying,
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(ArixuColors.AccentActive),
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isCurrent) ArixuColors.AccentActive else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = author,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.66f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = duration,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.56f),
                        )
                    }
                }
            }
        }
    }
}
