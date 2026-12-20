@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.imarixu.arixumusic.domain.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import platform.Foundation.NSData
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.UIKit.UIImage
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Integración nativa de controles multimedia para iOS (`iosMain`) mediante
 * [MPNowPlayingInfoCenter] y [MPRemoteCommandCenter]:
 * - Conecta `playCommand`, `pauseCommand`, `togglePlayPauseCommand`, `nextTrackCommand`,
 *   `previousTrackCommand` y `changePlaybackPositionCommand` al mismo [PlayerManager].
 * - Publica metadatos, duración, progreso, estado y portada en caché (descargada fuera del hilo UI).
 * - Guarda los tokens de suscripción para retirarlos limpiamente en [dispose] sin fugas ni bucles.
 */
private class IosMediaSessionBridge(
    private val playerManager: PlayerManager,
    parentScope: CoroutineScope,
) : PlatformMediaSessionBridge {

    private val bridgeJob = SupervisorJob(parentScope.coroutineContext[Job])
    private val bridgeScope = CoroutineScope(parentScope.coroutineContext + bridgeJob)
    private val commandCenter: MPRemoteCommandCenter = MPRemoteCommandCenter.sharedCommandCenter()
    private val nowPlayingCenter: MPNowPlayingInfoCenter = MPNowPlayingInfoCenter.defaultCenter()

    private val registeredTargets = mutableListOf<Pair<MPRemoteCommand, Any>>()
    private var artworkFetchJob: Job? = null
    private var cachedArtworkUrl: String? = null
    private var cachedArtwork: MPMediaItemArtwork? = null
    private var isDisposed: Boolean = false
    private var isDispatchingRemoteCommand: Boolean = false

    init {
        registerRemoteCommands()
        observePlayerState()
    }

    private fun registerRemoteCommands() {
        registerCommand(commandCenter.playCommand) {
            dispatchGuarded { playerManager.play() }
        }
        registerCommand(commandCenter.pauseCommand) {
            dispatchGuarded { playerManager.pause() }
        }
        registerCommand(commandCenter.togglePlayPauseCommand) {
            dispatchGuarded { playerManager.togglePlayPause() }
        }
        registerCommand(commandCenter.nextTrackCommand) {
            dispatchGuarded { playerManager.next(fromTrackEnd = false) }
        }
        registerCommand(commandCenter.previousTrackCommand) {
            dispatchGuarded { playerManager.previous() }
        }

        val seekCommand = commandCenter.changePlaybackPositionCommand
        seekCommand.enabled = true
        val seekToken = seekCommand.addTargetWithHandler { event ->
            val positionEvent = event as? MPChangePlaybackPositionCommandEvent
                ?: return@addTargetWithHandler MPRemoteCommandHandlerStatusCommandFailed
            val targetMs = (positionEvent.positionTime * 1_000.0).toLong().coerceAtLeast(0L)
            dispatchGuarded { playerManager.seekTo(targetMs) }
        }
        registeredTargets += seekCommand to seekToken
    }

    private fun registerCommand(
        command: MPRemoteCommand,
        action: () -> Long,
    ) {
        command.enabled = true
        val token = command.addTargetWithHandler { _ -> action() }
        registeredTargets += command to token
    }

    private fun dispatchGuarded(block: () -> Unit): Long {
        if (isDisposed) return MPRemoteCommandHandlerStatusCommandFailed
        if (isDispatchingRemoteCommand) return MPRemoteCommandHandlerStatusSuccess
        isDispatchingRemoteCommand = true
        return try {
            block()
            MPRemoteCommandHandlerStatusSuccess
        } catch (_: Throwable) {
            MPRemoteCommandHandlerStatusCommandFailed
        } finally {
            isDispatchingRemoteCommand = false
        }
    }

    private fun observePlayerState() {
        bridgeScope.launch {
            playerManager.metaState
                .map { meta ->
                    buildMediaSessionMetadataSnapshot(
                        meta = meta,
                        progress = playerManager.progressState.value,
                    )
                }
                .distinctUntilChanged()
                .collect { snapshot ->
                    applySnapshot(snapshot)
                }
        }

        // Actualiza posición cada segundo redondeado sin redescargar portadas
        bridgeScope.launch {
            playerManager.progressState
                .map { (it.trackId to (it.durationMs / 1_000L)) to (it.progressMs / 1_000L) }
                .distinctUntilChanged()
                .collect {
                    val snapshot = buildMediaSessionMetadataSnapshot(
                        meta = playerManager.metaState.value,
                        progress = playerManager.progressState.value,
                    )
                    applySnapshot(snapshot)
                }
        }
    }

    private fun applySnapshot(snapshot: MediaSessionMetadataSnapshot?) {
        if (isDisposed) return
        if (snapshot == null) {
            artworkFetchJob?.cancel()
            cachedArtworkUrl = null
            cachedArtwork = null
            onMainQueue {
                commandCenter.nextTrackCommand.enabled = false
                commandCenter.previousTrackCommand.enabled = false
                nowPlayingCenter.nowPlayingInfo = null
            }
            return
        }

        val artworkUrl = snapshot.artworkUrl
        if (artworkUrl != cachedArtworkUrl) {
            cachedArtworkUrl = artworkUrl
            cachedArtwork = null
            fetchArtworkAsync(artworkUrl, expectedTrackId = snapshot.trackId)
        }

        val currentArtwork = if (artworkUrl == cachedArtworkUrl) cachedArtwork else null
        publishNowPlayingInfo(snapshot = snapshot, artwork = currentArtwork)
    }

    private fun fetchArtworkAsync(
        artworkUrl: String?,
        expectedTrackId: String,
    ) {
        artworkFetchJob?.cancel()
        if (artworkUrl.isNullOrBlank()) return
        artworkFetchJob = bridgeScope.launch(Dispatchers.Default) {
            val loadedArtwork = runCatching {
                val nsUrl = NSURL.URLWithString(artworkUrl) ?: return@runCatching null
                val data = NSData.dataWithContentsOfURL(nsUrl) ?: return@runCatching null
                val image = UIImage(data = data)
                MPMediaItemArtwork(boundsSize = image.size) { _ -> image }
            }.getOrNull()

            if (isDisposed || loadedArtwork == null || cachedArtworkUrl != artworkUrl) return@launch
            cachedArtwork = loadedArtwork

            val latest = buildMediaSessionMetadataSnapshot(
                meta = playerManager.metaState.value,
                progress = playerManager.progressState.value,
            )
            if (latest != null && latest.trackId == expectedTrackId) {
                publishNowPlayingInfo(snapshot = latest, artwork = loadedArtwork)
            }
        }
    }

    private fun publishNowPlayingInfo(
        snapshot: MediaSessionMetadataSnapshot,
        artwork: MPMediaItemArtwork?,
    ) {
        onMainQueue {
            if (isDisposed) return@onMainQueue
            commandCenter.nextTrackCommand.enabled = snapshot.canSkipNext
            commandCenter.previousTrackCommand.enabled = snapshot.canSkipPrevious

            val info = mutableMapOf<Any?, Any?>()
            info[MPMediaItemPropertyTitle] = snapshot.title
            info[MPMediaItemPropertyArtist] = snapshot.artist
            info[MPMediaItemPropertyAlbumTitle] = snapshot.album
            if (snapshot.durationMs > 0L) {
                info[MPMediaItemPropertyPlaybackDuration] = NSNumber(double = snapshot.durationMs / 1_000.0)
            }
            info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = NSNumber(double = snapshot.positionMs / 1_000.0)
            info[MPNowPlayingInfoPropertyPlaybackRate] = NSNumber(double = if (snapshot.isPlaying) 1.0 else 0.0)
            if (artwork != null) {
                info[MPMediaItemPropertyArtwork] = artwork
            }
            nowPlayingCenter.nowPlayingInfo = info
        }
    }

    private fun onMainQueue(block: () -> Unit) {
        dispatch_async(dispatch_get_main_queue(), block)
    }

    override fun dispose() {
        if (isDisposed) return
        isDisposed = true
        artworkFetchJob?.cancel()
        bridgeJob.cancel()
        val targetsSnapshot = registeredTargets.toList()
        registeredTargets.clear()
        cachedArtworkUrl = null
        cachedArtwork = null
        onMainQueue {
            targetsSnapshot.forEach { (command, token) ->
                command.removeTarget(token)
            }
            nowPlayingCenter.nowPlayingInfo = null
        }
    }
}

actual fun bindPlatformMediaSession(
    playerManager: PlayerManager,
    scope: CoroutineScope,
): PlatformMediaSessionBridge = IosMediaSessionBridge(
    playerManager = playerManager,
    parentScope = scope,
)
