package com.imarixu.arixumusic.ui.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.ImArixuLinks
import com.imarixu.arixumusic.data.repository.GeneratedCommunityCatalog
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.mood.MoodEmotion
import com.imarixu.arixumusic.domain.settings.AppSettingsState
import com.imarixu.arixumusic.domain.settings.FontPresetOption
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.domain.settings.ThemePresetOption
import com.imarixu.arixumusic.ui.components.BottomNavBar
import com.imarixu.arixumusic.ui.components.FloatingTopActions
import com.imarixu.arixumusic.ui.components.MiniPlayerBar
import com.imarixu.arixumusic.ui.components.about.SocialLinksGrid
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.screens.AboutImArixuScreen
import com.imarixu.arixumusic.ui.screens.DailyMoodCheckInScreen
import com.imarixu.arixumusic.ui.screens.DeveloperScreen
import com.imarixu.arixumusic.ui.screens.ExploreScreen
import com.imarixu.arixumusic.ui.screens.HomeScreen
import com.imarixu.arixumusic.ui.screens.InfoScreen
import com.imarixu.arixumusic.ui.screens.LibraryScreen
import com.imarixu.arixumusic.ui.screens.NowPlayingScreen
import com.imarixu.arixumusic.ui.screens.PlaylistDetailScreen
import com.imarixu.arixumusic.ui.screens.RecentsScreen
import com.imarixu.arixumusic.ui.screens.SettingsScreen
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.state.ExploreFilterState
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuTheme
import kotlinx.coroutines.flow.MutableStateFlow

private fun previewCatalogUi(): CatalogUiModel =
    CatalogUiModel.from(GeneratedCommunityCatalog.catalog)

private fun previewLibraryState(catalogUi: CatalogUiModel): LibraryState = LibraryState(
    favoriteTrackIds = catalogUi.catalog.tracks.take(4).map { it.id }.toSet(),
    savedPlaylistIds = catalogUi.catalog.playlists.take(2).map { it.id }.toSet(),
    recentTrackIds = catalogUi.catalog.tracks.take(3).map { it.id },
    recentPlaylistIds = catalogUi.catalog.playlists.take(2).map { it.id },
)

@Preview(
    name = "HomeScreen — Oscuro",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun HomeScreenPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val libraryState = remember { previewLibraryState(catalogUi) }
    val activeTrack = catalogUi.catalog.tracks.firstOrNull()
    val accent = catalogUi.accentForEra(activeTrack?.eraId)
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 34_000L, durationMs = 95_000L))
    }

    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ArixuColors.Background),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                HomeScreen(
                    catalogUi = catalogUi,
                    currentTrackId = activeTrack?.id,
                    isPlaying = true,
                    libraryState = libraryState,
                    listState = rememberLazyListState(),
                    onPlayTrackInContext = { _, _ -> },
                    onOpenPlaylist = {},
                    onOpenFavorites = {},
                    onSelectArtist = {},
                    onOpenExplore = {},
                    onToggleFavoriteTrack = {},
                    greeting = "Buenas tardes, Arixulito",
                    modifier = Modifier.fillMaxSize(),
                )
                FloatingTopActions(
                    showThemeToggle = true,
                    isDarkTheme = true,
                    recentsCount = 3,
                    onToggleTheme = {},
                    onOpenRecents = {},
                    onOpenAboutImArixu = {},
                    onOpenSettings = {},
                    onOpenInfo = {},
                    onOpenDeveloper = {},
                    onRefreshCatalog = {},
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 16.dp),
                )
            }
            MiniPlayerBar(
                playbackMeta = PlaybackMetaState(
                    currentTrack = activeTrack,
                    isPlaying = true,
                ),
                progressStateFlow = progressFlow,
                accentColor = accent,
                isFavorite = true,
                onToggleFavorite = {},
                onTogglePlayPause = {},
                onOpenNowPlaying = {},
            )
            BottomNavBar(
                selectedTab = MainTab.HOME,
                accentColor = ArixuColors.AccentActive,
                onSelectTab = {},
            )
        }
    }
}

