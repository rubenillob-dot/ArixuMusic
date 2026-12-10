package com.imarixu.arixumusic

import android.content.Context
import com.imarixu.arixumusic.data.local.AndroidKeyValueStorage
import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.remote.CatalogConfig
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.player.AndroidAudioPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Contenedor de ciclo de vida de aplicación en Android para que `PlayerManager`,
 * `RemoteCatalogRepository`, la caché local y el reproductor Media3 sobrevivan a rotaciones.
 */
internal object AndroidAppContainer {
    private var initialized = false

    lateinit var catalogRepository: RemoteCatalogRepository
        private set
    lateinit var libraryManager: LibraryManager
        private set
    lateinit var playerManager: PlayerManager
        private set

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appContext = context.applicationContext
            val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

            val storage = AndroidKeyValueStorage(appContext)
            val catalogCache = LocalCatalogCache(storage)
            val userPreferences = LocalUserPreferences(storage)
            val remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = CatalogConfig.DEFAULT_CATALOG_URL,
            )

            catalogRepository = RemoteCatalogRepository(
                remoteDataSource = remoteDataSource,
                localCache = catalogCache,
            )
            libraryManager = LibraryManager(localPreferences = userPreferences)

            val audioController = AndroidAudioPlayerController(
                context = appContext,
                externalScope = appScope,
            )
            playerManager = PlayerManager(
                controller = audioController,
                scope = appScope,
            )
            initialized = true
        }
    }
}
