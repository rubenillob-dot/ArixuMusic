package com.imarixu.arixumusic

import android.content.Context
import com.imarixu.arixumusic.data.local.AndroidKeyValueStorage
import com.imarixu.arixumusic.data.local.LocalAppSettings
import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.data.local.LocalDailyMoodCheckIn
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.remote.CatalogConfig
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.mood.DailyMoodManager
import com.imarixu.arixumusic.domain.player.PlatformMediaSessionBridge
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.player.bindPlatformMediaSession
import com.imarixu.arixumusic.domain.settings.AppSettingsManager
import com.imarixu.arixumusic.player.AndroidAudioPlayerController
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Contenedor de ciclo de vida de aplicación en Android optimizado para arranque en frío rápido:
 * - No realiza lecturas de disco ni inicializa OkHttp/TLS ni enlaza Media3 durante `Activity.onCreate()`.
 * - Comparte un único `HttpClient` perezoso entre Ktor (catálogo) y Coil 3 (portadas).
 */
internal object AndroidAppContainer {
    @Volatile
    private var initialized = false

    private val sharedHttpClient: HttpClient by lazy {
        RemoteCatalogDataSource.createDefaultHttpClient()
    }

    val httpClientProvider: () -> HttpClient = { sharedHttpClient }

    lateinit var catalogRepository: RemoteCatalogRepository
        private set
    lateinit var libraryManager: LibraryManager
        private set
    lateinit var settingsManager: AppSettingsManager
        private set
    lateinit var dailyMoodManager: DailyMoodManager
        private set
    lateinit var playerManager: PlayerManager
        private set
    private var mediaSessionBridge: PlatformMediaSessionBridge? = null

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appContext = context.applicationContext
            val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

            val storage = AndroidKeyValueStorage(appContext)
            val catalogCache = LocalCatalogCache(storage)
            val userPreferences = LocalUserPreferences(storage)
            val appSettings = LocalAppSettings(storage)
            val dailyMoodStorage = LocalDailyMoodCheckIn(storage)
            val remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = CatalogConfig.DEFAULT_CATALOG_URL,
                httpClientProvider = httpClientProvider,
            )

            catalogRepository = RemoteCatalogRepository(
                remoteDataSource = remoteDataSource,
                localCache = catalogCache,
                seedWithFallbackOnColdStart = true,
            )
            settingsManager = AppSettingsManager(
                localSettings = appSettings,
                persistenceScope = appScope,
                autoHydrateSync = false,
            )
            dailyMoodManager = DailyMoodManager(
                localStorage = dailyMoodStorage,
                persistenceScope = appScope,
                autoHydrateSync = false,
            )
            libraryManager = LibraryManager(
                localPreferences = userPreferences,
                persistenceScope = appScope,
                autoHydrateSync = false,
            )

            val audioController = AndroidAudioPlayerController(
                context = appContext,
                externalScope = appScope,
            )
            playerManager = PlayerManager(
                controller = audioController,
                scope = appScope,
            )
            mediaSessionBridge = bindPlatformMediaSession(
                playerManager = playerManager,
                scope = appScope,
            )
            initialized = true
        }
    }
}