@Preview(
    name = "HomeScreen — Modo Claro",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun HomeScreenLightPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val libraryState = remember { previewLibraryState(catalogUi) }
    val activeTrack = catalogUi.catalog.tracks.firstOrNull()
    val accent = catalogUi.accentForEra(activeTrack?.eraId)
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 34_000L, durationMs = 95_000L))
    }

    ArixuTheme(themeMode = ThemeModeOption.LIGHT) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ArixuColors.Background),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                HomeScreen(
                    catalogUi = catalogUi,
                    currentTrackId = activeTrack?.id,
                    isPlaying = true,
                    libraryState = libraryState,
                    listState = rememberLazyListState(),
                    onPlayTrackInContext = { _, _ -> },
                    onOpenPlaylist = {},
                    onOpenFavorites = {},
                    onSelectArtist = {},
                    onOpenExplore = {},
                    onToggleFavoriteTrack = {},
                    greeting = "Buenos días, Arixulito",
                    modifier = Modifier.fillMaxSize(),
                )
                FloatingTopActions(
                    showThemeToggle = true,
                    isDarkTheme = false,
                    recentsCount = 3,
                    onToggleTheme = {},
                    onOpenRecents = {},
                    onOpenAboutImArixu = {},
                    onOpenSettings = {},
                    onOpenInfo = {},
                    onOpenDeveloper = {},
                    onRefreshCatalog = {},
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 16.dp),
                )
            }
            MiniPlayerBar(
                playbackMeta = PlaybackMetaState(
                    currentTrack = activeTrack,
                    isPlaying = true,
                ),
                progressStateFlow = progressFlow,
                accentColor = accent,
                isFavorite = false,
                onToggleFavorite = {},
                onTogglePlayPause = {},
                onOpenNowPlaying = {},
            )
            BottomNavBar(
                selectedTab = MainTab.HOME,
                accentColor = ArixuColors.AccentActive,
                onSelectTab = {},
            )
        }
    }
}

@Preview(
    name = "PlaylistDetailScreen — Numerada",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun PlaylistDetailScreenPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val playlist = catalogUi.featuredPlaylist ?: catalogUi.catalog.playlists.first()
    val libraryState = remember { previewLibraryState(catalogUi) }

    ArixuTheme {
        PlaylistDetailScreen(
            catalogUi = catalogUi,
            playlist = playlist,
            currentTrackId = catalogUi.catalog.tracks.firstOrNull()?.id,
            isPlaying = true,
            libraryState = libraryState,
            onBack = {},
            onPlayTrackInContext = { _, _ -> },
            onToggleFavoriteTrack = {},
            onToggleSavedPlaylist = {},
        )
    }
}

@Preview(
    name = "ExploreScreen — Buscador y Filtros",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun ExploreScreenPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val libraryState = remember { previewLibraryState(catalogUi) }
    val filterState = remember { ExploreFilterState() }

    ArixuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArixuColors.Background),
        ) {
            ExploreScreen(
                catalogUi = catalogUi,
                filterState = filterState,
                currentTrackId = catalogUi.catalog.tracks.firstOrNull()?.id,
                isPlaying = false,
                libraryState = libraryState,
                listState = rememberLazyListState(),
                onPlayTrackInContext = { _, _ -> },
                onToggleFavoriteTrack = {},
            )
        }
    }
}

@Preview(
    name = "LibraryScreen — Oscuro (Arixu Favoritos)",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun LibraryScreenPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val libraryState = remember { previewLibraryState(catalogUi) }

    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArixuColors.Background),
        ) {
            LibraryScreen(
                catalogUi = catalogUi,
                currentTrackId = catalogUi.catalog.tracks.firstOrNull()?.id,
                isPlaying = true,
                libraryState = libraryState,
                listState = rememberLazyListState(),
                onPlayTrackInContext = { _, _ -> },
                onOpenPlaylist = {},
                onPlayPlaylist = {},
                onToggleFavoriteTrack = {},
                onToggleSavedPlaylist = {},
            )
        }
    }
}

