package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.contrastingInkOn

private val CompactPlaylistShape = RoundedCornerShape(18.dp)

/**
 * Tarjeta compacta de playlist para carruseles por Era, Recientes y sección Biblioteca.
 * Garantiza contraste WCAG tanto en tema oscuro como en tema claro sobre cualquier color de Era.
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
    val isDark = ArixuColors.IsDark
    val playIconTint = contrastingInkOn(accentColor)
    val countColor = if (isDark) accentColor else ArixuColors.AccentActive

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
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayPlaylist),
                    shape = CircleShape,
                    color = accentColor,
                    shadowElevation = 4.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ArixuIcons.Play,
                            contentDescription = "Reproducir ${playlist.title}",
                            tint = playIconTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Scrim oscuro traslúcido detrás del botón de guardado para asegurar legibilidad sobre cualquier portada
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(34.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                ) {
                    IconButton(onClick = onToggleSave) {
                        Icon(
                            imageVector = if (isSaved) ArixuIcons.BookmarkFilled else ArixuIcons.BookmarkOutline,
                            contentDescription = if (isSaved) "Quitar de biblioteca" else "Guardar en biblioteca",
                            tint = if (isSaved) accentColor else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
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
                    color = countColor,
                )
            }
        }
    }
}
