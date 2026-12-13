package com.imarixu.arixumusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.setSingletonImageLoaderFactory
import com.imarixu.arixumusic.core.PlatformBackHandler
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.repository.CatalogLoadState
import com.imarixu.arixumusic.domain.settings.AppSettingsManager
import com.imarixu.arixumusic.ui.components.BottomNavBar
import com.imarixu.arixumusic.ui.components.MiniPlayerBar
import com.imarixu.arixumusic.ui.components.createArixuImageLoader
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.screens.AboutImArixuScreen
import com.imarixu.arixumusic.ui.screens.ExploreScreen
import com.imarixu.arixumusic.ui.screens.HomeScreen
import com.imarixu.arixumusic.ui.screens.InfoScreen
import com.imarixu.arixumusic.ui.screens.LibraryFilterTab
import com.imarixu.arixumusic.ui.screens.LibraryScreen
import com.imarixu.arixumusic.ui.screens.NowPlayingScreen
import com.imarixu.arixumusic.ui.screens.PlaylistDetailScreen
import com.imarixu.arixumusic.ui.screens.RecentsScreen
import com.imarixu.arixumusic.ui.screens.SettingsScreen
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.state.ExploreFilterState
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuTheme
import com.imarixu.arixumusic.ui.theme.resolveIsDarkTheme
import io.ktor.client.HttpClient
import kotlinx.coroutines.launch
import kotlin.random.Random

private sealed interface OverlayRoute {
    data class PlaylistDetail(val playlistId: String) : OverlayRoute
    data object Settings : OverlayRoute
    data object Recents : OverlayRoute
    data object AboutImArixu : OverlayRoute
    data object Info : OverlayRoute
}

/**
 * Raíz compartida de ArixuMusic optimizada para evitar recomposiciones globales:
 * - Solo observa [PlayerManager.metaState] (baja frecuencia) y delega [PlayerManager.progressState]
 *   exclusivamente a los composables hoja de progreso en `MiniPlayerBar` y `NowPlayingScreen`.
 * - Precalcula [CatalogUiModel] una sola vez por catálogo descargado.
 * - Preserva [ExploreFilterState], el filtro de Biblioteca y el `LazyListState` de cada pestaña.
 */