@Preview(
    name = "LibraryScreen — Claro (Arixu Favoritos)",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun LibraryScreenLightPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val libraryState = remember { previewLibraryState(catalogUi) }

    ArixuTheme(themeMode = ThemeModeOption.LIGHT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArixuColors.Background),
        ) {
            LibraryScreen(
                catalogUi = catalogUi,
                currentTrackId = catalogUi.catalog.tracks.firstOrNull()?.id,
                isPlaying = true,
                libraryState = libraryState,
                listState = rememberLazyListState(),
                onPlayTrackInContext = { _, _ -> },
                onOpenPlaylist = {},
                onPlayPlaylist = {},
                onToggleFavoriteTrack = {},
                onToggleSavedPlaylist = {},
            )
        }
    }
}

@Preview(
    name = "NowPlayingScreen — Panorámico Vertical",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun NowPlayingScreenPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 42_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                isPlaying = true,
                repeatMode = RepeatMode.ALL,
                shuffleEnabled = true,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — Modo Vinilo (Sonando)",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun NowPlayingVinylPlayingPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 38_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(
        themeMode = ThemeModeOption.DARK,
        themePreset = ThemePresetOption.CLASSIC_PURPLE,
    ) {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                queue = catalogUi.catalog.tracks.take(6),
                currentIndex = 0,
                isPlaying = true,
                repeatMode = RepeatMode.ALL,
                shuffleEnabled = true,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = true,
            initialVinylMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — Modo Vinilo Pausado (Esmeralda)",
    showBackground = true,
    backgroundColor = 0xFF040A08,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun NowPlayingVinylPausedPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 38_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(
        themeMode = ThemeModeOption.DARK,
        themePreset = ThemePresetOption.EMERALD,
        lastDarkThemePreset = ThemePresetOption.EMERALD,
    ) {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                queue = catalogUi.catalog.tracks.take(6),
                currentIndex = 0,
                isPlaying = false,
                repeatMode = RepeatMode.OFF,
                shuffleEnabled = false,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = false,
            initialVinylMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — Vinilo Sideways (Meteoros)",
    showBackground = true,
    backgroundColor = 0xFF050814,
    widthDp = 1120,
    heightDp = 680,
)
@Composable
fun NowPlayingVinylSidewaysPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 24_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(
        themeMode = ThemeModeOption.DARK,
        themePreset = ThemePresetOption.METEOR_SHOWER,
        lastDarkThemePreset = ThemePresetOption.METEOR_SHOWER,
    ) {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                queue = catalogUi.catalog.tracks.take(6),
                currentIndex = 0,
                isPlaying = true,
                repeatMode = RepeatMode.ALL,
                shuffleEnabled = false,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = true,
            initialVinylMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — Sideways Móvil Apaisado",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 844,
    heightDp = 390,
)
@Composable
fun NowPlayingLandscapePreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 19_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                queue = catalogUi.catalog.tracks.take(6),
                currentIndex = 0,
                isPlaying = true,
                repeatMode = RepeatMode.OFF,
                shuffleEnabled = false,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = true,
            initialLyricsMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — Sideways Web / Tablet (Esmeralda)",
    showBackground = true,
    backgroundColor = 0xFF040A08,
    widthDp = 1120,
    heightDp = 680,
)
@Composable
fun NowPlayingSidewaysWideDesktopPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 26_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(
        themeMode = ThemeModeOption.DARK,
        themePreset = ThemePresetOption.EMERALD,
        lastDarkThemePreset = ThemePresetOption.EMERALD,
    ) {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                queue = catalogUi.catalog.tracks.take(6),
                currentIndex = 0,
                isPlaying = true,
                repeatMode = RepeatMode.ALL,
                shuffleEnabled = true,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = true,
            initialLyricsMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — Sideways sin letra (Promo / Lore)",
    showBackground = true,
    backgroundColor = 0xFF050814,
    widthDp = 844,
    heightDp = 390,
)
@Composable
fun NowPlayingSidewaysNoLyricsPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first().copy(lyrics = null)
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 15_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(
        themeMode = ThemeModeOption.DARK,
        themePreset = ThemePresetOption.METEOR_SHOWER,
        lastDarkThemePreset = ThemePresetOption.METEOR_SHOWER,
    ) {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                queue = catalogUi.catalog.tracks.take(5),
                currentIndex = 0,
                isPlaying = true,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = false,
            initialLyricsMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — Modo LYRICS inmersivo",
    showBackground = true,
    backgroundColor = 0xFF18181B,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun NowPlayingLyricsModePreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 19_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                isPlaying = true,
                repeatMode = RepeatMode.OFF,
                shuffleEnabled = false,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = true,
            initialLyricsMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "NowPlayingScreen — LYRICS sin letra + lore",
    showBackground = true,
    backgroundColor = 0xFF18181B,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun NowPlayingLyricsEmptyPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first().copy(lyrics = null)
    val era = catalogUi.erasById[activeTrack.eraId]
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 12_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme {
        NowPlayingScreen(
            playbackMeta = PlaybackMetaState(
                currentTrack = activeTrack,
                queue = catalogUi.catalog.tracks.take(5),
                currentIndex = 0,
                isPlaying = true,
            ),
            progressStateFlow = progressFlow,
            era = era,
            isFavorite = false,
            initialLyricsMode = true,
            onCollapse = {},
            onToggleFavorite = {},
            onTogglePlayPause = {},
            onNext = {},
            onPrevious = {},
            onToggleShuffle = {},
            onCycleRepeatMode = {},
            onSeekTo = {},
            onDismissError = {},
        )
    }
}

