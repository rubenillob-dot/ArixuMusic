package com.imarixu.arixumusic

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.window.ComposeViewport
import com.imarixu.arixumusic.core.observeWebLocationRoute
import com.imarixu.arixumusic.core.openSafeWebExternalUrl
import com.imarixu.arixumusic.core.syncWebDocumentTheme
import com.imarixu.arixumusic.data.local.LocalAppSettings
import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.data.local.LocalDailyMoodCheckIn
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.local.createWebKeyValueStorage
import com.imarixu.arixumusic.data.remote.CatalogConfig
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.mood.DailyMoodManager
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.player.bindPlatformMediaSession
import com.imarixu.arixumusic.domain.settings.AppSettingsManager
import com.imarixu.arixumusic.player.createWebAudioPlayerController
import com.imarixu.arixumusic.ui.theme.paletteForPreset
import com.imarixu.arixumusic.ui.theme.resolveCurrentThemePreset
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val sharedHttpClient: HttpClient by lazy {
        RemoteCatalogDataSource.createDefaultHttpClient()
    }
    val httpClientProvider: () -> HttpClient = { sharedHttpClient }

    val storage = createWebKeyValueStorage()
    val catalogRepository = RemoteCatalogRepository(
        remoteDataSource = RemoteCatalogDataSource(
            catalogUrl = CatalogConfig.DEFAULT_CATALOG_URL,
            httpClientProvider = httpClientProvider,
        ),
        localCache = LocalCatalogCache(storage),
        seedWithFallbackOnColdStart = true,
    )
    val settingsManager = AppSettingsManager(
        localSettings = LocalAppSettings(storage),
        persistenceScope = appScope,
        autoHydrateSync = false,
    )
    val dailyMoodManager = DailyMoodManager(
        localStorage = LocalDailyMoodCheckIn(storage),
        persistenceScope = appScope,
        autoHydrateSync = false,
    )
    val libraryManager = LibraryManager(
        localPreferences = LocalUserPreferences(storage),
        persistenceScope = appScope,
        autoHydrateSync = false,
    )
    val playerManager = PlayerManager(
        controller = createWebAudioPlayerController(),
        scope = appScope,
    )
    bindPlatformMediaSession(playerManager = playerManager, scope = appScope)
    val webRouteFlow = observeWebLocationRoute(appScope)

    ComposeViewport {
        val settings by settingsManager.state.collectAsState()
        val effectivePreset = resolveCurrentThemePreset(
            themeMode = settings.themeMode,
            themePreset = settings.themePreset,
            lastDarkThemePreset = settings.lastDarkThemePreset,
        )
        val activePalette = paletteForPreset(effectivePreset)
        LaunchedEffect(activePalette.isDark, activePalette.backgroundHex) {
            syncWebDocumentTheme(
                isDark = activePalette.isDark,
                backgroundHex = activePalette.backgroundHex,
            )
        }
        val safeWebUriHandler = remember {
            object : UriHandler {
                override fun openUri(uri: String) {
                    openSafeWebExternalUrl(uri)
                }
            }
        }

        CompositionLocalProvider(LocalUriHandler provides safeWebUriHandler) {
            ArixuMusicApp(
                playerManager = playerManager,
                catalogRepository = catalogRepository,
                libraryManager = libraryManager,
                settingsManager = settingsManager,
                dailyMoodManager = dailyMoodManager,
                httpClientProvider = httpClientProvider,
                externalRouteFlow = webRouteFlow,
            )
        }
    }
}
