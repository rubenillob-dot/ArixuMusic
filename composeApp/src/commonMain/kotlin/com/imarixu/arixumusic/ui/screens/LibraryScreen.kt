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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuFavoritesArtworkBox
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.contrastingInkOn

enum class LibraryFilterTab(val label: String) {
    ALL("Todo"),
    FAVORITES("Favoritos"),
    PLAYLISTS("Listas"),
    RECENT("Recientes"),
}

private val LibraryChipShape = RoundedCornerShape(10.dp)
private val CrateCardShape = RoundedCornerShape(14.dp)

/**
 * Pestaña Biblioteca con identidad de *crate* / *tracklist*:
 * - Cabecera editorial con índice numérico interactivo (`FAVORITOS`, `LISTAS`, `RECIENTES`).
 * - Listas guardadas en formato ficha horizontal alineada (sin huecos muertos cuando hay pocas listas).
 * - Acceso de Tus Favoritos integrado como crate personal con borde 1px y firma de acento controlada.
 * - Pistas numeradas (`01`, `02`...) con ritmo limpio de tracklist.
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
    val strings = LocalAppStrings.current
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
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 60.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "TU CRATE · ARCHIVO PERSONAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.3.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ArixuColors.AccentActive,
                    )
                    Text(
                        text = strings.libraryTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = ArixuColors.TextPrimary,
                    )
                }

                // Banda de índices tipo crate (pulsable para saltar directamente a cada sección)
                LibraryCrateMetricsBar(
                    favoritesCount = favoriteTracks.size,
                    playlistsCount = savedPlaylists.size,
                    recentsCount = recentTracks.size,
                    activeFilter = activeFilter,
                    onSelectFilter = updateFilter,
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilterTab.entries, key = { it.name }) { tab ->
                        val active = tab == activeFilter
                        Surface(
                            modifier = Modifier
                                .clip(LibraryChipShape)
                                .clickable { updateFilter(tab) },
                            shape = LibraryChipShape,
                            color = if (active) ArixuColors.AccentActive else ArixuColors.Surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) ArixuColors.AccentActive else ArixuColors.BorderSubtle,
                            ),
                        ) {
                            val tabLabel = when (tab) {
                                LibraryFilterTab.ALL -> strings.libraryFilterAll
                                LibraryFilterTab.FAVORITES -> strings.libraryFilterFavorites
                                LibraryFilterTab.PLAYLISTS -> strings.libraryFilterPlaylists
                                LibraryFilterTab.RECENT -> strings.libraryFilterRecent
                            }
                            Text(
                                text = tabLabel,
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

        if (showFavorites) {
            item(key = "library-favorites-banner", contentType = "favorites_hero_card") {
                LibraryFavoritesCrateCard(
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
                        description = "Pulsa el icono de Arixu en cualquier temazo para añadirlo a tu crate personal.",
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
                    Column {
                        TrackRowCard(
                            track = track,
                            accentColor = accent,
                            isCurrentTrack = currentTrackId == track.id,
                            isPlaying = isPlaying,
                            isFavorite = true,
                            eraLabel = era?.name,
                            trackNumber = index + 1,
                            onClick = { onPlayTrackInContext(favoriteTracks, index) },
                            onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                        )
                        if (index < favoriteTracks.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = ArixuColors.BorderSubtle.copy(alpha = 0.45f),
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        if (showPlaylists) {
            item(key = "library-playlists-header", contentType = "section_title") {
                LibrarySectionHeader(
                    kicker = "COLECCIONES GUARDADAS",
                    title = "Listas en tu crate",
                    count = savedPlaylists.size,
                )
            }

            if (savedPlaylists.isEmpty()) {
                item(key = "library-playlists-empty", contentType = "empty_state") {
                    EmptyLibraryCard(
                        title = "Aún no guardaste ninguna lista",
                        description = "Abre cualquier playlist de Inicio y pulsa el marcador para fijarla aquí.",
                    )
                }
            } else {
                itemsIndexed(
                    items = savedPlaylists,
                    key = { _, playlist -> "saved-pl-${playlist.id}" },
                    contentType = { _, _ -> "saved_playlist_row" },
                ) { index, playlist ->
                    val era = catalogUi.erasById[playlist.eraId]
                    val accent = catalogUi.accentForEra(playlist.eraId)
                    val count = catalogUi.tracksForPlaylist(playlist.id).size
                    SavedPlaylistCrateRow(
                        indexNumber = index + 1,
                        playlist = playlist,
                        eraName = era?.name ?: "Comunidad",
                        accentColor = accent,
                        trackCount = count,
                        onOpenPlaylist = { onOpenPlaylist(playlist) },
                        onPlayPlaylist = { onPlayPlaylist(playlist) },
                        onRemoveSaved = { onToggleSavedPlaylist(playlist.id) },
                    )
                }
            }
        }

        if (showRecent) {
            item(key = "library-recent-header", contentType = "section_title") {
                LibrarySectionHeader(
                    kicker = "HISTORIAL DE ESCUCHA",
                    title = "Escuchado recientemente",
                    count = recentTracks.size,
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
                    Column {
                        TrackRowCard(
                            track = track,
                            accentColor = accent,
                            isCurrentTrack = currentTrackId == track.id,
                            isPlaying = isPlaying,
                            isFavorite = track.id in libraryState.favoriteTrackIds,
                            eraLabel = era?.name,
                            trackNumber = index + 1,
                            onClick = { onPlayTrackInContext(recentTracks, index) },
                            onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                        )
                        if (index < recentTracks.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = ArixuColors.BorderSubtle.copy(alpha = 0.45f),
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "library-bottom-spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LibraryCrateMetricsBar(
    favoritesCount: Int,
    playlistsCount: Int,
    recentsCount: Int,
    activeFilter: LibraryFilterTab,
    onSelectFilter: (LibraryFilterTab) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CrateCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CrateMetricCell(
                value = favoritesCount.toString().padStart(2, '0'),
                label = "FAVORITOS",
                highlighted = activeFilter == LibraryFilterTab.FAVORITES,
                onClick = { onSelectFilter(LibraryFilterTab.FAVORITES) },
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(ArixuColors.BorderSubtle),
            )
            CrateMetricCell(
                value = playlistsCount.toString().padStart(2, '0'),
                label = "LISTAS",
                highlighted = activeFilter == LibraryFilterTab.PLAYLISTS,
                onClick = { onSelectFilter(LibraryFilterTab.PLAYLISTS) },
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(ArixuColors.BorderSubtle),
            )
            CrateMetricCell(
                value = recentsCount.toString().padStart(2, '0'),
                label = "RECIENTES",
                highlighted = activeFilter == LibraryFilterTab.RECENT,
                onClick = { onSelectFilter(LibraryFilterTab.RECENT) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CrateMetricCell(
    value: String,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
            ),
            color = if (highlighted) ArixuColors.AccentActive else ArixuColors.TextPrimary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                letterSpacing = 1.0.sp,
            ),
            color = if (highlighted) ArixuColors.AccentActive else ArixuColors.TextMuted,
        )
    }
}

@Composable
private fun LibrarySectionHeader(
    kicker: String,
    title: String,
    count: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = ArixuColors.TextMuted,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = ArixuColors.TextPrimary,
            )
        }

        Text(
            text = count.toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = ArixuColors.TextSecondary,
        )
    }
}

/**
 * Ficha horizontal alineada para listas guardadas en Biblioteca:
 * evita tarjetas huérfanas con espacio vacío y mantiene ritmo consistente con el tracklist.
 */
