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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val FeaturedPlaylistShape = RoundedCornerShape(22.dp)
private val CompactPlaylistShape = RoundedCornerShape(18.dp)
private val PlaylistPillShape = RoundedCornerShape(999.dp)

/**
 * Tarjeta destacada principal para la playlist protagonista de la pestaña Inicio.
 */
@Composable
fun FeaturedPlaylistCard(
    playlist: Playlist,
    eraName: String?,
    accentColor: Color,
    trackCount: Int,
    isSaved: Boolean,
    onOpenPlaylist: () -> Unit,
    onPlayPlaylist: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val surfaceElevated = ArixuColors.SurfaceElevated
    val surfaceColor = ArixuColors.Surface
    val heroBrush = remember(accentColor, surfaceElevated, surfaceColor) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.28f),
                surfaceElevated,
                surfaceColor,
            ),
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(FeaturedPlaylistShape)
            .clickable(onClick = onOpenPlaylist),
        shape = FeaturedPlaylistShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = heroBrush)
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = PlaylistPillShape,
                        color = accentColor.copy(alpha = 0.22f),
                    ) {
                        Text(
                            text = eraName?.uppercase() ?: "DESTACADA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = if (isSaved) ArixuIcons.BookmarkFilled else ArixuIcons.BookmarkOutline,
                            contentDescription = if (isSaved) "Quitar lista de biblioteca" else "Guardar lista",
                            tint = if (isSaved) accentColor else ArixuColors.TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverArtwork(
                        title = playlist.title,
                        coverUrl = playlist.coverUrl,
                        accentColor = accentColor,
                        size = 82.dp,
                        cornerRadius = 18.dp,
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = playlist.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ArixuColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = playlist.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$trackCount temazos comunitarios",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.TextSecondary,
                    )

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onPlayPlaylist),
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Play,
                                contentDescription = "Reproducir playlist",
                                tint = ArixuColors.Background,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Reproducir",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArixuColors.Background,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta compacta de playlist para carruseles por Era y sección Biblioteca.
 */
@Composable
fun PlaylistCard(
    playlist: Playlist,
    accentColor: Color,
    trackCount: Int,
    isSaved: Boolean,
    onOpenPlaylist: () -> Unit,
    onPlayPlaylist: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(176.dp)
            .clip(CompactPlaylistShape)
            .clickable(onClick = onOpenPlaylist),
        shape = CompactPlaylistShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle.copy(alpha = 0.75f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                CoverArtwork(
                    title = playlist.title,
                    coverUrl = playlist.coverUrl,
                    accentColor = accentColor,
                    size = 152.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.align(Alignment.Center),
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayPlaylist),
                    shape = CircleShape,
                    color = accentColor,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ArixuIcons.Play,
                            contentDescription = "Reproducir ${playlist.title}",
                            tint = ArixuColors.Background,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(32.dp),
                ) {
                    Icon(
                        imageVector = if (isSaved) ArixuIcons.BookmarkFilled else ArixuIcons.BookmarkOutline,
                        contentDescription = if (isSaved) "Quitar de biblioteca" else "Guardar en biblioteca",
                        tint = if (isSaved) accentColor else ArixuColors.TextPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = playlist.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$trackCount pistas",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                )
            }
        }
    }
}
