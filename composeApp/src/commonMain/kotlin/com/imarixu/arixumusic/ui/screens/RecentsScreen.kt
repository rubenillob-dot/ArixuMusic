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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.settings.AppSettingsState
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.PlaylistCard
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Pantalla dedicada de actividad reciente accesible desde el menú desplegable (`Recientes`):
 * muestra tanto las playlists visitadas recientemente como los últimos temazos reproducidos.
 */
@Composable
fun RecentsScreen(
    catalogUi: CatalogUiModel,
    libraryState: LibraryState,
    settings: AppSettingsState,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTrackInContext: (tracks: List<Track>, startIndex: Int) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    onToggleSavedPlaylist: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val recentPlaylists = remember(catalogUi, libraryState.recentPlaylistIds) {
        val byId = catalogUi.catalog.playlists.associateBy { it.id }
        libraryState.recentPlaylistIds.mapNotNull { byId[it] }
    }
    val recentTracks = remember(catalogUi, libraryState.recentTrackIds) {
        libraryState.recentTrackIds.mapNotNull { catalogUi.tracksById[it] }
    }
    val hasAnyRecents = recentPlaylists.isNotEmpty() || recentTracks.isNotEmpty()
    var showConfirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "recents-top-bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 50.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = ArixuIcons.ArrowBack,
                            contentDescription = "Volver",
                            tint = ArixuColors.TextPrimary,
                        )
                    }
                    Column {
                        Text(
                            text = "Recientes",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ArixuColors.TextPrimary,
                        )
                        Text(
                            text = "${recentTracks.size} temazos · ${recentPlaylists.size} listas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextSecondary,
                        )
                    }
                }

                if (hasAnyRecents) {
                    Text(
                        text = "Limpiar",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.Error,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (settings.confirmBeforeClearingData) {
                                    showConfirmClear = true
                                } else {
                                    onClearRecents()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        if (!settings.saveRecentHistory) {
            item(key = "recents-paused-notice") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Historial en pausa",
                                style = MaterialTheme.typography.titleSmall,
                                color = ArixuColors.TextPrimary,
                            )
                            Text(
                                text = "Activaste no guardar recientes en Privacidad.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArixuColors.TextSecondary,
                            )
                        }
                        Text(
                            text = "Ajustes",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArixuColors.AccentActive,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        if (!hasAnyRecents) {
            item(key = "recents-empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = ArixuIcons.History,
                            contentDescription = null,
                            tint = ArixuColors.TextMuted,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = "Aún no hay actividad reciente",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArixuColors.TextPrimary,
                        )
                        Text(
                            text = "Reproduce cualquier canción o abre una playlist y aparecerá aquí al instante.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextSecondary,
                        )
                    }
                }
            }
        }

        if (recentPlaylists.isNotEmpty()) {
            item(key = "recents-playlists-header") {
                Text(
                    text = "Playlists recientes",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArixuColors.TextPrimary,
                )
            }

            item(key = "recents-playlists-carousel") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentPlaylists, key = { "rec-pl-${it.id}" }) { playlist ->
                        val accent = catalogUi.accentForEra(playlist.eraId)
                        PlaylistCard(
                            playlist = playlist,
                            accentColor = accent,
                            trackCount = catalogUi.tracksForPlaylist(playlist.id).size,
                            isSaved = playlist.id in libraryState.savedPlaylistIds,
                            onOpenPlaylist = { onOpenPlaylist(playlist) },
                            onPlayPlaylist = { onPlayPlaylist(playlist) },
                            onToggleSave = { onToggleSavedPlaylist(playlist.id) },
                        )
                    }
                }
            }
        }

        if (recentTracks.isNotEmpty()) {
            item(key = "recents-tracks-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Temazos reproducidos",
                        style = MaterialTheme.typography.titleLarge,
                        color = ArixuColors.TextPrimary,
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onPlayTrackInContext(recentTracks, 0) },
                        shape = RoundedCornerShape(999.dp),
                        color = ArixuColors.AccentActive,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Play,
                                contentDescription = "Reproducir recientes",
                                tint = ArixuColors.OnAccentActive,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Reproducir",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ArixuColors.OnAccentActive,
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                items = recentTracks,
                key = { _, track -> "rec-trk-${track.id}" },
            ) { index, track ->
                val era = catalogUi.erasById[track.eraId]
                TrackRowCard(
                    track = track,
                    accentColor = catalogUi.accentForEra(track.eraId),
                    isCurrentTrack = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isFavorite = track.id in libraryState.favoriteTrackIds,
                    eraLabel = era?.name,
                    trackNumber = index + 1,
                    onClick = { onPlayTrackInContext(recentTracks, index) },
                    onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                )
            }
        }

        item(key = "recents-bottom-spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = ArixuColors.SurfaceElevated,
            title = {
                Text(
                    text = "¿Limpiar historial reciente?",
                    color = ArixuColors.TextPrimary,
                )
            },
            text = {
                Text(
                    text = "Se eliminarán las pistas y playlists recientes. Tus favoritos y listas guardadas permanecerán intactos.",
                    color = ArixuColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClear = false
                        onClearRecents()
                    },
                ) {
                    Text("Limpiar", color = ArixuColors.Error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text("Cancelar", color = ArixuColors.TextSecondary)
                }
            },
        )
    }
}