@Composable
fun ArixuMusicApp(
    playerManager: PlayerManager,
    catalogRepository: RemoteCatalogRepository,
    libraryManager: LibraryManager,
    settingsManager: AppSettingsManager = remember { AppSettingsManager() },
    httpClientProvider: () -> HttpClient = RemoteCatalogDataSource::createDefaultHttpClient,
    onNowPlayingVisibleChange: (Boolean) -> Unit = {},
) {
    setSingletonImageLoaderFactory { context ->
        createArixuImageLoader(
            context = context,
            httpClientProvider = httpClientProvider,
        )
    }

    val playbackMeta by playerManager.metaState.collectAsState()
    val libraryState by libraryManager.state.collectAsState()
    val settingsState by settingsManager.state.collectAsState()
    val catalogLoadState by catalogRepository.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var librarySelectedFilter by remember { mutableStateOf(LibraryFilterTab.ALL) }
    val overlayBackStack = remember { mutableStateListOf<OverlayRoute>() }
    var isNowPlayingOpen by remember { mutableStateOf(false) }
    var areManagersHydrated by remember { mutableStateOf(false) }

    // Estados de scroll y filtros retenidos al cambiar de pestaña sin recomponer la raíz
    val exploreFilterState = remember { ExploreFilterState() }
    val homeListState = rememberLazyListState()
    val exploreListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()

    // Hidratar primero LibraryManager antes de aplicar políticas de privacidad de Settings
    LaunchedEffect(libraryManager, settingsManager) {
        libraryManager.hydrate()
        settingsManager.hydrate()
        areManagersHydrated = true
    }

    LaunchedEffect(catalogRepository) {
        catalogRepository.loadCatalog()
    }

    LaunchedEffect(settingsState.autoplayNext) {
        playerManager.setAutoplayNext(settingsState.autoplayNext)
    }

    LaunchedEffect(settingsState.defaultRepeatMode) {
        playerManager.setRepeatMode(settingsState.defaultRepeatMode)
    }

    LaunchedEffect(
        areManagersHydrated,
        settingsState.saveRecentHistory,
        settingsState.persistFavoritesLocally,
    ) {
        if (!areManagersHydrated) return@LaunchedEffect
        libraryManager.configurePrivacy(
            saveRecentHistory = settingsState.saveRecentHistory,
            persistFavoritesLocally = settingsState.persistFavoritesLocally,
        )
    }

    LaunchedEffect(playbackMeta.currentTrack?.id) {
        playbackMeta.currentTrack?.id?.let { trackId ->
            libraryManager.recordPlayedTrack(trackId)
        }
    }

    // Si la cola queda vacía, colapsa el estado del reproductor expandido
    LaunchedEffect(playbackMeta.hasActiveTrack) {
        if (!playbackMeta.hasActiveTrack) {
            isNowPlayingOpen = false
        }
    }

    val isNowPlayingVisible = isNowPlayingOpen && playbackMeta.hasActiveTrack
    LaunchedEffect(isNowPlayingVisible) {
        onNowPlayingVisibleChange(isNowPlayingVisible)
    }

    val loadedCatalog = (catalogLoadState as? CatalogLoadState.Success)?.catalog
    val catalogUi = remember(loadedCatalog) {
        loadedCatalog?.let(CatalogUiModel::from)
    }
    val activeTrackEra = playbackMeta.currentTrack?.let { catalogUi?.erasById?.get(it.eraId) }
    val isDarkTheme = resolveIsDarkTheme(settingsState.themeMode)

    val pushOverlay = remember<(OverlayRoute) -> Unit> {
        { route ->
            if (overlayBackStack.lastOrNull() != route) {
                overlayBackStack.add(route)
            }
        }
    }
    val popOverlay = remember<() -> Unit> {
        {
            if (overlayBackStack.isNotEmpty()) {
                overlayBackStack.removeAt(overlayBackStack.lastIndex)
            }
        }
    }

    // Callbacks estables memorizados para favorecer el skipping de hijos en recomposición
    val onPlayTrackInContext = remember<(List<Track>, Int) -> Unit>(playerManager) {
        { tracks, index ->
            val targetTrack = tracks.getOrNull(index)
            val currentState = playerManager.state.value
            val sameQueue = currentState.queue.size == tracks.size &&
                currentState.queue.indices.all { i -> currentState.queue[i].id == tracks[i].id }
            if (targetTrack != null && currentState.currentTrack?.id == targetTrack.id && sameQueue) {
                // Si ya suena la misma canción dentro del mismo contexto, abre la vista sin cortar el audio
                if (!currentState.isPlaying) {
                    playerManager.play()
                }
            } else {
                playerManager.playQueue(tracks, startIndex = index)
            }
            isNowPlayingOpen = true
        }
    }
    val onShufflePlaylist = remember<(List<Track>) -> Unit>(playerManager) {
        { tracks ->
            if (tracks.isNotEmpty()) {
                val startIndex = if (tracks.size > 1) Random.nextInt(tracks.size) else 0
                playerManager.setShuffle(true)
                playerManager.playQueue(tracks, startIndex = startIndex)
                isNowPlayingOpen = true
            }
        }
    }
    val onPlayPlaylist = remember<(Playlist) -> Unit>(playerManager, libraryManager, catalogUi) {
        { playlist ->
            libraryManager.recordVisitedPlaylist(playlist.id)
            val tracks = catalogUi?.tracksForPlaylist(playlist.id).orEmpty()
            if (tracks.isNotEmpty()) {
                playerManager.playQueue(tracks, startIndex = 0)
            }
        }
    }
    val onToggleFavoriteTrack = remember<(String) -> Unit>(libraryManager) {
        libraryManager::toggleFavoriteTrack
    }
    val onToggleSavedPlaylist = remember<(String) -> Unit>(libraryManager) {
        libraryManager::toggleSavedPlaylist
    }
    val onOpenPlaylist = remember<(Playlist) -> Unit>(libraryManager, pushOverlay) {
        { playlist ->
            libraryManager.recordVisitedPlaylist(playlist.id)
            pushOverlay(OverlayRoute.PlaylistDetail(playlist.id))
        }
    }
    val onSelectTab = remember<(MainTab) -> Unit> {
        { tab ->
            if (tab == MainTab.LIBRARY && selectedTab != MainTab.LIBRARY) {
                librarySelectedFilter = LibraryFilterTab.ALL
            }
            selectedTab = tab
            overlayBackStack.clear()
        }
    }
    val onOpenFavoritesFromHome = remember<() -> Unit> {
        {
            librarySelectedFilter = LibraryFilterTab.FAVORITES
            selectedTab = MainTab.LIBRARY
            overlayBackStack.clear()
        }
    }
    val onSelectArtistFromHome = remember<(String) -> Unit>(exploreFilterState) {
        { artistName ->
            exploreFilterState.clear()
            exploreFilterState.updateQuery(artistName)
            selectedTab = MainTab.EXPLORE
            overlayBackStack.clear()
        }
    }
    val onOpenExploreFromHome = remember<() -> Unit> {
        {
            selectedTab = MainTab.EXPLORE
            overlayBackStack.clear()
        }
    }
    val onOpenSettings = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(OverlayRoute.Settings) }
    }
    val onOpenRecents = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(OverlayRoute.Recents) }
    }
    val onOpenAboutImArixu = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(OverlayRoute.AboutImArixu) }
    }
    val onOpenInfo = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(OverlayRoute.Info) }
    }
    val onToggleTheme = remember<() -> Unit>(settingsManager, isDarkTheme) {
        { settingsManager.toggleDarkLight(currentlyDark = isDarkTheme) }
    }
    val onClearRecents = remember<() -> Unit>(libraryManager) {
        libraryManager::clearRecentHistory
    }
    val onClearCatalogCacheAndRefresh = remember<() -> Unit>(catalogRepository, coroutineScope) {
        {
            coroutineScope.launch {
                catalogRepository.clearLocalCache()
                catalogRepository.retry()
            }
        }
    }
    val onClearAllLocalData = remember<() -> Unit>(libraryManager, catalogRepository, coroutineScope) {
        {
            libraryManager.clearAllLocalData()
            coroutineScope.launch { catalogRepository.clearLocalCache() }
        }
    }
    val onTogglePlayPause = remember<() -> Unit>(playerManager) {
        playerManager::togglePlayPause
    }
    val onNextTrack = remember<() -> Unit>(playerManager) {
        { playerManager.next(fromTrackEnd = false) }
    }
    val onPreviousTrack = remember<() -> Unit>(playerManager) {
        playerManager::previous
    }
    val onToggleShuffle = remember<() -> Unit>(playerManager) {
        playerManager::toggleShuffle
    }
    val onCycleRepeatMode = remember<() -> Unit>(playerManager) {
        playerManager::cycleRepeatMode
    }
    val onSeekTo = remember<(Long) -> Unit>(playerManager) {
        playerManager::seekTo
    }
    val onDismissError = remember<() -> Unit>(playerManager) {
        playerManager::clearError
    }
    val onOpenNowPlaying = remember<() -> Unit> {
        { isNowPlayingOpen = true }
    }
    val onCollapseNowPlaying = remember<() -> Unit> {
        { isNowPlayingOpen = false }
    }
    val onRetryCatalog = remember<() -> Unit>(catalogRepository, coroutineScope) {
        { coroutineScope.launch { catalogRepository.retry() } }
    }
    val onLoadDemoCatalog = remember<() -> Unit>(catalogRepository, coroutineScope) {
        { coroutineScope.launch { catalogRepository.loadDemoCatalog() } }
    }

    // Botón/gesto "Atrás" del sistema: cierra capas internas sin salir de la app ni cortar el audio
    val hasOverlayBackTarget = isNowPlayingVisible || overlayBackStack.isNotEmpty()
    PlatformBackHandler(enabled = hasOverlayBackTarget) {
        when {
            isNowPlayingVisible -> isNowPlayingOpen = false
            overlayBackStack.isNotEmpty() -> popOverlay()
        }
    }

    ArixuTheme(
        themeMode = settingsState.themeMode,
        dataSaverMode = settingsState.dataSaverMode,
    ) {
        val activeAccentColor = catalogUi?.accentForEra(playbackMeta.currentTrack?.eraId)
            ?: ArixuColors.AccentActive

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArixuColors.Background),
            contentAlignment = Alignment.TopCenter,
        ) {
            Scaffold(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize()
                    .then(
                        if (isNowPlayingVisible) {
                            Modifier.semantics {
                                @Suppress("DEPRECATION")
                                invisibleToUser()
                            }
                        } else {
                            Modifier
                        },
                    ),
                containerColor = ArixuColors.Background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = playbackMeta.hasActiveTrack,
                            enter = slideInVertically(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                initialOffsetY = { it },
                            ) + fadeIn(tween(200)),
                            exit = slideOutVertically(
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                targetOffsetY = { it },
                            ) + fadeOut(tween(180)),
                        ) {
                            val miniTrackId = playbackMeta.currentTrack?.id
                            MiniPlayerBar(
                                playbackMeta = playbackMeta,
                                progressStateFlow = playerManager.progressState,
                                accentColor = activeAccentColor,
                                isFavorite = miniTrackId != null && miniTrackId in libraryState.favoriteTrackIds,
                                onToggleFavorite = miniTrackId?.let { id -> { onToggleFavoriteTrack(id) } },
                                onTogglePlayPause = onTogglePlayPause,
                                onOpenNowPlaying = onOpenNowPlaying,
                            )
                        }
                        BottomNavBar(
                            selectedTab = selectedTab,
                            accentColor = ArixuColors.AccentActive,
                            onSelectTab = onSelectTab,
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
                            onRetry = onRetryCatalog,
                            onLoadDemo = onLoadDemoCatalog,
                            modifier = contentModifier,
                        )
                    }

                    is CatalogLoadState.Success -> {
                        val readyCatalogUi = catalogUi ?: return@Scaffold
                        val activeTrackId = playbackMeta.currentTrack?.id
                        val isPlaying = playbackMeta.isPlaying

                        Column(modifier = contentModifier) {
                            state.syncWarning?.let { warning ->
                                OfflineSyncBanner(
                                    message = warning,
                                    onRetry = onRetryCatalog,
                                )
                            }

                            val resolvedFavoritesCount = remember(readyCatalogUi, libraryState.favoriteTrackIds) {
                                libraryState.favoriteTrackIds.count { it in readyCatalogUi.tracksById }
                            }
                            val resolvedRecentsCount = remember(
                                readyCatalogUi,
                                libraryState.recentTrackIds,
                                libraryState.recentPlaylistIds,
                            ) {
                                libraryState.recentTrackIds.count { it in readyCatalogUi.tracksById } +
                                    libraryState.recentPlaylistIds.count { it in readyCatalogUi.playlistsById }
                            }

                            when (val activeOverlay = overlayBackStack.lastOrNull()) {
                                OverlayRoute.Info -> {
                                    InfoScreen(
                                        catalogVersion = readyCatalogUi.catalog.version,
                                        totalTracksCount = readyCatalogUi.catalog.tracks.size,
                                        totalPlaylistsCount = readyCatalogUi.catalog.playlists.size,
                                        onBack = popOverlay,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                OverlayRoute.AboutImArixu -> {
                                    AboutImArixuScreen(
                                        onBack = popOverlay,
                                        onOpenLegalInfo = onOpenInfo,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                OverlayRoute.Settings -> {
                                    SettingsScreen(
                                        settings = settingsState,
                                        isDarkTheme = isDarkTheme,
                                        recentsCount = resolvedRecentsCount,
                                        favoritesCount = resolvedFavoritesCount,
                                        catalogVersion = readyCatalogUi.catalog.version,
                                        totalTracksCount = readyCatalogUi.catalog.tracks.size,
                                        onBack = popOverlay,
                                        onSetThemeMode = settingsManager::setThemeMode,
                                        onToggleDarkLight = onToggleTheme,
                                        onSetAutoplayNext = settingsManager::setAutoplayNext,
                                        onSetDefaultRepeatMode = settingsManager::setDefaultRepeatMode,
                                        onSetShowLyricsAndLoreByDefault = settingsManager::setShowLyricsAndLoreByDefault,
                                        onSetDataSaverMode = settingsManager::setDataSaverMode,
                                        onSetConfirmBeforeClearingData = settingsManager::setConfirmBeforeClearingData,
                                        onSetSaveRecentHistory = settingsManager::setSaveRecentHistory,
                                        onSetPersistFavoritesLocally = settingsManager::setPersistFavoritesLocally,
                                        onClearRecents = onClearRecents,
                                        onClearCatalogCacheAndRefresh = onClearCatalogCacheAndRefresh,
                                        onClearAllLocalData = onClearAllLocalData,
                                        onResetDefaults = settingsManager::resetToDefaults,
                                        onOpenInfo = onOpenInfo,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                OverlayRoute.Recents -> {
                                    RecentsScreen(
                                        catalogUi = readyCatalogUi,
                                        libraryState = libraryState,
                                        settings = settingsState,
                                        currentTrackId = activeTrackId,
                                        isPlaying = isPlaying,
                                        onBack = popOverlay,
                                        onPlayTrackInContext = onPlayTrackInContext,
                                        onOpenPlaylist = onOpenPlaylist,
                                        onPlayPlaylist = onPlayPlaylist,
                                        onToggleFavoriteTrack = onToggleFavoriteTrack,
                                        onToggleSavedPlaylist = onToggleSavedPlaylist,
                                        onClearRecents = onClearRecents,
                                        onOpenSettings = onOpenSettings,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                is OverlayRoute.PlaylistDetail -> {
                                    val resolvedPlaylist = readyCatalogUi.playlistsById[activeOverlay.playlistId]
                                    if (resolvedPlaylist != null) {
                                        PlaylistDetailScreen(
                                            catalogUi = readyCatalogUi,
                                            playlist = resolvedPlaylist,
                                            currentTrackId = activeTrackId,
                                            isPlaying = isPlaying,
                                            libraryState = libraryState,
                                            onBack = popOverlay,
                                            onPlayTrackInContext = onPlayTrackInContext,
                                            onShufflePlaylist = onShufflePlaylist,
                                            onToggleFavoriteTrack = onToggleFavoriteTrack,
                                            onToggleSavedPlaylist = onToggleSavedPlaylist,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        LaunchedEffect(activeOverlay.playlistId) { popOverlay() }
                                    }
                                }

                                null -> {
                                    when (selectedTab) {
                                        MainTab.HOME -> HomeScreen(
                                            catalogUi = readyCatalogUi,
                                            currentTrackId = activeTrackId,
                                            isPlaying = isPlaying,
                                            libraryState = libraryState,
                                            listState = homeListState,
                                            onPlayTrackInContext = onPlayTrackInContext,
                                            onOpenPlaylist = onOpenPlaylist,
                                            onOpenFavorites = onOpenFavoritesFromHome,
                                            onSelectArtist = onSelectArtistFromHome,
                                            onOpenExplore = onOpenExploreFromHome,
                                            onToggleTheme = onToggleTheme,
                                            onOpenRecents = onOpenRecents,
                                            onOpenAboutImArixu = onOpenAboutImArixu,
                                            onOpenSettings = onOpenSettings,
                                            onOpenInfo = onOpenInfo,
                                            onRefreshCatalog = onRetryCatalog,
                                            onToggleFavoriteTrack = onToggleFavoriteTrack,
                                            modifier = Modifier.weight(1f),
                                        )

                                        MainTab.EXPLORE -> ExploreScreen(
                                            catalogUi = readyCatalogUi,
                                            filterState = exploreFilterState,
                                            currentTrackId = activeTrackId,
                                            isPlaying = isPlaying,
                                            libraryState = libraryState,
                                            listState = exploreListState,
                                            onPlayTrackInContext = onPlayTrackInContext,
                                            onToggleFavoriteTrack = onToggleFavoriteTrack,
                                            modifier = Modifier.weight(1f),
                                        )

                                        MainTab.LIBRARY -> LibraryScreen(
                                            catalogUi = readyCatalogUi,
                                            currentTrackId = activeTrackId,
                                            isPlaying = isPlaying,
                                            libraryState = libraryState,
                                            listState = libraryListState,
                                            onPlayTrackInContext = onPlayTrackInContext,
                                            onOpenPlaylist = onOpenPlaylist,
                                            onPlayPlaylist = onPlayPlaylist,
                                            onToggleFavoriteTrack = onToggleFavoriteTrack,
                                            onToggleSavedPlaylist = onToggleSavedPlaylist,
                                            initialFilter = librarySelectedFilter,
                                            selectedFilter = librarySelectedFilter,
                                            onSelectFilter = { librarySelectedFilter = it },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isNowPlayingVisible,
                enter = slideInVertically(
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                    initialOffsetY = { it },
                ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                exit = slideOutVertically(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    targetOffsetY = { it },
                ) + fadeOut(animationSpec = tween(durationMillis = 200)),
            ) {
                val activeTrack = playbackMeta.currentTrack
                if (activeTrack != null) {
                    val onToggleCurrentFavorite = remember(libraryManager, activeTrack.id) {
                        { libraryManager.toggleFavoriteTrack(activeTrack.id) }
                    }
                    NowPlayingScreen(
                        playbackMeta = playbackMeta,
                        progressStateFlow = playerManager.progressState,
                        era = activeTrackEra,
                        isFavorite = activeTrack.id in libraryState.favoriteTrackIds,
                        onCollapse = onCollapseNowPlaying,
                        onToggleFavorite = onToggleCurrentFavorite,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNextTrack,
                        onPrevious = onPreviousTrack,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeatMode = onCycleRepeatMode,
                        onSeekTo = onSeekTo,
                        onDismissError = onDismissError,
                        initialLyricsMode = settingsState.showLyricsAndLoreByDefault,
                        showLoreNote = settingsState.showLyricsAndLoreByDefault,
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
            CircularProgressIndicator(color = ArixuColors.AccentActive)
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
                    color = ArixuColors.AccentActive,
                ) {
                    Text(
                        text = "Reintentar descarga",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.OnAccentActive,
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
                        text = "Abrir catálogo local integrado",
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
        border = BorderStroke(1.dp, ArixuColors.AccentInfo.copy(alpha = 0.45f)),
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
                color = ArixuColors.AccentInfo,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
