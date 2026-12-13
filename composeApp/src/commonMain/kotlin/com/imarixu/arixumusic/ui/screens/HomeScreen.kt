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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.dynamicGreetingForHour
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.components.home.CommunityMixesCarousel
import com.imarixu.arixumusic.ui.components.home.HomeQuickAccessGrid
import com.imarixu.arixumusic.ui.components.home.HomeTopHeader
import com.imarixu.arixumusic.ui.components.home.MoreFromCommunitySection
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Pantalla principal de ArixuMusic inspirada en la vista oscura de Spotify:
 * 1. Cabecera superior con degradado ambiental suave, saludo dinámico según la hora e icono de ajustes/info.
 * 2. Grid rápido de 2 columnas (6 tarjetas compactas: Favoritos, playlist destacada, colecciones y reciente).
 * 3. Carrusel horizontal "Mixes de la Comunidad" estilo Daily Mixes.
 * 4. Sección "Más de la Comunidad" con avatar circular y carrusel circular de autores.
 * 5. Selección compacta de temazos recientes listos para reproducir en un toque.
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
    onOpenFavorites: () -> Unit,
    onSelectArtist: (String) -> Unit,
    onOpenExplore: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenRecents: () -> Unit,
    onOpenAboutImArixu: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    greeting: String = remember { dynamicGreetingForHour() },
    modifier: Modifier = Modifier,
) {
    val featuredAccent = catalogUi.accentForEra(catalogUi.featuredEra?.id)
    val bgColor = ArixuColors.Background
    val isDark = ArixuColors.IsDark
    val ambientTopBrush = remember(featuredAccent, bgColor, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                featuredAccent.copy(alpha = if (isDark) 0.24f else 0.16f),
                featuredAccent.copy(alpha = if (isDark) 0.08f else 0.05f),
                bgColor,
            ),
        )
    }
    val recentPreviewTracks = remember(catalogUi) { catalogUi.latestTracks.take(6) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
    ) {
        // Degradado ambiental suave en la zona superior
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(brush = ambientTopBrush),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item(key = "home-top-header", contentType = "home_header") {
                val recentsCount = remember(catalogUi, libraryState.recentTrackIds, libraryState.recentPlaylistIds) {
                    libraryState.recentTrackIds.count { it in catalogUi.tracksById } +
                        libraryState.recentPlaylistIds.count { it in catalogUi.playlistsById }
                }
                HomeTopHeader(
                    greeting = greeting,
                    isDarkTheme = isDark,
                    recentsCount = recentsCount,
                    onToggleTheme = onToggleTheme,
                    onOpenRecents = onOpenRecents,
                    onOpenAboutImArixu = onOpenAboutImArixu,
                    onOpenSettings = onOpenSettings,
                    onOpenInfo = onOpenInfo,
                    onOpenDeveloper = onOpenDeveloper,
                    onRefreshCatalog = onRefreshCatalog,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item(key = "home-quick-grid", contentType = "quick_access_grid") {
                val resolvedFavoriteCount = remember(catalogUi, libraryState.favoriteTrackIds) {
                    libraryState.favoriteTrackIds.count { it in catalogUi.tracksById }
                }
                HomeQuickAccessGrid(
                    catalogUi = catalogUi,
                    favoriteCount = resolvedFavoriteCount,
                    onOpenFavorites = onOpenFavorites,
                    onOpenPlaylist = onOpenPlaylist,
                    onPlayTrack = { track ->
                        val allTracks = catalogUi.latestTracks
                        val idx = allTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        onPlayTrackInContext(allTracks, idx)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item(key = "home-community-mixes", contentType = "community_mixes") {
                CommunityMixesCarousel(
                    mixes = catalogUi.communityMixes,
                    onOpenPlaylist = onOpenPlaylist,
                )
            }

            item(key = "home-more-from-community", contentType = "more_from_community") {
                val leadEra = catalogUi.featuredEra
                MoreFromCommunitySection(
                    headerTitle = leadEra?.name ?: "Artistas del Chat",
                    headerCoverUrl = catalogUi.featuredPlaylist?.coverUrl
                        ?: catalogUi.communityArtists.firstOrNull()?.coverUrl,
                    headerAccentColor = featuredAccent,
                    artists = catalogUi.communityArtists,
                    onSelectArtist = onSelectArtist,
                )
            }

            if (recentPreviewTracks.isNotEmpty()) {
                item(key = "home-recent-tracks-header", contentType = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Destacados del directo",
                                style = MaterialTheme.typography.titleLarge,
                                color = ArixuColors.TextPrimary,
                            )
                            Text(
                                text = "Pulsa cualquiera para escuchar al instante",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArixuColors.TextSecondary,
                            )
                        }

                        Text(
                            text = "Ver todo",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArixuColors.AccentActive,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenExplore)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                itemsIndexed(
                    items = recentPreviewTracks,
                    key = { _, track -> "home-trk-${track.id}" },
                    contentType = { _, _ -> "track_row" },
                ) { index, track ->
                    val accent = catalogUi.accentForEra(track.eraId)
                    TrackRowCard(
                        track = track,
                        accentColor = accent,
                        isCurrentTrack = currentTrackId == track.id,
                        isPlaying = isPlaying,
                        isFavorite = track.id in libraryState.favoriteTrackIds,
                        onClick = { onPlayTrackInContext(recentPreviewTracks, index) },
                        onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            item(key = "home-bottom-spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
