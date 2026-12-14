package com.imarixu.arixumusic.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
 * Vista de detalle de playlist estilo Spotify Dark:
 * degradado superior basado en `Era.accentHex`, carátula grande, barra de acciones con
 * botón circular de acento de Play y lista numerada de canciones.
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
    onShufflePlaylist: ((List<Track>) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val playlistEra = catalogUi.erasById[playlist.eraId]
    val accentColor = catalogUi.accentForEra(playlist.eraId)
    val playlistTracks = catalogUi.tracksForPlaylist(playlist.id)
    val isSaved = playlist.id in libraryState.savedPlaylistIds
    val totalMinutes = remember(playlistTracks) {
        (playlistTracks.sumOf { it.durationSec } / 60).coerceAtLeast(1)
    }
    val bgColor = ArixuColors.Background
    val isDark = ArixuColors.IsDark
    val topGradient = remember(accentColor, bgColor, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isDark) 0.42f else 0.24f),
                accentColor.copy(alpha = if (isDark) 0.14f else 0.08f),
                bgColor,
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(brush = topGradient),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "playlist-top-bar", contentType = "top_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 60.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = ArixuIcons.ArrowBack,
                            contentDescription = "Volver",
                            tint = ArixuColors.TextPrimary,
                        )
                    }
                }
            }

            item(key = "playlist-hero", contentType = "playlist_hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CoverArtwork(
                            title = playlist.title,
                            coverUrl = playlist.coverUrl,
                            accentColor = accentColor,
                            size = 188.dp,
                            cornerRadius = 10.dp,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = playlist.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = ArixuColors.TextPrimary,
                        )
                        Text(
                            text = playlist.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextSecondary,
                        )
                        val metaLabel = buildString {
                            if (playlistEra != null) {
                                append(playlistEra.name)
                                append(" · ")
                            }
                            append("${playlistTracks.size} temazos · ~$totalMinutes min")
                        }
                        Text(
                            text = metaLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArixuColors.TextMuted,
                        )
                    }

                    // Barra de acciones: Guardar + Aleatorio a la izquierda, Play circular destacado a la derecha
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { onToggleSavedPlaylist(playlist.id) }) {
                                Icon(
                                    imageVector = if (isSaved) ArixuIcons.BookmarkFilled else ArixuIcons.BookmarkOutline,
                                    contentDescription = if (isSaved) "Quitar de biblioteca" else "Guardar playlist",
                                    tint = if (isSaved) ArixuColors.AccentActive else ArixuColors.TextSecondary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            if (playlistTracks.size > 1) {
                                IconButton(
                                    onClick = {
                                        if (onShufflePlaylist != null) {
                                            onShufflePlaylist(playlistTracks)
                                        } else {
                                            onPlayTrackInContext(playlistTracks.shuffled(), 0)
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = ArixuIcons.Shuffle,
                                        contentDescription = "Reproducir en aleatorio",
                                        tint = ArixuColors.TextSecondary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        if (playlistTracks.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .clickable { onPlayTrackInContext(playlistTracks, 0) },
                                shape = CircleShape,
                                color = ArixuColors.AccentActive,
                                shadowElevation = 6.dp,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = ArixuIcons.Play,
                                        contentDescription = "Reproducir playlist",
                                        tint = ArixuColors.OnAccentActive,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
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
                val trackAccent = catalogUi.accentForEra(track.eraId)
                TrackRowCard(
                    track = track,
                    accentColor = trackAccent,
                    isCurrentTrack = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isFavorite = track.id in libraryState.favoriteTrackIds,
                    trackNumber = index + 1,
                    onClick = { onPlayTrackInContext(playlistTracks, index) },
                    onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                )
            }

            item(key = "playlist-bottom-spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
