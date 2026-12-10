package com.imarixu.arixumusic

import android.content.Context
import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.repository.CatalogRepository
import com.imarixu.arixumusic.player.AndroidAudioPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Contenedor de ciclo de vida de aplicación en Android para que `PlayerManager`,
 * la cola y el reproductor Media3 sobrevivan a rotaciones y recreaciones de Activity.
 */
internal object AndroidAppContainer {
    private var initialized = false

    lateinit var catalogRepository: CatalogRepository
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
            val audioController = AndroidAudioPlayerController(
                context = appContext,
                externalScope = appScope,
            )
            catalogRepository = MockCatalogRepository()
            libraryManager = LibraryManager()
            playerManager = PlayerManager(
                controller = audioController,
                scope = appScope,
            )
            initialized = true
        }
    }
}
