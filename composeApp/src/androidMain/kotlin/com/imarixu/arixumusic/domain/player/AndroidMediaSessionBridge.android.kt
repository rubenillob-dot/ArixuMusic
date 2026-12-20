package com.imarixu.arixumusic.domain.player

import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope

/**
 * Puente seguro entre [PlayerManager] y [com.imarixu.arixumusic.player.ArixuPlaybackService]
 * (AndroidX Media3 `MediaSession`) para sincronizar comandos nativos de anterior/siguiente
 * con el estado real de la cola, modo aleatorio y repetición sin bucles ni fugas de callbacks.
 */
internal object ArixuMediaSessionTransportHub {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var attachedManager: PlayerManager? = null

    @Volatile
    private var isDispatchingTransportAction: Boolean = false

    fun attach(playerManager: PlayerManager): PlatformMediaSessionBridge {
        attachedManager = playerManager
        return object : PlatformMediaSessionBridge {
            override fun dispose() {
                if (attachedManager === playerManager) {
                    attachedManager = null
                }
            }
        }
    }

    fun canSkipNext(): Boolean? =
        attachedManager?.metaState?.value?.canSkipNext

    fun canSkipPrevious(): Boolean? =
        attachedManager?.metaState?.value?.canSkipPrevious

    /**
     * Enruta la acción nativa "Siguiente" de la notificación / pantalla de bloqueo / Bluetooth
     * hacia [PlayerManager.next], respetando aleatorio y repetición sin provocar reentrancia.
     */
    fun dispatchNext(): Boolean {
        val manager = attachedManager ?: return false
        if (isDispatchingTransportAction) return true
        runOnMainThread {
            if (isDispatchingTransportAction) return@runOnMainThread
            isDispatchingTransportAction = true
            try {
                manager.next(fromTrackEnd = false)
            } finally {
                isDispatchingTransportAction = false
            }
        }
        return true
    }

    /**
     * Enruta la acción nativa "Anterior" de la notificación / pantalla de bloqueo / Bluetooth
     * hacia [PlayerManager.previous], respetando umbral de reinicio (3s), aleatorio y repetición.
     */
    fun dispatchPrevious(): Boolean {
        val manager = attachedManager ?: return false
        if (isDispatchingTransportAction) return true
        runOnMainThread {
            if (isDispatchingTransportAction) return@runOnMainThread
            isDispatchingTransportAction = true
            try {
                manager.previous()
            } finally {
                isDispatchingTransportAction = false
            }
        }
        return true
    }

    private fun runOnMainThread(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }
}

actual fun bindPlatformMediaSession(
    playerManager: PlayerManager,
    scope: CoroutineScope,
): PlatformMediaSessionBridge = ArixuMediaSessionTransportHub.attach(playerManager)
