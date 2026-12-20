package com.imarixu.arixumusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.setSingletonImageLoaderFactory
import com.imarixu.arixumusic.core.PlatformBackHandler
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.i18n.AppStrings
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.mood.DailyMoodManager
import com.imarixu.arixumusic.domain.mood.DailyMoodStatus
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.repository.CatalogLoadState
import com.imarixu.arixumusic.domain.settings.AppSettingsManager
import com.imarixu.arixumusic.ui.components.ArixuBrandLogo
import com.imarixu.arixumusic.ui.components.BottomNavBar
import com.imarixu.arixumusic.ui.components.CompactConnectionErrorBanner
import com.imarixu.arixumusic.ui.components.FloatingTopActions
import com.imarixu.arixumusic.ui.components.MiniPlayerBar
import com.imarixu.arixumusic.ui.components.createArixuImageLoader
import com.imarixu.arixumusic.ui.components.resolveFloatingTopActionsVisibility
import com.imarixu.arixumusic.ui.navigation.ArixuNavigationTarget
import com.imarixu.arixumusic.ui.navigation.ArixuOverlayRoute
import com.imarixu.arixumusic.ui.navigation.ArixuRouter
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.navigation.NotFoundReason
import com.imarixu.arixumusic.ui.screens.AboutImArixuScreen
import com.imarixu.arixumusic.ui.screens.DeveloperScreen
import com.imarixu.arixumusic.ui.screens.ExploreScreen
import com.imarixu.arixumusic.ui.screens.HomeScreen
import com.imarixu.arixumusic.ui.screens.InfoScreen
import com.imarixu.arixumusic.ui.screens.LibraryFilterTab
import com.imarixu.arixumusic.ui.screens.LibraryScreen
import com.imarixu.arixumusic.ui.screens.LoadErrorScreen
import com.imarixu.arixumusic.ui.screens.MoodCheckInOverlay
import com.imarixu.arixumusic.ui.screens.NotFound404Screen
import com.imarixu.arixumusic.ui.screens.NowPlayingScreen
import com.imarixu.arixumusic.ui.screens.PlaylistDetailScreen
import com.imarixu.arixumusic.ui.screens.RecentsScreen
import com.imarixu.arixumusic.ui.screens.SettingsScreen
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.state.ConnectionErrorState
import com.imarixu.arixumusic.ui.state.ExploreFilterState
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuTheme
import com.imarixu.arixumusic.ui.theme.resolveIsDarkTheme
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Raíz compartida de ArixuMusic optimizada para evitar recomposiciones globales:
 * - Solo observa [PlayerManager.metaState] (baja frecuencia) y delega [PlayerManager.progressState]
 *   exclusivamente a los composables hoja de progreso en `MiniPlayerBar` y `NowPlayingScreen`.
 * - Precalcula [CatalogUiModel] una sola vez por catálogo descargado.
 * - Preserva [ExploreFilterState], el filtro de Biblioteca y el `LazyListState` de cada pestaña.
 * - Gestiona rutas seguras (`ArixuRouter` -> `NotFound404Screen`) y errores de red (`LoadErrorScreen`)
 *   sin interrumpir nunca la reproducción en curso.
 */