@Preview(
    name = "SettingsScreen — Oscuro",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun SettingsScreenDarkPreview() {
    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        SettingsScreen(
            settings = AppSettingsState.Default,
            isDarkTheme = true,
            recentsCount = 5,
            favoritesCount = 4,
            catalogVersion = 3,
            totalTracksCount = 30,
            onBack = {},
            onSetThemeMode = {},
            onToggleDarkLight = {},
            onSetAutoplayNext = {},
            onSetDefaultRepeatMode = {},
            onSetShowLyricsAndLoreByDefault = {},
            onSetDataSaverMode = {},
            onSetConfirmBeforeClearingData = {},
            onSetSaveRecentHistory = {},
            onSetPersistFavoritesLocally = {},
            onClearRecents = {},
            onClearCatalogCacheAndRefresh = {},
            onClearAllLocalData = {},
            onResetDefaults = {},
            onOpenInfo = {},
        )
    }
}

@Preview(
    name = "SettingsScreen — Claro",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun SettingsScreenLightPreview() {
    ArixuTheme(
        themeMode = ThemeModeOption.LIGHT,
        themePreset = ThemePresetOption.LIGHT_EDITORIAL,
    ) {
        SettingsScreen(
            settings = AppSettingsState.Default.copy(
                themeMode = ThemeModeOption.LIGHT,
                themePreset = ThemePresetOption.LIGHT_EDITORIAL,
            ),
            isDarkTheme = false,
            recentsCount = 5,
            favoritesCount = 4,
            catalogVersion = 3,
            totalTracksCount = 30,
            onBack = {},
            onSetThemeMode = {},
            onSetThemePreset = {},
            onSetFontPreset = {},
            onToggleDarkLight = {},
            onSetAutoplayNext = {},
            onSetDefaultRepeatMode = {},
            onSetShowLyricsAndLoreByDefault = {},
            onSetDataSaverMode = {},
            onSetConfirmBeforeClearingData = {},
            onSetSaveRecentHistory = {},
            onSetPersistFavoritesLocally = {},
            onClearRecents = {},
            onClearCatalogCacheAndRefresh = {},
            onClearAllLocalData = {},
            onResetDefaults = {},
            onOpenInfo = {},
        )
    }
}

@Preview(
    name = "SettingsScreen — Esmeralda + Display",
    showBackground = true,
    backgroundColor = 0xFF040A08,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun SettingsScreenEmeraldDisplayPreview() {
    ArixuTheme(
        themeMode = ThemeModeOption.DARK,
        themePreset = ThemePresetOption.EMERALD,
        lastDarkThemePreset = ThemePresetOption.EMERALD,
        fontPreset = FontPresetOption.DISPLAY_BOLD,
    ) {
        SettingsScreen(
            settings = AppSettingsState.Default.copy(
                themeMode = ThemeModeOption.DARK,
                themePreset = ThemePresetOption.EMERALD,
                lastDarkThemePreset = ThemePresetOption.EMERALD,
                fontPreset = FontPresetOption.DISPLAY_BOLD,
            ),
            isDarkTheme = true,
            recentsCount = 5,
            favoritesCount = 4,
            catalogVersion = 3,
            totalTracksCount = 30,
            onBack = {},
            onSetThemeMode = {},
            onSetThemePreset = {},
            onSetFontPreset = {},
            onToggleDarkLight = {},
            onSetAutoplayNext = {},
            onSetDefaultRepeatMode = {},
            onSetShowLyricsAndLoreByDefault = {},
            onSetDataSaverMode = {},
            onSetConfirmBeforeClearingData = {},
            onSetSaveRecentHistory = {},
            onSetPersistFavoritesLocally = {},
            onClearRecents = {},
            onClearCatalogCacheAndRefresh = {},
            onClearAllLocalData = {},
            onResetDefaults = {},
            onOpenInfo = {},
        )
    }
}

@Preview(
    name = "SettingsScreen — Meteoros + Técnica",
    showBackground = true,
    backgroundColor = 0xFF050814,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun SettingsScreenMeteorTechPreview() {
    ArixuTheme(
        themeMode = ThemeModeOption.DARK,
        themePreset = ThemePresetOption.METEOR_SHOWER,
        lastDarkThemePreset = ThemePresetOption.METEOR_SHOWER,
        fontPreset = FontPresetOption.COMPACT_TECH,
    ) {
        SettingsScreen(
            settings = AppSettingsState.Default.copy(
                themeMode = ThemeModeOption.DARK,
                themePreset = ThemePresetOption.METEOR_SHOWER,
                lastDarkThemePreset = ThemePresetOption.METEOR_SHOWER,
                fontPreset = FontPresetOption.COMPACT_TECH,
            ),
            isDarkTheme = true,
            recentsCount = 5,
            favoritesCount = 4,
            catalogVersion = 3,
            totalTracksCount = 30,
            onBack = {},
            onSetThemeMode = {},
            onSetThemePreset = {},
            onSetFontPreset = {},
            onToggleDarkLight = {},
            onSetAutoplayNext = {},
            onSetDefaultRepeatMode = {},
            onSetShowLyricsAndLoreByDefault = {},
            onSetDataSaverMode = {},
            onSetConfirmBeforeClearingData = {},
            onSetSaveRecentHistory = {},
            onSetPersistFavoritesLocally = {},
            onClearRecents = {},
            onClearCatalogCacheAndRefresh = {},
            onClearAllLocalData = {},
            onResetDefaults = {},
            onOpenInfo = {},
        )
    }
}

@Preview(
    name = "RecentsScreen — Actividad reciente",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun RecentsScreenPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val libraryState = remember { previewLibraryState(catalogUi) }

    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        RecentsScreen(
            catalogUi = catalogUi,
            libraryState = libraryState,
            settings = AppSettingsState.Default,
            currentTrackId = catalogUi.catalog.tracks.firstOrNull()?.id,
            isPlaying = true,
            onBack = {},
            onPlayTrackInContext = { _, _ -> },
            onOpenPlaylist = {},
            onPlayPlaylist = {},
            onToggleFavoriteTrack = {},
            onToggleSavedPlaylist = {},
            onClearRecents = {},
            onOpenSettings = {},
        )
    }
}

@Preview(
    name = "MiniPlayerBar + BottomNavBar",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
)
@Composable
fun MiniPlayerAndBottomNavPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val activeTrack = catalogUi.catalog.tracks.first()
    val accent = catalogUi.accentForEra(activeTrack.eraId)
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 52_000L, durationMs = 95_000L))
    }

    ArixuTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ArixuColors.Background),
        ) {
            MiniPlayerBar(
                playbackMeta = PlaybackMetaState(
                    currentTrack = activeTrack,
                    isPlaying = true,
                ),
                progressStateFlow = progressFlow,
                accentColor = accent,
                onTogglePlayPause = {},
                onOpenNowPlaying = {},
            )
            BottomNavBar(
                selectedTab = MainTab.HOME,
                accentColor = ArixuColors.AccentActive,
                onSelectTab = {},
            )
        }
    }
}

