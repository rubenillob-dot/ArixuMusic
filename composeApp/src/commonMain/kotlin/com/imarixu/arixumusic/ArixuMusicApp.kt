package com.imarixu.arixumusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.repository.CatalogLoadState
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
import kotlinx.coroutines.launch

/**
 * Raíz compartida de ArixuMusic con catálogo remoto Ktor + caché offline,
 * navegación de 3 pestañas, `MiniPlayerBar` persistente y `NowPlayingScreen`.
 */
@Composable
fun ArixuMusicApp(
    playerManager: PlayerManager,
    catalogRepository: RemoteCatalogRepository,
    libraryManager: LibraryManager,
) {
    val playerState by playerManager.state.collectAsState()
    val libraryState by libraryManager.state.collectAsState()
    val catalogLoadState by catalogRepository.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var openedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var isNowPlayingOpen by remember { mutableStateOf(false) }

    // Estado de búsqueda y filtros persistente entre cambios de pestaña
    var exploreQuery by remember { mutableStateOf("") }
    var exploreEraId by remember { mutableStateOf<String?>(null) }
    var exploreStyle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(catalogRepository) {
        catalogRepository.loadCatalog()
    }

    // Guarda automáticamente cada pista reproducida en el historial reciente persistido
    LaunchedEffect(playerState.currentTrack?.id) {
        playerState.currentTrack?.id?.let { trackId ->
            libraryManager.recordPlayedTrack(trackId)
        }
    }

    val loadedCatalog = (catalogLoadState as? CatalogLoadState.Success)?.catalog
    val erasById = remember(loadedCatalog) {
        loadedCatalog?.eras?.associateBy { it.id }.orEmpty()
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
                val contentModifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)

                when (val state = catalogLoadState) {
                    CatalogLoadState.Loading -> {
                        CatalogLoadingView(modifier = contentModifier)
                    }

                    is CatalogLoadState.Error -> {
                        CatalogErrorView(
                            message = state.message,
                            onRetry = {
                                coroutineScope.launch { catalogRepository.retry() }
                            },
                            onLoadDemo = {
                                coroutineScope.launch { catalogRepository.loadDemoCatalog() }
                            },
                            modifier = contentModifier,
                        )
                    }

                    is CatalogLoadState.Success -> {
                        val catalog = state.catalog
                        Column(modifier = contentModifier) {
                            state.syncWarning?.let { warning ->
                                OfflineSyncBanner(
                                    message = warning,
                                    onRetry = {
                                        coroutineScope.launch { catalogRepository.retry() }
                                    },
                                )
                            }

                            val activePlaylistDetail = openedPlaylist
                            if (activePlaylistDetail != null) {
                                PlaylistDetailScreen(
                                    catalog = catalog,
                                    playlist = activePlaylistDetail,
                                    playerState = playerState,
                                    libraryState = libraryState,
                                    onBack = { openedPlaylist = null },
                                    onPlayTrackInContext = { tracks, index ->
                                        playerManager.playQueue(tracks, startIndex = index)
                                    },
                                    onToggleFavoriteTrack = libraryManager::toggleFavoriteTrack,
                                    onToggleSavedPlaylist = libraryManager::toggleSavedPlaylist,
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                when (selectedTab) {
                                    MainTab.HOME -> HomeScreen(
                                        catalog = catalog,
                                        playerState = playerState,
                                        libraryState = libraryState,
                                        onPlayTrackInContext = { tracks, index ->
                                            playerManager.playQueue(tracks, startIndex = index)
                                        },
                                        onOpenPlaylist = { playlist -> openedPlaylist = playlist },
                                        onPlayPlaylist = { playlist ->
                                            val tracks = CatalogSearchFilter.resolvePlaylistTracks(catalog, playlist)
                                            if (tracks.isNotEmpty()) {
                                                playerManager.playQueue(tracks, startIndex = 0)
                                            }
                                        },
                                        onToggleFavoriteTrack = libraryManager::toggleFavoriteTrack,
                                        onToggleSavedPlaylist = libraryManager::toggleSavedPlaylist,
                                        modifier = Modifier.weight(1f),
                                    )

                                    MainTab.EXPLORE -> ExploreScreen(
                                        catalog = catalog,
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
                                        modifier = Modifier.weight(1f),
                                    )

                                    MainTab.LIBRARY -> LibraryScreen(
                                        catalog = catalog,
                                        playerState = playerState,
                                        libraryState = libraryState,
                                        onPlayTrackInContext = { tracks, index ->
                                            playerManager.playQueue(tracks, startIndex = index)
                                        },
                                        onOpenPlaylist = { playlist -> openedPlaylist = playlist },
                                        onPlayPlaylist = { playlist ->
                                            val tracks = CatalogSearchFilter.resolvePlaylistTracks(catalog, playlist)
                                            if (tracks.isNotEmpty()) {
                                                playerManager.playQueue(tracks, startIndex = 0)
                                            }
                                        },
                                        onToggleFavoriteTrack = libraryManager::toggleFavoriteTrack,
                                        onToggleSavedPlaylist = libraryManager::toggleSavedPlaylist,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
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

@Composable
private fun CatalogLoadingView(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(color = ArixuColors.AccentDefault)
            Text(
                text = "Cargando catálogo de ArixuMusic...",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun CatalogErrorView(
    message: String,
    onRetry: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ArixuColors.Surface,
            border = BorderStroke(1.dp, ArixuColors.Error.copy(alpha = 0.45f)),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "No se pudo cargar el catálogo",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArixuColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onRetry),
                    shape = RoundedCornerShape(999.dp),
                    color = ArixuColors.AccentDefault,
                ) {
                    Text(
                        text = "Reintentar descarga",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.Background,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onLoadDemo),
                    shape = RoundedCornerShape(999.dp),
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Text(
                        text = "Abrir catálogo de ejemplo local",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineSyncBanner(
    message: String,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = ArixuColors.SurfaceElevated,
        border = BorderStroke(1.dp, ArixuColors.AccentCyan.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Reintentar",
                style = MaterialTheme.typography.labelLarge,
                color = ArixuColors.AccentCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
