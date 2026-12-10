package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.PlaylistCard
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Pestaña Biblioteca optimizada: favoritos, listas guardadas e historial reciente,
 * sin recomposiciones por progreso de reproducción ni resoluciones redundantes de catálogo.
 */
@Composable
fun LibraryScreen(
    catalogUi: CatalogUiModel,
    currentTrackId: String?,
    isPlaying: Boolean,
    libraryState: LibraryState,
    listState: LazyListState,
    onPlayTrackInContext: (tracks: List<Track>, startIndex: Int) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    onToggleSavedPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val favoriteTracks = remember(catalogUi, libraryState.favoriteTrackIds) {
        catalogUi.catalog.tracks.filter { it.id in libraryState.favoriteTrackIds }
    }
    val savedPlaylists = remember(catalogUi, libraryState.savedPlaylistIds) {
        catalogUi.catalog.playlists.filter { it.id in libraryState.savedPlaylistIds }
    }
    val recentTracks = remember(catalogUi, libraryState.recentTrackIds) {
        libraryState.recentTrackIds.mapNotNull { catalogUi.tracksById[it] }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "library-header", contentType = "screen_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Biblioteca",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ArixuColors.TextPrimary,
                )
                Text(
                    text = "${favoriteTracks.size} favoritos · ${savedPlaylists.size} listas · ${recentTracks.size} recientes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
            }
        }

        item(key = "library-playlists-header", contentType = "section_title") {
            Text(
                text = "Listas guardadas",
                style = MaterialTheme.typography.titleLarge,
                color = ArixuColors.TextPrimary,
            )
        }

        if (savedPlaylists.isEmpty()) {
            item(key = "library-playlists-empty", contentType = "empty_state") {
                EmptyLibraryCard(
                    title = "Aún no guardaste ninguna lista",
                    description = "Pulsa el marcador en cualquier playlist de Inicio para tenerla siempre a mano.",
                )
            }
        } else {
            item(key = "library-playlists-row", contentType = "playlist_carousel") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(
                        items = savedPlaylists,
                        key = { it.id },
                        contentType = { "playlist_card" },
                    ) { playlist ->
                        val accent = catalogUi.accentForEra(playlist.eraId)
                        val count = catalogUi.tracksForPlaylist(playlist.id).size
                        PlaylistCard(
                            playlist = playlist,
                            accentColor = accent,
                            trackCount = count,
                            isSaved = true,
                            onOpenPlaylist = { onOpenPlaylist(playlist) },
                            onPlayPlaylist = { onPlayPlaylist(playlist) },
                            onToggleSave = { onToggleSavedPlaylist(playlist.id) },
                        )
                    }
                }
            }
        }

        item(key = "library-favorites-header", contentType = "section_title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Temazos favoritos",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArixuColors.TextPrimary,
                )
                if (favoriteTracks.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onPlayTrackInContext(favoriteTracks, 0) },
                        shape = RoundedCornerShape(999.dp),
                        color = ArixuColors.AccentDefault,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Play,
                                contentDescription = "Reproducir favoritos",
                                tint = ArixuColors.Background,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Reproducir",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArixuColors.Background,
                            )
                        }
                    }
                }
            }
        }

        if (favoriteTracks.isEmpty()) {
            item(key = "library-favorites-empty", contentType = "empty_state") {
                EmptyLibraryCard(
                    title = "Todavía no tienes favoritos",
                    description = "Marca el corazón en cualquier temazo para añadirlo a tu colección.",
                )
            }
        } else {
            itemsIndexed(
                items = favoriteTracks,
                key = { _, track -> "fav-${track.id}" },
                contentType = { _, _ -> "track_row" },
            ) { index, track ->
                val era = catalogUi.erasById[track.eraId]
                val accent = catalogUi.accentForEra(track.eraId)
                TrackRowCard(
                    track = track,
                    accentColor = accent,
                    isCurrentTrack = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isFavorite = true,
                    eraLabel = era?.name,
                    onClick = { onPlayTrackInContext(favoriteTracks, index) },
                    onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                )
            }
        }

        if (recentTracks.isNotEmpty()) {
            item(key = "library-recent-header", contentType = "section_title") {
                Text(
                    text = "Escuchado recientemente",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArixuColors.TextPrimary,
                )
            }

            itemsIndexed(
                items = recentTracks,
                key = { _, track -> "recent-${track.id}" },
                contentType = { _, _ -> "track_row" },
            ) { index, track ->
                val era = catalogUi.erasById[track.eraId]
                val accent = catalogUi.accentForEra(track.eraId)
                TrackRowCard(
                    track = track,
                    accentColor = accent,
                    isCurrentTrack = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isFavorite = track.id in libraryState.favoriteTrackIds,
                    eraLabel = era?.name,
                    onClick = { onPlayTrackInContext(recentTracks, index) },
                    onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                )
            }
        }

        item(key = "library-bottom-spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    title: String,
    description: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ArixuColors.TextPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )
        }
    }
}
