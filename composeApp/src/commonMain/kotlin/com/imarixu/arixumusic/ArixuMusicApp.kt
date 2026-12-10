package com.imarixu.arixumusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.repository.CatalogRepository
import com.imarixu.arixumusic.ui.components.BottomNavBar
import com.imarixu.arixumusic.ui.components.MiniPlayerBar
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.screens.ExploreScreen
import com.imarixu.arixumusic.ui.screens.HomeScreen
import com.imarixu.arixumusic.ui.screens.LibraryScreen
import com.imarixu.arixumusic.ui.screens.NowPlayingScreen
import com.imarixu.arixumusic.ui.screens.PlaylistDetailScreen
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuTheme
import com.imarixu.arixumusic.ui.theme.parseAccentHex

/**
 * Raíz compartida de ArixuMusic con navegación de 3 pestañas, `MiniPlayerBar` persistente
 * y `NowPlayingScreen` superpuesta sin interrumpir ni reiniciar `PlayerManager`.
 */
@Composable
fun ArixuMusicApp(
    playerManager: PlayerManager,
    catalogRepository: CatalogRepository,
    libraryManager: LibraryManager,
) {
    val playerState by playerManager.state.collectAsState()
    val libraryState by libraryManager.state.collectAsState()

    var catalog by remember { mutableStateOf<Catalog?>(null) }
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var openedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var isNowPlayingOpen by remember { mutableStateOf(false) }

    // Estado de búsqueda y filtros persistente entre cambios de pestaña
    var exploreQuery by remember { mutableStateOf("") }
    var exploreEraId by remember { mutableStateOf<String?>(null) }
    var exploreStyle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(catalogRepository) {
        catalog = catalogRepository.getCatalog()
    }

    val erasById = remember(catalog) {
        catalog?.eras?.associateBy { it.id }.orEmpty()
    }
    val activeTrackEra = playerState.currentTrack?.let { erasById[it.eraId] }
    val activeAccentColor = parseAccentHex(activeTrackEra?.accentHex)

    ArixuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArixuColors.Background),
            contentAlignment = Alignment.TopCenter,
        ) {
            Scaffold(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize(),
                containerColor = ArixuColors.Background,
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (playerState.hasActiveTrack) {
                            MiniPlayerBar(
                                playerState = playerState,
                                accentColor = activeAccentColor,
                                onTogglePlayPause = playerManager::togglePlayPause,
                                onOpenNowPlaying = { isNowPlayingOpen = true },
                            )
                        }
                        BottomNavBar(
                            selectedTab = selectedTab,
                            accentColor = activeAccentColor,
                            onSelectTab = { tab ->
                                selectedTab = tab
                                openedPlaylist = null
                            },
                        )
                    }
                },
            ) { innerPadding ->
                val loadedCatalog = catalog
                if (loadedCatalog == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ArixuColors.AccentDefault)
                    }
                } else {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(innerPadding)

                    val activePlaylistDetail = openedPlaylist
                    if (activePlaylistDetail != null) {
                        PlaylistDetailScreen(
                            catalog = loadedCatalog,
                            playlist = activePlaylistDetail,
                            playerState = playerState,
                            libraryState = libraryState,
                            onBack = { openedPlaylist = null },
                            onPlayTrackInContext = { tracks, index ->
                                playerManager.playQueue(tracks, startIndex = index)
                            },
                            onToggleFavoriteTrack = libraryManager::toggleFavoriteTrack,
                            onToggleSavedPlaylist = libraryManager::toggleSavedPlaylist,
                            modifier = contentModifier,
                        )
                    } else {
                        when (selectedTab) {
                            MainTab.HOME -> HomeScreen(
                                catalog = loadedCatalog,
                                playerState = playerState,
                                libraryState = libraryState,
                                onPlayTrackInContext = { tracks, index ->
                                    playerManager.playQueue(tracks, startIndex = index)
                                },
                                onOpenPlaylist = { playlist -> openedPlaylist = playlist },
                                onPlayPlaylist = { playlist ->
                                    val tracks = CatalogSearchFilter.resolvePlaylistTracks(loadedCatalog, playlist)
                                    if (tracks.isNotEmpty()) {
                                        playerManager.playQueue(tracks, startIndex = 0)
                                    }
                                },
                                onToggleFavoriteTrack = libraryManager::toggleFavoriteTrack,
                                onToggleSavedPlaylist = libraryManager::toggleSavedPlaylist,
                                modifier = contentModifier,
                            )

                            MainTab.EXPLORE -> ExploreScreen(
                                catalog = loadedCatalog,
                                query = exploreQuery,
                                selectedEraId = exploreEraId,
                                selectedStyle = exploreStyle,
                                playerState = playerState,
                                libraryState = libraryState,
                                onQueryChange = { exploreQuery = it },
                                onSelectEra = { exploreEraId = it },
                                onSelectStyle = { exploreStyle = it },
                                onClearFilters = {
                                    exploreQuery = ""
                                    exploreEraId = null
                                    exploreStyle = null
                                },
                                onPlayTrackInContext = { tracks, index ->
                                    playerManager.playQueue(tracks, startIndex = index)
                                },
                                onToggleFavoriteTrack = libraryManager::toggleFavoriteTrack,
                                modifier = contentModifier,
                            )

                            MainTab.LIBRARY -> LibraryScreen(
                                catalog = loadedCatalog,
                                playerState = playerState,
                                libraryState = libraryState,
                                onPlayTrackInContext = { tracks, index ->
                                    playerManager.playQueue(tracks, startIndex = index)
                                },
                                onOpenPlaylist = { playlist -> openedPlaylist = playlist },
                                onPlayPlaylist = { playlist ->
                                    val tracks = CatalogSearchFilter.resolvePlaylistTracks(loadedCatalog, playlist)
                                    if (tracks.isNotEmpty()) {
                                        playerManager.playQueue(tracks, startIndex = 0)
                                    }
                                },
                                onToggleFavoriteTrack = libraryManager::toggleFavoriteTrack,
                                onToggleSavedPlaylist = libraryManager::toggleSavedPlaylist,
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }

            // Pantalla expandida NowPlaying superpuesta sin desmontar la navegación ni cortar audio
            AnimatedVisibility(
                visible = isNowPlayingOpen && playerState.hasActiveTrack,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            ) {
                val activeTrack = playerState.currentTrack
                if (activeTrack != null) {
                    NowPlayingScreen(
                        playerState = playerState,
                        era = activeTrackEra,
                        isFavorite = activeTrack.id in libraryState.favoriteTrackIds,
                        onCollapse = { isNowPlayingOpen = false },
                        onToggleFavorite = { libraryManager.toggleFavoriteTrack(activeTrack.id) },
                        onTogglePlayPause = playerManager::togglePlayPause,
                        onNext = { playerManager.next(fromTrackEnd = false) },
                        onPrevious = playerManager::previous,
                        onToggleShuffle = playerManager::toggleShuffle,
                        onCycleRepeatMode = playerManager::cycleRepeatMode,
                        onSeekTo = playerManager::seekTo,
                        onDismissError = playerManager::clearError,
                    )
                }
            }
        }
    }
}
