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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.core.currentHourOfDay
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
import kotlinx.coroutines.delay

/**
 * Pantalla principal editorial de ArixuMusic:
 * 1. Cabecera sobria con acento controlado y saludo dinámico según la hora.
 * 2. Índice rápido en 2 columnas con superficies de borde fino 1px.
 * 3. Carrusel editorial "Mixes de la Comunidad" con numeración y collages asimétricos sin duplicar título.
 * 4. Fichas de "Voces de la Comunidad" por autor.
 * 5. Tracklist numerado de "Destacados del directo".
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
    onToggleFavoriteTrack: (String) -> Unit,
    greeting: String? = null,
    modifier: Modifier = Modifier,
) {
    var localHour by remember { mutableIntStateOf(currentHourOfDay()) }
    LaunchedEffect(greeting) {
        if (greeting != null) return@LaunchedEffect
        while (true) {
            val latestHour = currentHourOfDay()
            if (latestHour != localHour) {
                localHour = latestHour
            }
            delay(60_000L)
        }
    }
    val resolvedGreeting = greeting ?: dynamicGreetingForHour(localHour)

    val featuredAccent = catalogUi.accentForEra(catalogUi.featuredEra?.id)
    val bgColor = ArixuColors.Background
    val accentActive = ArixuColors.AccentActive
    val isDark = ArixuColors.IsDark
    val editorialMistBrush = remember(bgColor, accentActive, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                accentActive.copy(alpha = if (isDark) 0.08f else 0.05f),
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
        // Niebla superior mínima y controlada para mantener el negro profundo #050506 / blanco roto #F7F7F9
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(brush = editorialMistBrush),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item(key = "home-top-header", contentType = "home_header") {
                HomeTopHeader(
                    greeting = resolvedGreeting,
                    totalTracksCount = catalogUi.catalog.tracks.size,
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
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "TRACKLIST · SELECCIÓN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.3.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ArixuColors.TextMuted,
                            )
                            Text(
                                text = "Destacados del directo",
                                style = MaterialTheme.typography.titleLarge,
                                color = ArixuColors.TextPrimary,
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenExplore),
                            shape = RoundedCornerShape(8.dp),
                            color = ArixuColors.Surface,
                            border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                        ) {
                            Text(
                                text = "Ver todo",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = ArixuColors.AccentActive,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = recentPreviewTracks,
                    key = { _, track -> "home-trk-${track.id}" },
                    contentType = { _, _ -> "track_row" },
                ) { index, track ->
                    val accent = catalogUi.accentForEra(track.eraId)
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        TrackRowCard(
                            track = track,
                            accentColor = accent,
                            isCurrentTrack = currentTrackId == track.id,
                            isPlaying = isPlaying,
                            isFavorite = track.id in libraryState.favoriteTrackIds,
                            trackNumber = index + 1,
                            onClick = { onPlayTrackInContext(recentPreviewTracks, index) },
                            onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                        )
                        if (index < recentPreviewTracks.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = ArixuColors.BorderSubtle.copy(alpha = 0.45f),
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }

            item(key = "home-bottom-spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
