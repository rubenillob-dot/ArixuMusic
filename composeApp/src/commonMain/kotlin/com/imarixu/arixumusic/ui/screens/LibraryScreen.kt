package com.imarixu.arixumusic.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuFavoritesArtworkBox
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.PlaylistCard
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors

enum class LibraryFilterTab(val label: String) {
    ALL("Todo"),
    FAVORITES("Favoritos"),
    PLAYLISTS("Listas"),
    RECENT("Recientes"),
}

private val PillShape = RoundedCornerShape(999.dp)

/**
 * Pestaña Biblioteca ordenada estilo Spotify Dark con pestañas de filtro (`Todo`, `Favoritos`, `Listas`, `Recientes`).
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
    initialFilter: LibraryFilterTab = LibraryFilterTab.ALL,
    selectedFilter: LibraryFilterTab? = null,
    onSelectFilter: ((LibraryFilterTab) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var localFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val activeFilter = selectedFilter ?: localFilter
    val updateFilter: (LibraryFilterTab) -> Unit = { tab ->
        localFilter = tab
        onSelectFilter?.invoke(tab)
    }

    val favoriteTracks = remember(catalogUi, libraryState.favoriteTrackIds) {
        catalogUi.catalog.tracks.filter { it.id in libraryState.favoriteTrackIds }
    }
    val savedPlaylists = remember(catalogUi, libraryState.savedPlaylistIds) {
        catalogUi.catalog.playlists.filter { it.id in libraryState.savedPlaylistIds }
    }
    val recentTracks = remember(catalogUi, libraryState.recentTrackIds) {
        libraryState.recentTrackIds.mapNotNull { catalogUi.tracksById[it] }
    }

    val showPlaylists = activeFilter == LibraryFilterTab.ALL || activeFilter == LibraryFilterTab.PLAYLISTS
    val showFavorites = activeFilter == LibraryFilterTab.ALL || activeFilter == LibraryFilterTab.FAVORITES
    val showRecent = activeFilter == LibraryFilterTab.ALL || activeFilter == LibraryFilterTab.RECENT

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "library-header", contentType = "screen_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 60.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Tu Biblioteca",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "${favoriteTracks.size} favoritos · ${savedPlaylists.size} listas · ${recentTracks.size} recientes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilterTab.entries, key = { it.name }) { tab ->
                        val active = tab == activeFilter
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { updateFilter(tab) },
                            shape = PillShape,
                            color = if (active) ArixuColors.AccentActive else ArixuColors.SurfaceElevated,
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) ArixuColors.OnAccentActive else ArixuColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        if (showPlaylists) {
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
                        description = "Abre cualquier playlist de Inicio y pulsa el marcador para guardarla aquí.",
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
        }

        if (showFavorites) {
            item(key = "library-favorites-banner", contentType = "favorites_hero_card") {
                LibraryFavoritesHeroCard(
                    favoriteCount = favoriteTracks.size,
                    isExpandedView = activeFilter == LibraryFilterTab.FAVORITES,
                    onClickCard = {
                        if (activeFilter != LibraryFilterTab.FAVORITES) {
                            updateFilter(LibraryFilterTab.FAVORITES)
                        } else if (favoriteTracks.isNotEmpty()) {
                            onPlayTrackInContext(favoriteTracks, 0)
                        }
                    },
                    onPlayFavorites = {
                        if (favoriteTracks.isNotEmpty()) {
                            onPlayTrackInContext(favoriteTracks, 0)
                        }
                    },
                )
            }

            if (favoriteTracks.isEmpty()) {
                item(key = "library-favorites-empty", contentType = "empty_state") {
                    EmptyLibraryCard(
                        title = "Todavía no tienes favoritos",
                        description = "Pulsa el icono de Arixu en cualquier temazo para añadirlo a tu colección.",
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
        }

        if (showRecent) {
            item(key = "library-recent-header", contentType = "section_title") {
                Text(
                    text = "Escuchado recientemente",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArixuColors.TextPrimary,
                )
            }

            if (recentTracks.isEmpty()) {
                item(key = "library-recent-empty", contentType = "empty_state") {
                    EmptyLibraryCard(
                        title = "Sin reproducciones recientes",
                        description = "Los últimos temazos que escuches aparecerán ordenados aquí.",
                    )
                }
            } else {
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
        }

        item(key = "library-bottom-spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private val FavoritesBannerShape = RoundedCornerShape(16.dp)

/**
 * Tarjeta/cabecera destacada de "Tus Favoritos" en Biblioteca que reutiliza el recorte limpio de Arixu
 * sobre un degradado suave de alto contraste válido en modo oscuro y claro.
 */
@Composable
private fun LibraryFavoritesHeroCard(
    favoriteCount: Int,
    isExpandedView: Boolean,
    onClickCard: () -> Unit,
    onPlayFavorites: () -> Unit,
) {
    val isDark = ArixuColors.IsDark
    val surfaceElevated = ArixuColors.SurfaceElevated
    val cardGradient = remember(isDark, surfaceElevated) {
        Brush.horizontalGradient(
            colors = if (isDark) {
                listOf(
                    Color(0xFF311B78).copy(alpha = 0.85f),
                    Color(0xFF241B44).copy(alpha = 0.90f),
                    surfaceElevated,
                )
            } else {
                listOf(
                    Color(0xFFEDE7FF),
                    Color(0xFFF3EEFF),
                    surfaceElevated,
                )
            },
        )
    }
    val borderColor = if (isDark) {
        Color(0xFF9146FF).copy(alpha = 0.42f)
    } else {
        Color(0xFF7C3AED).copy(alpha = 0.28f)
    }
    val subtitle = when {
        favoriteCount == 0 -> "Marca tus temazos preferidos con Arixu"
        favoriteCount == 1 -> "1 temazo guardado · Tu colección"
        else -> "$favoriteCount temazos guardados · Tu colección"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FavoritesBannerShape)
            .clickable(onClick = onClickCard),
        shape = FavoritesBannerShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = cardGradient)
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArixuFavoritesArtworkBox(
                    size = if (isExpandedView) 72.dp else 62.dp,
                    cornerRadius = 12.dp,
                    contentDescription = "Portada de Tus Favoritos",
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = if (isExpandedView) "PLAYLIST PERSONAL" else "ACCESO DESTACADO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9),
                    )
                    Text(
                        text = "Tus Favoritos",
                        style = if (isExpandedView) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArixuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (favoriteCount > 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onPlayFavorites),
                        shape = CircleShape,
                        color = ArixuColors.AccentActive,
                        shadowElevation = 4.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ArixuIcons.Play,
                                contentDescription = "Reproducir Tus Favoritos",
                                tint = ArixuColors.OnAccentActive,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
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
        shape = RoundedCornerShape(12.dp),
        color = ArixuColors.SurfaceElevated,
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
