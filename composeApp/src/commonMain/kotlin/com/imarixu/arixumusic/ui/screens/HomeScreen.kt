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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlayerState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.FeaturedPlaylistCard
import com.imarixu.arixumusic.ui.components.PlaylistCard
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex

/**
 * Pestaña Inicio: playlist destacada, novedades de la comunidad y playlists agrupadas por Era.
 */
@Composable
fun HomeScreen(
    catalog: Catalog,
    playerState: PlayerState,
    libraryState: LibraryState,
    onPlayTrackInContext: (tracks: List<Track>, startIndex: Int) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    onToggleSavedPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val erasById = remember(catalog.eras) { catalog.eras.associateBy { it.id } }
    val featuredPlaylist = remember(catalog) { CatalogSearchFilter.featuredPlaylist(catalog) }
    val latestTracks = remember(catalog.tracks) { CatalogSearchFilter.latestReleases(catalog.tracks) }
    val playlistsByEra = remember(catalog.eras, catalog.playlists) {
        catalog.eras.mapNotNull { era ->
            val eraPlaylists = catalog.playlists.filter { it.eraId == era.id }
            if (eraPlaylists.isNotEmpty()) era to eraPlaylists else null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "home-header") {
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
            item(key = "featured-playlist") {
                val era = erasById[featuredPlaylist.eraId]
                val accent = parseAccentHex(era?.accentHex)
                val trackCount = CatalogSearchFilter.resolvePlaylistTracks(catalog, featuredPlaylist).size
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

        item(key = "latest-header") {
            SectionTitle(
                title = "Novedades destacadas",
                subtitle = "Los temazos más recientes y destacados del directo",
            )
        }

        itemsIndexed(
            items = latestTracks,
            key = { _, track -> "latest-${track.id}" },
        ) { index, track ->
            val era = erasById[track.eraId]
            val accent = parseAccentHex(era?.accentHex)
            TrackRowCard(
                track = track,
                accentColor = accent,
                isCurrentTrack = playerState.currentTrack?.id == track.id,
                isPlaying = playerState.isPlaying,
                isFavorite = track.id in libraryState.favoriteTrackIds,
                eraLabel = era?.name,
                onClick = { onPlayTrackInContext(latestTracks, index) },
                onToggleFavorite = { onToggleFavoriteTrack(track.id) },
            )
        }

        if (playlistsByEra.isNotEmpty()) {
            item(key = "eras-section-header") {
                SectionTitle(
                    title = "Playlists por Era",
                    subtitle = "Recorre las distintas etapas de la comunidad",
                )
            }

            items(
                items = playlistsByEra,
                key = { (era, _) -> "era-group-${era.id}" },
            ) { (era, playlists) ->
                EraPlaylistsSection(
                    era = era,
                    playlists = playlists,
                    catalog = catalog,
                    savedPlaylistIds = libraryState.savedPlaylistIds,
                    onOpenPlaylist = onOpenPlaylist,
                    onPlayPlaylist = onPlayPlaylist,
                    onToggleSavedPlaylist = onToggleSavedPlaylist,
                )
            }
        }

        item(key = "home-bottom-spacer") {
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
    era: Era,
    playlists: List<Playlist>,
    catalog: Catalog,
    savedPlaylistIds: Set<String>,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onToggleSavedPlaylist: (String) -> Unit,
) {
    val accent = parseAccentHex(era.accentHex)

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
                items = playlists,
                key = { it.id },
            ) { playlist ->
                val count = CatalogSearchFilter.resolvePlaylistTracks(catalog, playlist).size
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