@Preview(
    name = "InfoScreen — Oscuro",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun InfoScreenDarkPreview() {
    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        InfoScreen(
            catalogVersion = 3,
            totalTracksCount = 30,
            totalPlaylistsCount = 4,
            onBack = {},
        )
    }
}

@Preview(
    name = "InfoScreen — Claro",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun InfoScreenLightPreview() {
    ArixuTheme(themeMode = ThemeModeOption.LIGHT) {
        InfoScreen(
            catalogVersion = 3,
            totalTracksCount = 30,
            totalPlaylistsCount = 4,
            onBack = {},
        )
    }
}

@Preview(
    name = "AboutImArixuScreen — Twitch Oscuro",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun AboutImArixuScreenDarkPreview() {
    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        AboutImArixuScreen(
            onBack = {},
            onOpenLegalInfo = {},
        )
    }
}

@Preview(
    name = "AboutImArixuScreen — Twitch Claro",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun AboutImArixuScreenLightPreview() {
    ArixuTheme(themeMode = ThemeModeOption.LIGHT) {
        AboutImArixuScreen(
            onBack = {},
            onOpenLegalInfo = {},
        )
    }
}

@Preview(
    name = "Redes sociales y comunidad — Oscuro",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
)
@Composable
fun SocialLinksGridDarkPreview() {
    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ArixuColors.Background)
                .padding(16.dp),
        ) {
            SocialLinksGrid(
                links = ImArixuLinks.OFFICIAL_SOCIAL_LINKS,
                onOpenUrl = {},
            )
        }
    }
}

