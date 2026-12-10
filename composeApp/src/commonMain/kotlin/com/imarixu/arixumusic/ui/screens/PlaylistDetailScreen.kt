package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Vista de detalle de una playlist comunitaria optimizada con [CatalogUiModel] precalculado.
 */
@Composable
fun PlaylistDetailScreen(
    catalogUi: CatalogUiModel,
    playlist: Playlist,
    currentTrackId: String?,
    isPlaying: Boolean,
    libraryState: LibraryState,
    onBack: () -> Unit,
    onPlayTrackInContext: (tracks: List<Track>, startIndex: Int) -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    onToggleSavedPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playlistEra = catalogUi.erasById[playlist.eraId]
    val accentColor = catalogUi.accentForEra(playlist.eraId)
    val playlistTracks = catalogUi.tracksForPlaylist(playlist.id)
    val isSaved = playlist.id in libraryState.savedPlaylistIds
    val backgroundBrush = remember(accentColor) {
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.20f),
                ArixuColors.Background,
                ArixuColors.Background,
            ),
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(brush = backgroundBrush),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "playlist-top-bar", contentType = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = ArixuIcons.ArrowBack,
                        contentDescription = "Volver",
                        tint = ArixuColors.TextPrimary,
                    )
                }
                IconButton(onClick = { onToggleSavedPlaylist(playlist.id) }) {
                    Icon(
                        imageVector = if (isSaved) ArixuIcons.BookmarkFilled else ArixuIcons.BookmarkOutline,
                        contentDescription = if (isSaved) "Quitar de biblioteca" else "Guardar playlist",
                        tint = if (isSaved) accentColor else ArixuColors.TextSecondary,
                    )
                }
            }
        }

        item(key = "playlist-hero", contentType = "playlist_hero") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CoverArtwork(
                    title = playlist.title,
                    coverUrl = playlist.coverUrl,
                    accentColor = accentColor,
                    size = 156.dp,
                    cornerRadius = 22.dp,
                )

                if (playlistEra != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = playlistEra.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArixuColors.TextPrimary,
                )

                Text(
                    text = playlist.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )

                if (playlistTracks.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onPlayTrackInContext(playlistTracks, 0) },
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Play,
                                contentDescription = "Reproducir playlist",
                                tint = ArixuColors.Background,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Reproducir playlist (${playlistTracks.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArixuColors.Background,
                            )
                        }
                    }
                }
            }
        }

        itemsIndexed(
            items = playlistTracks,
            key = { _, track -> "pl-${playlist.id}-${track.id}" },
            contentType = { _, _ -> "track_row" },
        ) { index, track ->
            val trackEra = catalogUi.erasById[track.eraId]
            val trackAccent = catalogUi.accentForEra(track.eraId)
            TrackRowCard(
                track = track,
                accentColor = trackAccent,
                isCurrentTrack = currentTrackId == track.id,
                isPlaying = isPlaying,
                isFavorite = track.id in libraryState.favoriteTrackIds,
                eraLabel = trackEra?.name,
                onClick = { onPlayTrackInContext(playlistTracks, index) },
                onToggleFavorite = { onToggleFavoriteTrack(track.id) },
            )
        }

        item(key = "playlist-bottom-spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
