package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.FeaturedPlaylistCard
import com.imarixu.arixumusic.ui.components.PlaylistCard
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.state.EraPlaylistGroup
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Pestaña Inicio optimizada: consume [CatalogUiModel] precalculado y primitivos de reproducción
 * (`currentTrackId`, `isPlaying`) para no recomponerse con el progreso de audio.
 */
@Composable
fun HomeScreen(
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
    val featuredPlaylist = catalogUi.featuredPlaylist
    val latestTracks = catalogUi.latestTracks
    val playlistsByEra = catalogUi.playlistsByEra

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "home-header", contentType = "screen_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ArixuMusic",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ArixuColors.TextPrimary,
                )
                Text(
                    text = "Temazos de la comunidad de ImArixu",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
            }
        }

        if (featuredPlaylist != null) {
            item(key = "featured-playlist", contentType = "featured_playlist") {
                val era = catalogUi.erasById[featuredPlaylist.eraId]
                val accent = catalogUi.accentForEra(featuredPlaylist.eraId)
                val trackCount = catalogUi.tracksForPlaylist(featuredPlaylist.id).size
                FeaturedPlaylistCard(
                    playlist = featuredPlaylist,
                    eraName = era?.name,
                    accentColor = accent,
                    trackCount = trackCount,
                    isSaved = featuredPlaylist.id in libraryState.savedPlaylistIds,
                    onOpenPlaylist = { onOpenPlaylist(featuredPlaylist) },
                    onPlayPlaylist = { onPlayPlaylist(featuredPlaylist) },
                    onToggleSave = { onToggleSavedPlaylist(featuredPlaylist.id) },
                )
            }
        }

        item(key = "latest-header", contentType = "section_title") {
            SectionTitle(
                title = "Novedades destacadas",
                subtitle = "Los temazos más recientes y destacados del directo",
            )
        }

        itemsIndexed(
            items = latestTracks,
            key = { _, track -> "latest-${track.id}" },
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
                onClick = { onPlayTrackInContext(latestTracks, index) },
                onToggleFavorite = { onToggleFavoriteTrack(track.id) },
            )
        }

        if (playlistsByEra.isNotEmpty()) {
            item(key = "eras-section-header", contentType = "section_title") {
                SectionTitle(
                    title = "Playlists por Era",
                    subtitle = "Recorre las distintas etapas de la comunidad",
                )
            }

            items(
                items = playlistsByEra,
                key = { group -> "era-group-${group.era.id}" },
                contentType = { "era_playlists_section" },
            ) { group ->
                EraPlaylistsSection(
                    group = group,
                    catalogUi = catalogUi,
                    savedPlaylistIds = libraryState.savedPlaylistIds,
                    onOpenPlaylist = onOpenPlaylist,
                    onPlayPlaylist = onPlayPlaylist,
                    onToggleSavedPlaylist = onToggleSavedPlaylist,
                )
            }
        }

        item(key = "home-bottom-spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = ArixuColors.TextPrimary,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = ArixuColors.TextMuted,
        )
    }
}

@Composable
private fun EraPlaylistsSection(
    group: EraPlaylistGroup,
    catalogUi: CatalogUiModel,
    savedPlaylistIds: Set<String>,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onToggleSavedPlaylist: (String) -> Unit,
) {
    val era = group.era
    val accent = group.accentColor

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = era.name,
                style = MaterialTheme.typography.titleMedium,
                color = ArixuColors.TextPrimary,
            )
        }

        Text(
            text = era.description,
            style = MaterialTheme.typography.bodyMedium,
            color = ArixuColors.TextSecondary,
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(
                items = group.playlists,
                key = { it.id },
                contentType = { "playlist_card" },
            ) { playlist ->
                val count = catalogUi.tracksForPlaylist(playlist.id).size
                PlaylistCard(
                    playlist = playlist,
                    accentColor = accent,
                    trackCount = count,
                    isSaved = playlist.id in savedPlaylistIds,
                    onOpenPlaylist = { onOpenPlaylist(playlist) },
                    onPlayPlaylist = { onPlayPlaylist(playlist) },
                    onToggleSave = { onToggleSavedPlaylist(playlist.id) },
                )
            }
        }
    }
}