@Preview(
    name = "Redes sociales y comunidad — Claro",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 390,
)
@Composable
fun SocialLinksGridLightPreview() {
    ArixuTheme(themeMode = ThemeModeOption.LIGHT) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ArixuColors.Background)
                .padding(16.dp),
        ) {
            SocialLinksGrid(
                links = ImArixuLinks.OFFICIAL_SOCIAL_LINKS,
                onOpenUrl = {},
            )
        }
    }
}

@Preview(
    name = "DeveloperScreen — Oscuro",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun DeveloperScreenDarkPreview() {
    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        DeveloperScreen(
            onBack = {},
            onOpenLegalInfo = {},
        )
    }
}

@Preview(
    name = "DeveloperScreen — Modo Claro",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun DeveloperScreenLightPreview() {
    ArixuTheme(themeMode = ThemeModeOption.LIGHT) {
        DeveloperScreen(
            onBack = {},
            onOpenLegalInfo = {},
        )
    }
}

@Preview(
    name = "DailyMoodCheckIn — Selector de orbes",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun DailyMoodCheckInSelectorPreview() {
    val catalogUi = remember { previewCatalogUi() }
    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        DailyMoodCheckInScreen(
            availableTracks = catalogUi.latestTracks,
            erasById = catalogUi.erasById,
            isCatalogLoading = false,
            initialMood = MoodEmotion.RELAXED,
            hourOverride = 10,
            onMoodConfirmed = { _, _ -> },
            onListenRecommendedTrack = {},
            onEnterApp = {},
            onNotInterested = {},
        )
    }
}

@Preview(
    name = "DailyMoodCheckIn — Recomendación y frase",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 390,
    heightDp = 844,
)
@Composable
fun DailyMoodCheckInRecommendationPreview() {
    val catalogUi = remember { previewCatalogUi() }
    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        DailyMoodCheckInScreen(
            availableTracks = catalogUi.latestTracks,
            erasById = catalogUi.erasById,
            isCatalogLoading = false,
            currentlyPlayingTrack = catalogUi.latestTracks.firstOrNull(),
            isAudioPlaying = true,
            initialMood = MoodEmotion.HYPE_STREAM,
            initialShowRecommendation = true,
            hourOverride = 18,
            onMoodConfirmed = { _, _ -> },
            onListenRecommendedTrack = {},
            onEnterApp = {},
            onNotInterested = {},
        )
    }
}