@Composable
private fun SavedPlaylistCrateRow(
    indexNumber: Int,
    playlist: Playlist,
    eraName: String,
    accentColor: Color,
    trackCount: Int,
    onOpenPlaylist: () -> Unit,
    onPlayPlaylist: () -> Unit,
    onRemoveSaved: () -> Unit,
) {
    val indexTag = indexNumber.toString().padStart(2, '0')
    val playIconTint = contrastingInkOn(accentColor)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CrateCardShape)
            .clickable(onClick = onOpenPlaylist),
        shape = CrateCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CoverArtwork(
                title = playlist.title,
                coverUrl = playlist.coverUrl,
                accentColor = accentColor,
                size = 64.dp,
                cornerRadius = 10.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "CRATE $indexTag",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ArixuColors.TextMuted,
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Text(
                        text = eraName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.7.sp,
                        ),
                        color = ArixuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "$trackCount pistas · ${playlist.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onRemoveSaved,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = ArixuIcons.BookmarkFilled,
                    contentDescription = "Quitar ${playlist.title} de biblioteca",
                    tint = ArixuColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayPlaylist),
                shape = CircleShape,
                color = accentColor,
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
        }
    }
}

/**
 * Ficha destacada de "Tus Favoritos" con estética editorial de crate (superficie limpia + borde 1px
 * + barra lateral fina de acento), evitando el look de tarjeta degradada genérica.
 */
@Composable
private fun LibraryFavoritesCrateCard(
    favoriteCount: Int,
    isExpandedView: Boolean,
    onClickCard: () -> Unit,
    onPlayFavorites: () -> Unit,
) {
    val subtitle = when {
        favoriteCount == 0 -> "Marca tus temazos preferidos con el icono de Arixu"
        favoriteCount == 1 -> "01 temazo guardado · Selección personal"
        else -> "${favoriteCount.toString().padStart(2, '0')} temazos guardados · Selección personal"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CrateCardShape)
            .clickable(onClick = onClickCard),
        shape = CrateCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (isExpandedView) 56.dp else 46.dp)
                    .clip(CircleShape)
                    .background(ArixuColors.AccentActive),
            )

            Spacer(modifier = Modifier.width(12.dp))

            ArixuFavoritesArtworkBox(
                size = if (isExpandedView) 66.dp else 56.dp,
                cornerRadius = 10.dp,
                contentDescription = "Portada de Tus Favoritos",
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = if (isExpandedView) "CRATE PERSONAL · ACTIVO" else "CRATE PRINCIPAL · #01",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.AccentActive,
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
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayFavorites),
                    shape = CircleShape,
                    color = ArixuColors.AccentActive,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ArixuIcons.Play,
                            contentDescription = "Reproducir Tus Favoritos",
                            tint = ArixuColors.OnAccentActive,
                            modifier = Modifier.size(20.dp),
                        )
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
        shape = CrateCardShape,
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