@Composable
fun ArixuMusicApp(
    playerManager: PlayerManager,
    catalogRepository: RemoteCatalogRepository,
    libraryManager: LibraryManager,
    settingsManager: AppSettingsManager = remember { AppSettingsManager() },
    dailyMoodManager: DailyMoodManager = remember { DailyMoodManager() },
    httpClientProvider: () -> HttpClient = RemoteCatalogDataSource::createDefaultHttpClient,
    initialRoute: String? = null,
    externalRouteFlow: StateFlow<String?>? = null,
    onNowPlayingVisibleChange: (Boolean) -> Unit = {},
    onMoodCheckInVisibleChange: (Boolean) -> Unit = {},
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
    val dailyMoodState by dailyMoodManager.state.collectAsState()
    val catalogLoadState by catalogRepository.state.collectAsState()
    val externalRoute = externalRouteFlow?.collectAsState()?.value
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var visitedTabs by remember { mutableStateOf(setOf(MainTab.HOME)) }
    var librarySelectedFilter by remember { mutableStateOf(LibraryFilterTab.ALL) }
    val overlayBackStack = remember { mutableStateListOf<ArixuOverlayRoute>() }
    var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var areManagersHydrated by remember { mutableStateOf(false) }
    var isRetryingCatalog by remember { mutableStateOf(false) }
    var pendingTrackRouteId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedTab) {
        if (selectedTab !in visitedTabs) {
            visitedTabs = visitedTabs + selectedTab
        }
    }

    // Estados de scroll y filtros retenidos al cambiar de pestaña sin recomponer la raíz
    val exploreFilterState = remember { ExploreFilterState() }
    val homeListState = rememberLazyListState()
    val exploreListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()

    // Hidratar primero LibraryManager antes de aplicar políticas de privacidad de Settings
    LaunchedEffect(libraryManager, settingsManager, dailyMoodManager) {
        libraryManager.hydrate()
        settingsManager.hydrate()
        dailyMoodManager.hydrate()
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
    val isMoodCheckInVisible = dailyMoodState.isVisible && !isNowPlayingVisible
    LaunchedEffect(isNowPlayingVisible) {
        onNowPlayingVisibleChange(isNowPlayingVisible)
    }
    LaunchedEffect(isMoodCheckInVisible) {
        onMoodCheckInVisibleChange(isMoodCheckInVisible)
    }

    val loadedCatalog = (catalogLoadState as? CatalogLoadState.Success)?.catalog
    val catalogUi = remember(loadedCatalog) {
        loadedCatalog?.let(CatalogUiModel::from)
    }
    val activeTrackEra = playbackMeta.currentTrack?.let { catalogUi?.erasById?.get(it.eraId) }
    val isDarkTheme = resolveIsDarkTheme(settingsState.themeMode)

    val pushOverlay = remember<(ArixuOverlayRoute) -> Unit> {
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
    val onNavigateToRoute = remember<(String?) -> Unit>(pushOverlay, dailyMoodManager) {
        { rawRoute ->
            when (val target = ArixuRouter.resolveRoute(rawRoute)) {
                null -> Unit
                is ArixuNavigationTarget.Tab -> {
                    selectedTab = target.tab
                    overlayBackStack.clear()
                }
                is ArixuNavigationTarget.Overlay -> {
                    pushOverlay(target.route)
                }
                is ArixuNavigationTarget.PlayTrack -> {
                    pendingTrackRouteId = target.trackId
                }
                ArixuNavigationTarget.OpenDailyMoodCheckIn -> {
                    dailyMoodManager.openManually()
                }
            }
        }
    }

    LaunchedEffect(initialRoute) {
        if (!initialRoute.isNullOrBlank()) {
            onNavigateToRoute(initialRoute)
        }
    }

    LaunchedEffect(externalRoute) {
        if (!externalRoute.isNullOrBlank()) {
            onNavigateToRoute(externalRoute)
        }
    }

    // Resuelve enlaces directos a una canción en cuanto el catálogo esté listo (o cae a 404 si no existe)
    LaunchedEffect(pendingTrackRouteId, catalogUi) {
        val targetId = pendingTrackRouteId ?: return@LaunchedEffect
        val readyUi = catalogUi ?: return@LaunchedEffect
        pendingTrackRouteId = null
        val track = readyUi.tracksById[targetId]
        if (track != null) {
            val allTracks = readyUi.latestTracks
            val idx = allTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            playerManager.playQueue(allTracks, startIndex = idx)
            isNowPlayingOpen = true
        } else {
            pushOverlay(
                ArixuOverlayRoute.NotFound(
                    requestedContext = targetId,
                    reason = NotFoundReason.TRACK_NOT_FOUND,
                ),
            )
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
            pushOverlay(ArixuOverlayRoute.PlaylistDetail(playlist.id))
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
    val onGoHome = remember<() -> Unit> {
        {
            selectedTab = MainTab.HOME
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
    val onSelectLibraryFilter = remember<(LibraryFilterTab) -> Unit> {
        { filter -> librarySelectedFilter = filter }
    }
    val onOpenSettings = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(ArixuOverlayRoute.Settings) }
    }
    val onOpenRecents = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(ArixuOverlayRoute.Recents) }
    }
    val onOpenAboutImArixu = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(ArixuOverlayRoute.AboutImArixu) }
    }
    val onOpenInfo = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(ArixuOverlayRoute.Info) }
    }
    val onOpenDeveloper = remember<() -> Unit>(pushOverlay) {
        { pushOverlay(ArixuOverlayRoute.Developer) }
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
    val onClearAllLocalData = remember<() -> Unit>(libraryManager, catalogRepository, dailyMoodManager, coroutineScope) {
        {
            libraryManager.clearAllLocalData()
            dailyMoodManager.resetTodayState(reopenImmediately = false)
            coroutineScope.launch { catalogRepository.clearLocalCache() }
        }
    }
    val onOpenDailyMoodCheckIn = remember<() -> Unit>(dailyMoodManager) {
        { dailyMoodManager.openManually() }
    }
    val onResetDailyMoodCheckIn = remember<() -> Unit>(dailyMoodManager) {
        { dailyMoodManager.resetTodayState(reopenImmediately = false) }
    }
    val onListenRecommendedMoodTrack = remember<(Track) -> Unit>(playerManager, catalogUi, dailyMoodManager) {
        { recommended ->
            val queue = catalogUi?.latestTracks?.takeIf { it.isNotEmpty() } ?: listOf(recommended)
            val startIndex = queue.indexOfFirst { it.id == recommended.id }.let { idx ->
                if (idx >= 0) idx else 0
            }
            val currentState = playerManager.state.value
            if (currentState.currentTrack?.id == recommended.id) {
                if (!currentState.isPlaying) {
                    playerManager.play()
                }
            } else {
                playerManager.playQueue(queue, startIndex = startIndex)
            }
            dailyMoodManager.closeOverlay()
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
    val onSetVolume = remember<(Float) -> Unit>(playerManager) {
        playerManager::setVolume
    }
    val onSelectQueueTrack = remember<(Track) -> Unit>(playerManager) {
        { selected ->
            if (playerManager.state.value.currentTrack?.id != selected.id) {
                playerManager.playTrack(selected)
            } else if (!playerManager.state.value.isPlaying) {
                playerManager.play()
            }
        }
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
        {
            if (!isRetryingCatalog) {
                coroutineScope.launch {
                    isRetryingCatalog = true
                    try {
                        catalogRepository.retry()
                    } finally {
                        isRetryingCatalog = false
                    }
                }
            }
        }
    }
    val onLoadDemoCatalog = remember<() -> Unit>(catalogRepository, coroutineScope) {
        {
            coroutineScope.launch {
                catalogRepository.loadDemoCatalog()
            }
        }
    }

    // Botón/gesto "Atrás" del sistema: cierra capas internas sin salir de la app ni cortar el audio
    val hasOverlayBackTarget = isNowPlayingVisible || isMoodCheckInVisible || overlayBackStack.isNotEmpty()
    PlatformBackHandler(enabled = hasOverlayBackTarget) {
        when {
            isNowPlayingVisible -> isNowPlayingOpen = false
            isMoodCheckInVisible -> dailyMoodManager.closeOverlay()
            overlayBackStack.isNotEmpty() -> popOverlay()
        }
    }

    val appStrings = remember(settingsState.appLanguage) {
        AppStrings.forLanguage(settingsState.appLanguage)
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
    ArixuTheme(
        themeMode = settingsState.themeMode,
        themePreset = settingsState.themePreset,
        lastDarkThemePreset = settingsState.lastDarkThemePreset,
        fontPreset = settingsState.fontPreset,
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
                        if (isNowPlayingVisible || isMoodCheckInVisible) {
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
                                onPrevious = onPreviousTrack,
                                onTogglePlayPause = onTogglePlayPause,
                                onNext = onNextTrack,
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

                val topOverlay = overlayBackStack.lastOrNull()
                val hasLocalLibraryItems = libraryState.favoriteTrackIds.isNotEmpty() ||
                    libraryState.recentTrackIds.isNotEmpty()
                val isCatalogReady = catalogLoadState is CatalogLoadState.Success && catalogUi != null
                val topActionsVisibility = resolveFloatingTopActionsVisibility(
                    isCatalogReady = isCatalogReady,
                    selectedTab = selectedTab,
                    activeOverlay = topOverlay,
                )
                val resolvedFavoritesCount = remember(catalogUi, libraryState.favoriteTrackIds) {
                    val readyUi = catalogUi ?: return@remember 0
                    libraryState.favoriteTrackIds.count { it in readyUi.tracksById }
                }
                val resolvedRecentsCount = remember(
                    catalogUi,
                    libraryState.recentTrackIds,
                    libraryState.recentPlaylistIds,
                ) {
                    val readyUi = catalogUi ?: return@remember 0
                    libraryState.recentTrackIds.count { it in readyUi.tracksById } +
                        libraryState.recentPlaylistIds.count { it in readyUi.playlistsById }
                }
                val syncWarning = (catalogLoadState as? CatalogLoadState.Success)
                    ?.takeIf {
                        topOverlay !is ArixuOverlayRoute.NotFound &&
                            topOverlay !is ArixuOverlayRoute.ConnectionError
                    }
                    ?.syncWarning

                Column(modifier = contentModifier) {
                    syncWarning?.let { warning ->
                        CompactConnectionErrorBanner(
                            message = warning,
                            isRetrying = isRetryingCatalog,
                            onRetry = onRetryCatalog,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        val screenModifier = Modifier.fillMaxSize()

                        when {
                            // Error 404 dedicado: disponible incluso si el catálogo remoto falló, sin cortar el audio
                            topOverlay is ArixuOverlayRoute.NotFound -> {
                                NotFound404Screen(
                                    reason = topOverlay.reason,
                                    requestedContext = topOverlay.requestedContext,
                                    canGoBack = overlayBackStack.size > 1 || catalogUi != null,
                                    hasActivePlayback = playbackMeta.hasActiveTrack,
                                    onGoHome = onGoHome,
                                    onGoBack = popOverlay,
                                    onGoExplore = onOpenExploreFromHome,
                                    onGoAbout = onOpenAboutImArixu,
                                    modifier = screenModifier,
                                )
                            }

                            // Pantalla dedicada de error de conexión/carga invocada desde el enrutador o una acción
                            topOverlay is ArixuOverlayRoute.ConnectionError -> {
                                LoadErrorScreen(
                                    errorState = topOverlay.errorState.copy(
                                        isRetrying = isRetryingCatalog,
                                        hasLocalLibraryContent = hasLocalLibraryItems,
                                    ),
                                    hasActivePlayback = playbackMeta.hasActiveTrack,
                                    onRetry = {
                                        onRetryCatalog()
                                        popOverlay()
                                    },
                                    onOpenOfflineCatalog = if (catalogUi == null) onLoadDemoCatalog else null,
                                    onGoHome = onGoHome,
                                    onGoBack = popOverlay,
                                    onOpenLibrary = if (catalogUi != null) onOpenFavoritesFromHome else null,
                                    modifier = screenModifier,
                                )
                            }

                            catalogLoadState is CatalogLoadState.Loading -> {
                                CatalogLoadingView(modifier = screenModifier)
                            }

                            catalogLoadState is CatalogLoadState.Error -> {
                                val errorState = catalogLoadState as CatalogLoadState.Error
                                val uiError = remember(errorState.message, isRetryingCatalog, hasLocalLibraryItems) {
                                    ConnectionErrorState.fromSafeMessage(
                                        rawMessage = errorState.message,
                                        isRetrying = isRetryingCatalog,
                                        hasOfflineCatalogOption = true,
                                        hasLocalLibraryContent = hasLocalLibraryItems,
                                    )
                                }
                                LoadErrorScreen(
                                    errorState = uiError,
                                    hasActivePlayback = playbackMeta.hasActiveTrack,
                                    onRetry = onRetryCatalog,
                                    onOpenOfflineCatalog = onLoadDemoCatalog,
                                    onGoHome = null,
                                    onGoBack = null,
                                    onOpenLibrary = null,
                                    modifier = screenModifier,
                                )
                            }

                            catalogLoadState is CatalogLoadState.Success -> {
                                val readyCatalogUi = catalogUi ?: return@Box
                                val activeTrackId = playbackMeta.currentTrack?.id
                                val isPlaying = playbackMeta.isPlaying
                                val hasActiveOverlay = topOverlay != null
                                val keepHomeAlive = MainTab.HOME in visitedTabs || selectedTab == MainTab.HOME
                                val keepExploreAlive = MainTab.EXPLORE in visitedTabs || selectedTab == MainTab.EXPLORE
                                val keepLibraryAlive = MainTab.LIBRARY in visitedTabs || selectedTab == MainTab.LIBRARY

                                // Mantiene vivas las pestañas ya visitadas para que el cambio de vista sea instantáneo
                                if (keepHomeAlive) {
                                    HomeScreen(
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
                                        onToggleFavoriteTrack = onToggleFavoriteTrack,
                                        modifier = screenModifier.keepAliveVisible(!hasActiveOverlay && selectedTab == MainTab.HOME),
                                    )
                                }

                                if (keepExploreAlive) {
                                    ExploreScreen(
                                        catalogUi = readyCatalogUi,
                                        filterState = exploreFilterState,
                                        currentTrackId = activeTrackId,
                                        isPlaying = isPlaying,
                                        libraryState = libraryState,
                                        listState = exploreListState,
                                        onPlayTrackInContext = onPlayTrackInContext,
                                        onToggleFavoriteTrack = onToggleFavoriteTrack,
                                        modifier = screenModifier.keepAliveVisible(!hasActiveOverlay && selectedTab == MainTab.EXPLORE),
                                    )
                                }

                                if (keepLibraryAlive) {
                                    LibraryScreen(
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
                                        onSelectFilter = onSelectLibraryFilter,
                                        modifier = screenModifier.keepAliveVisible(!hasActiveOverlay && selectedTab == MainTab.LIBRARY),
                                    )
                                }

                                when (val activeOverlay = topOverlay) {
                                    ArixuOverlayRoute.Info -> {
                                        InfoScreen(
                                            catalogVersion = readyCatalogUi.catalog.version,
                                            totalTracksCount = readyCatalogUi.catalog.tracks.size,
                                            totalPlaylistsCount = readyCatalogUi.catalog.playlists.size,
                                            onBack = popOverlay,
                                            modifier = screenModifier,
                                        )
                                    }

                                    ArixuOverlayRoute.Developer -> {
                                        DeveloperScreen(
                                            onBack = popOverlay,
                                            onOpenLegalInfo = onOpenInfo,
                                            modifier = screenModifier,
                                        )
                                    }

                                    ArixuOverlayRoute.AboutImArixu -> {
                                        AboutImArixuScreen(
                                            onBack = popOverlay,
                                            onOpenLegalInfo = onOpenInfo,
                                            modifier = screenModifier,
                                        )
                                    }

                                    ArixuOverlayRoute.Settings -> {
                                        val moodStatusSummary = remember(dailyMoodState) {
                                            val record = dailyMoodState.todayRecord
                                            when (record?.status) {
                                                DailyMoodStatus.COMPLETED -> {
                                                    val moodName = record.selectedMood?.label ?: "Emoción elegida"
                                                    "Completado hoy (${record.dateIso}) · $moodName"
                                                }
                                                DailyMoodStatus.DISMISSED ->
                                                    "Descartado hoy (${record.dateIso}) · volverá mañana"
                                                null ->
                                                    "Pendiente hoy · se mostrará automáticamente en tu próxima apertura"
                                            }
                                        }
                                        SettingsScreen(
                                            settings = settingsState,
                                            isDarkTheme = isDarkTheme,
                                            recentsCount = resolvedRecentsCount,
                                            favoritesCount = resolvedFavoritesCount,
                                            catalogVersion = readyCatalogUi.catalog.version,
                                            totalTracksCount = readyCatalogUi.catalog.tracks.size,
                                            onBack = popOverlay,
                                            onSetThemeMode = settingsManager::setThemeMode,
                                            onSetThemePreset = settingsManager::setThemePreset,
                                            onSetFontPreset = settingsManager::setFontPreset,
                                            onToggleDarkLight = onToggleTheme,
                                            onSetAppLanguage = settingsManager::setAppLanguage,
                                            onSetAutoplayNext = settingsManager::setAutoplayNext,
                                            onSetDefaultRepeatMode = settingsManager::setDefaultRepeatMode,
                                            onSetShowLyricsAndLoreByDefault = settingsManager::setShowLyricsAndLoreByDefault,
                                            onSetLyricOffsetMs = settingsManager::setLyricOffsetMs,
                                            onSetDataSaverMode = settingsManager::setDataSaverMode,
                                            onSetConfirmBeforeClearingData = settingsManager::setConfirmBeforeClearingData,
                                            onSetSaveRecentHistory = settingsManager::setSaveRecentHistory,
                                            onSetPersistFavoritesLocally = settingsManager::setPersistFavoritesLocally,
                                            onClearRecents = onClearRecents,
                                            onClearCatalogCacheAndRefresh = onClearCatalogCacheAndRefresh,
                                            onClearAllLocalData = onClearAllLocalData,
                                            onResetDefaults = settingsManager::resetToDefaults,
                                            onOpenInfo = onOpenInfo,
                                            dailyMoodStatusSummary = moodStatusSummary,
                                            onOpenDailyMoodCheckIn = onOpenDailyMoodCheckIn,
                                            onResetDailyMoodCheckIn = onResetDailyMoodCheckIn,
                                            modifier = screenModifier,
                                        )
                                    }

                                    ArixuOverlayRoute.Recents -> {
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
                                            modifier = screenModifier,
                                        )
                                    }

                                    is ArixuOverlayRoute.PlaylistDetail -> {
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
                                                modifier = screenModifier,
                                            )
                                        } else {
                                            // Si la playlist solicitada no existe en el catálogo -> vista 404 dedicada
                                            NotFound404Screen(
                                                reason = NotFoundReason.PLAYLIST_NOT_FOUND,
                                                requestedContext = activeOverlay.playlistId,
                                                canGoBack = true,
                                                hasActivePlayback = playbackMeta.hasActiveTrack,
                                                onGoHome = onGoHome,
                                                onGoBack = popOverlay,
                                                onGoExplore = onOpenExploreFromHome,
                                                onGoAbout = onOpenAboutImArixu,
                                                modifier = screenModifier,
                                            )
                                        }
                                    }

                                    is ArixuOverlayRoute.NotFound,
                                    is ArixuOverlayRoute.ConnectionError,
                                    null,
                                    -> Unit
                                }
                            }
                        }

                        if (topActionsVisibility.showSettingsButton) {
                            FloatingTopActions(
                                showThemeToggle = topActionsVisibility.showThemeToggle,
                                isDarkTheme = isDarkTheme,
                                recentsCount = resolvedRecentsCount,
                                onToggleTheme = onToggleTheme,
                                onOpenRecents = onOpenRecents,
                                onOpenAboutImArixu = onOpenAboutImArixu,
                                onOpenSettings = onOpenSettings,
                                onOpenInfo = onOpenInfo,
                                onOpenDeveloper = onOpenDeveloper,
                                onRefreshCatalog = onRetryCatalog,
                                onOpenDailyMoodCheckIn = onOpenDailyMoodCheckIn,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 12.dp, end = 16.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isMoodCheckInVisible,
                enter = fadeIn(animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)),
            ) {
                MoodCheckInOverlay(
                    availableTracks = catalogUi?.latestTracks.orEmpty(),
                    erasById = catalogUi?.erasById.orEmpty(),
                    isCatalogLoading = catalogLoadState is CatalogLoadState.Loading,
                    currentlyPlayingTrack = playbackMeta.currentTrack,
                    isAudioPlaying = playbackMeta.isPlaying,
                    initialMood = dailyMoodState.todayRecord?.selectedMood,
                    onMoodConfirmed = { mood, recommendedTrackId ->
                        dailyMoodManager.recordMoodSelection(
                            mood = mood,
                            recommendedTrackId = recommendedTrackId,
                        )
                    },
                    onListenRecommendedTrack = onListenRecommendedMoodTrack,
                    onEnterApp = dailyMoodManager::closeOverlay,
                    onNotInterested = dailyMoodManager::dismissNotInterested,
                    modifier = Modifier.fillMaxSize(),
                )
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
                        volumeStateFlow = playerManager.volumeState,
                        onSetVolume = onSetVolume,
                        onSelectQueueTrack = onSelectQueueTrack,
                        initialLyricsMode = settingsState.showLyricsAndLoreByDefault,
                        showLoreNote = settingsState.showLyricsAndLoreByDefault,
                        lyricOffsetMs = settingsState.lyricOffsetMs,
                        onChangeLyricOffsetMs = settingsManager::setLyricOffsetMs,
                    )
                }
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
            ArixuBrandLogo(
                size = 58.dp,
                cornerRadius = 16.dp,
                elevated = true,
                accentBorder = true,
                contentDescription = "Logo de ArixuMusic",
            )
            CircularProgressIndicator(color = ArixuColors.AccentActive)
            Text(
                text = "Cargando catálogo de ArixuMusic...",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )
        }
    }
}

/**
 * Mantiene vivo el árbol de composición y medición de una pestaña ya visitada,
 * omitiendo su colocación (dibujado y hit-testing = 0) mientras permanece oculta.
 */
private fun Modifier.keepAliveVisible(visible: Boolean): Modifier =
    this
        .then(
            if (!visible) {
                Modifier.semantics {
                    @Suppress("DEPRECATION")
                    invisibleToUser()
                }
            } else {
                Modifier
            },
        )
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                if (visible) {
                    placeable.place(0, 0)
                }
            }
        }