@Preview(
    name = "MiniPlayerBar — Móvil estrecho (360dp Oscuro)",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 360,
)
@Composable
fun MiniPlayerBarCompactDarkPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val tracks = catalogUi.latestTracks
    val activeTrack = tracks.getOrNull(1) ?: tracks.first()
    val accent = catalogUi.accentForEra(activeTrack.eraId)
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 42_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        Box(modifier = Modifier.background(ArixuColors.Background)) {
            MiniPlayerBar(
                playbackMeta = PlaybackMetaState(
                    currentTrack = activeTrack,
                    queue = tracks,
                    currentIndex = 1,
                    isPlaying = true,
                    shuffleEnabled = true,
                    repeatMode = RepeatMode.ALL,
                    canSkipPrevious = true,
                    canSkipNext = true,
                    effectiveQueueIndex = 1,
                    effectiveQueueSize = tracks.size,
                ),
                progressStateFlow = progressFlow,
                accentColor = accent,
                isFavorite = true,
                onToggleFavorite = {},
                onPrevious = {},
                onTogglePlayPause = {},
                onNext = {},
                onOpenNowPlaying = {},
            )
        }
    }
}

@Preview(
    name = "MiniPlayerBar — Tablet / Web ancho (720dp Oscuro)",
    showBackground = true,
    backgroundColor = 0xFF050506,
    widthDp = 720,
)
@Composable
fun MiniPlayerBarWideDarkPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val tracks = catalogUi.latestTracks
    val activeTrack = tracks.first()
    val accent = catalogUi.accentForEra(activeTrack.eraId)
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 28_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(themeMode = ThemeModeOption.DARK) {
        Box(modifier = Modifier.background(ArixuColors.Background)) {
            MiniPlayerBar(
                playbackMeta = PlaybackMetaState(
                    currentTrack = activeTrack,
                    queue = tracks,
                    currentIndex = 0,
                    isPlaying = true,
                    canSkipPrevious = true,
                    canSkipNext = true,
                    effectiveQueueIndex = 0,
                    effectiveQueueSize = tracks.size,
                ),
                progressStateFlow = progressFlow,
                accentColor = accent,
                isFavorite = true,
                onToggleFavorite = {},
                onPrevious = {},
                onTogglePlayPause = {},
                onNext = {},
                onOpenNowPlaying = {},
            )
        }
    }
}

@Preview(
    name = "MiniPlayerBar — Móvil estrecho (360dp Claro)",
    showBackground = true,
    backgroundColor = 0xFFF7F7F9,
    widthDp = 360,
)
@Composable
fun MiniPlayerBarCompactLightPreview() {
    val catalogUi = remember { previewCatalogUi() }
    val tracks = catalogUi.latestTracks
    val activeTrack = tracks.first()
    val accent = catalogUi.accentForEra(activeTrack.eraId)
    val progressFlow = remember {
        MutableStateFlow(PlaybackProgressState(progressMs = 28_000L, durationMs = activeTrack.durationSec * 1_000L))
    }

    ArixuTheme(themeMode = ThemeModeOption.LIGHT) {
        Box(modifier = Modifier.background(ArixuColors.Background)) {
            MiniPlayerBar(
                playbackMeta = PlaybackMetaState(
                    currentTrack = activeTrack,
                    queue = tracks,
                    currentIndex = 0,
                    isPlaying = false,
                    canSkipPrevious = true,
                    canSkipNext = true,
                    effectiveQueueIndex = 0,
                    effectiveQueueSize = tracks.size,
                ),
                progressStateFlow = progressFlow,
                accentColor = accent,
                isFavorite = false,
                onToggleFavorite = {},
                onPrevious = {},
                onTogglePlayPause = {},
                onNext = {},
                onOpenNowPlaying = {},
            )
        }
    }
}
