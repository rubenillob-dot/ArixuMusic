package com.imarixu.arixumusic.player

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.player.AudioPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Implementación Android de [AudioPlayerController] respaldada por AndroidX Media3
 * ([MediaController] conectado a [ArixuPlaybackService]).
 *
 * Endurecida frente a cambios rápidos de pista, errores de red, reconexiones y fugas:
 * - Coalescencia de comandos previos a la conexión del servicio (solo aplica el último estado).
 * - Prevención de `setMediaItems` redundantes que cortarían el audio al cambiar de orden/estado.
 * - Recuperación automática con `prepare()` al reintentar tras un error de ExoPlayer.
 * - Registro idempotente y limpieza garantizada del `Player.Listener` y corrutinas en `dispose()`.
 */
class AndroidAudioPlayerController(
    context: Context,
    externalScope: CoroutineScope? = null,
) : AudioPlayerController {

    private data class PendingCommandState(
        var queue: List<Track>? = null,
        var queueStartIndex: Int = 0,
        var playTrack: Track? = null,
        var playWhenReady: Boolean? = null,
        var seekMs: Long? = null,
        var repeatMode: RepeatMode? = null,
    ) {
        fun clear() {
            queue = null
            queueStartIndex = 0
            playTrack = null
            playWhenReady = null
            seekMs = null
            repeatMode = null
        }
    }

    private val appContext = context.applicationContext
    private val audioManager: AudioManager? =
        runCatching { appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    private val ownsScope = externalScope == null
    private val scope = externalScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _currentTrack = MutableStateFlow<Track?>(null)
    override val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    override val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _progress = MutableStateFlow(0L)
    override val progress: StateFlow<Long> = _progress.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    override val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _volume = MutableStateFlow(readSystemMediaVolume())
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    override val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _playbackCompleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val playbackCompleted: SharedFlow<Unit> = _playbackCompleted.asSharedFlow()

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var progressJob: Job? = null
    private var isConnecting = false
    private var isListenerAttached = false
    private var isVolumeReceiverRegistered = false
    private var isDisposed = false

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!isDisposed) {
                _volume.value = readSystemMediaVolume()
            }
        }
    }

    init {
        registerVolumeObserver()
    }

    private val tracksById = linkedMapOf<String, Track>()
    private val pendingState = PendingCommandState()
    private var autoplayNextEnabled: Boolean = true

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                syncPositionAndDuration()
                startProgressUpdates()
            } else {
                stopProgressUpdates()
                syncPositionAndDuration()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            syncPositionAndDuration()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _isBuffering.value = true
                }
                Player.STATE_READY -> {
                    _isBuffering.value = false
                    syncPositionAndDuration()
                }
                Player.STATE_ENDED -> {
                    _isBuffering.value = false
                    _isPlaying.value = false
                    stopProgressUpdates()
                    syncPositionAndDuration()
                    _playbackCompleted.tryEmit(Unit)
                }
                Player.STATE_IDLE -> {
                    _isBuffering.value = false
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mediaId = mediaItem?.mediaId
            if (mediaId != null) {
                tracksById[mediaId]?.let { matchedTrack ->
                    _currentTrack.value = matchedTrack
                    _duration.value = matchedTrack.durationSec.coerceAtLeast(0) * 1_000L
                }
            }
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && !autoplayNextEnabled) {
                mediaController?.pause()
                _isPlaying.value = false
            }
            syncPositionAndDuration()
        }

        override fun onPlayerError(error: PlaybackException) {
            _isPlaying.value = false
            _isBuffering.value = false
            stopProgressUpdates()
            _errorMessage.value = mapSafePlaybackError(error)
        }
    }

    /**
     * Conexión diferida al servicio Media3: no se ejecuta en `Activity.onCreate()`,
     * acelerando el primer fotograma y enlazando el servicio solo cuando el usuario reproduce audio.
     */
    private fun ensureConnected() {
        if (isDisposed || mediaController != null || isConnecting) return
        isConnecting = true

        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, ArixuPlaybackService::class.java),
        )
        val future = MediaController.Builder(appContext, sessionToken)
            .setListener(
                object : MediaController.Listener {
                    override fun onDisconnected(controller: MediaController) {
                        if (isListenerAttached) {
                            runCatching { controller.removeListener(playerListener) }
                            isListenerAttached = false
                        }
                        if (mediaController === controller) {
                            mediaController = null
                        }
                        controllerFuture = null
                        isConnecting = false
                        stopProgressUpdates()
                        _isPlaying.value = false
                        _isBuffering.value = false
                    }
                },
            )
            .buildAsync()
        controllerFuture = future
        future.addListener(
            {
                isConnecting = false
                if (isDisposed) {
                    MediaController.releaseFuture(future)
                    return@addListener
                }
                runCatching { future.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        if (!isListenerAttached) {
                            controller.addListener(playerListener)
                            isListenerAttached = true
                        }
                        applyPendingCommands(controller)
                        syncFullStateFromController(controller)
                    }
                    .onFailure {
                        _errorMessage.value =
                            "No se pudo conectar con el servicio de reproducción de Android."
                    }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun applyPendingCommands(controller: MediaController) {
        pendingState.repeatMode?.let { mode ->
            applyRepeatMode(controller, mode)
        }
        pendingState.queue?.let { queued ->
            applyQueue(controller, queued, pendingState.queueStartIndex)
        }
        pendingState.playTrack?.let { track ->
            applyPlay(controller, track)
        }
        pendingState.seekMs?.let { seekPos ->
            controller.seekTo(clampSeek(controller, seekPos))
        }
        when (pendingState.playWhenReady) {
            true -> {
                if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                    controller.prepare()
                }
                controller.play()
            }
            false -> controller.pause()
            null -> Unit
        }
        pendingState.clear()
    }

    override fun play(track: Track) {
        if (isDisposed) return
        val safeAudioUrl = UrlSecurityValidator.sanitizeMediaUrl(track.audioUrl)
        if (safeAudioUrl == null) {
            _errorMessage.value = "La dirección de audio de esta pista no es segura y fue bloqueada."
            return
        }
        val safeTrack = if (safeAudioUrl == track.audioUrl) track else track.copy(audioUrl = safeAudioUrl)
        tracksById[safeTrack.id] = safeTrack
        _currentTrack.value = safeTrack
        _duration.value = safeTrack.durationSec * 1_000L
        _progress.value = 0L
        _errorMessage.value = null

        val controller = mediaController
        if (controller != null) {
            applyPlay(controller, safeTrack)
        } else {
            pendingState.playTrack = safeTrack
            pendingState.seekMs = null
            pendingState.playWhenReady = true
            ensureConnected()
        }
    }

    override fun pause() {
        if (isDisposed) return
        val controller = mediaController
        if (controller != null) {
            controller.pause()
        } else {
            pendingState.playWhenReady = false
        }
    }

    override fun resume() {
        if (isDisposed) return
        _errorMessage.value = null
        val controller = mediaController
        if (controller != null) {
            if (controller.playbackState == Player.STATE_IDLE || controller.playerError != null) {
                if (controller.mediaItemCount > 0) {
                    controller.prepare()
                } else {
                    _currentTrack.value?.let { applyPlay(controller, it) }
                    return
                }
            } else if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        } else {
            pendingState.playWhenReady = true
            ensureConnected()
        }
    }

    override fun seekTo(positionMs: Long) {
        if (isDisposed) return
        val controller = mediaController
        val clamped = clampSeek(controller, positionMs)
        _progress.value = clamped
        if (controller != null) {
            controller.seekTo(clamped)
        } else {
            pendingState.seekMs = clamped
        }
    }

    override fun setVolume(volume: Float) {
        if (isDisposed) return
        val clamped = volume.coerceIn(0f, 1f)
        _volume.value = clamped
        val manager = audioManager
        if (manager != null) {
            val applied = runCatching {
                val maxIndex = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val targetIndex = (clamped * maxIndex).roundToInt().coerceIn(0, maxIndex)
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
            }.isSuccess
            if (!applied) {
                mediaController?.volume = clamped
            }
        } else {
            mediaController?.volume = clamped
        }
    }

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        if (isDisposed) return
        val requestedTrackId = tracks.getOrNull(startIndex.coerceIn(0, tracks.lastIndex.coerceAtLeast(0)))?.id
        val safeTracks = tracks.mapNotNull { track ->
            val safeAudio = UrlSecurityValidator.sanitizeMediaUrl(track.audioUrl) ?: return@mapNotNull null
            if (safeAudio == track.audioUrl) track else track.copy(audioUrl = safeAudio)
        }
        tracksById.clear()
        safeTracks.forEach { tracksById[it.id] = it }

        if (safeTracks.isEmpty()) {
            _currentTrack.value = null
            _progress.value = 0L
            _duration.value = 0L
            val controller = mediaController
            if (controller != null) {
                controller.stop()
                controller.clearMediaItems()
            } else {
                pendingState.queue = emptyList()
                pendingState.playTrack = null
                pendingState.playWhenReady = false
            }
            return
        }

        val safeIndex = requestedTrackId
            ?.let { id -> safeTracks.indexOfFirst { it.id == id }.takeIf { it >= 0 } }
            ?: startIndex.coerceIn(0, safeTracks.lastIndex)
        val selectedTrack = safeTracks[safeIndex]
        _currentTrack.value = selectedTrack
        _duration.value = selectedTrack.durationSec.coerceAtLeast(0) * 1_000L

        val controller = mediaController
        if (controller != null) {
            applyQueue(controller, safeTracks, safeIndex)
        } else {
            pendingState.queue = safeTracks
            pendingState.queueStartIndex = safeIndex
            ensureConnected()
        }
    }

    override fun setRepeatMode(repeatMode: RepeatMode) {
        if (isDisposed) return
        val controller = mediaController
        if (controller != null) {
            applyRepeatMode(controller, repeatMode)
        } else {
            pendingState.repeatMode = repeatMode
        }
    }

    override fun setAutoplayNext(enabled: Boolean) {
        autoplayNextEnabled = enabled
    }

    override fun clearError() {
        _errorMessage.value = null
    }

    override fun dispose() {
        if (isDisposed) return
        isDisposed = true
        isConnecting = false
        unregisterVolumeObserver()
        stopProgressUpdates()
        pendingState.clear()
        tracksById.clear()
        mediaController?.let { controller ->
            if (isListenerAttached) {
                controller.removeListener(playerListener)
                isListenerAttached = false
            }
        }
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        if (ownsScope) {
            scope.cancel()
        }
    }

    private fun applyPlay(controller: MediaController, track: Track) {
        val existingIndex = findMediaItemIndex(controller, track.id)
        if (existingIndex >= 0) {
            controller.seekTo(existingIndex, 0L)
            if (controller.playbackState == Player.STATE_IDLE || controller.playerError != null) {
                controller.prepare()
            }
        } else {
            controller.setMediaItem(track.toMediaItem())
            controller.prepare()
        }
        controller.play()
    }

    private fun applyQueue(controller: MediaController, tracks: List<Track>, safeIndex: Int) {
        if (tracks.isEmpty()) {
            controller.stop()
            controller.clearMediaItems()
            return
        }

        val selectedTrack = tracks[safeIndex]
        val isSameQueue = hasSameQueueOrder(controller, tracks)
        val currentMediaId = controller.currentMediaItem?.mediaId
        if (isSameQueue && currentMediaId == selectedTrack.id && controller.playerError == null) {
            // La cola y la pista activa ya coinciden: evitar setMediaItems/prepare redundantes
            return
        }

        val mediaItems = tracks.map { it.toMediaItem() }
        val isSameTrackActive = currentMediaId == selectedTrack.id
        val currentIdx = controller.currentMediaItemIndex
        if (isSameTrackActive && currentIdx in 0 until controller.mediaItemCount && controller.playerError == null) {
            // Actualización en caliente alrededor de la pista activa: cero cortes ni re-buffering al cambiar shuffle/cola
            if (currentIdx + 1 < controller.mediaItemCount) {
                controller.removeMediaItems(currentIdx + 1, controller.mediaItemCount)
            }
            if (currentIdx > 0) {
                controller.removeMediaItems(0, currentIdx)
            }
            if (safeIndex > 0) {
                controller.addMediaItems(0, mediaItems.subList(0, safeIndex))
            }
            if (safeIndex + 1 < mediaItems.size) {
                controller.addMediaItems(mediaItems.subList(safeIndex + 1, mediaItems.size))
            }
            return
        }

        val preservedPosition = if (isSameTrackActive) {
            controller.currentPosition.coerceAtLeast(0L)
        } else {
            0L
        }
        val wasPlaying = controller.playWhenReady
        controller.setMediaItems(mediaItems, safeIndex, preservedPosition)
        controller.prepare()
        controller.playWhenReady = wasPlaying
    }

    private fun applyRepeatMode(controller: MediaController, repeatMode: RepeatMode) {
        controller.repeatMode = when (repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    private fun clampSeek(controller: MediaController?, positionMs: Long): Long {
        val rawDuration = controller?.duration?.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _duration.value
        return if (rawDuration > 0L) {
            positionMs.coerceIn(0L, rawDuration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
    }

    private fun hasSameQueueOrder(controller: MediaController, tracks: List<Track>): Boolean {
        if (controller.mediaItemCount != tracks.size) return false
        for (i in tracks.indices) {
            if (controller.getMediaItemAt(i).mediaId != tracks[i].id) return false
        }
        return true
    }

    private fun startProgressUpdates() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                syncPositionAndDuration()
                delay(PROGRESS_POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun syncPositionAndDuration() {
        val controller = mediaController ?: return
        _progress.value = controller.currentPosition.coerceAtLeast(0L)
        val rawDuration = controller.duration
        if (rawDuration != C.TIME_UNSET && rawDuration > 0L) {
            _duration.value = rawDuration
        }
    }

    private fun syncFullStateFromController(controller: MediaController) {
        _isPlaying.value = controller.isPlaying
        _isBuffering.value = controller.playbackState == Player.STATE_BUFFERING
        _volume.value = readSystemMediaVolume()
        controller.currentMediaItem?.mediaId?.let { id ->
            tracksById[id]?.let { _currentTrack.value = it }
        }
        syncPositionAndDuration()
        if (controller.isPlaying) {
            startProgressUpdates()
        }
    }

    private fun readSystemMediaVolume(): Float {
        val manager = audioManager ?: return 1f
        return runCatching {
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (max <= 0) {
                1f
            } else {
                val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
                (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
            }
        }.getOrDefault(1f)
    }

    private fun registerVolumeObserver() {
        if (isVolumeReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                volumeReceiver,
                IntentFilter(ACTION_VOLUME_CHANGED),
                ContextCompat.RECEIVER_EXPORTED,
            )
            isVolumeReceiverRegistered = true
        }
    }

    private fun unregisterVolumeObserver() {
        if (!isVolumeReceiverRegistered) return
        runCatching {
            appContext.unregisterReceiver(volumeReceiver)
        }
        isVolumeReceiverRegistered = false
    }

    private fun findMediaItemIndex(controller: MediaController, trackId: String): Int {
        for (index in 0 until controller.mediaItemCount) {
            if (controller.getMediaItemAt(index).mediaId == trackId) {
                return index
            }
        }
        return -1
    }

    private fun mapSafePlaybackError(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        -> "No hay conexión estable para reproducir el audio. Comprueba tu red e inténtalo de nuevo."

        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        -> "El archivo de audio no está disponible temporalmente."

        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        -> "No se pudo decodificar el formato de audio de esta pista."

        else -> "No se pudo reproducir el audio. Inténtalo de nuevo."
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun Track.toMediaItem(): MediaItem {
        val artistText = credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
        val albumText = credits.featuredIn?.takeIf { it.isNotBlank() } ?: style.ifBlank { "ArixuMusic" }
        val safeCover = UrlSecurityValidator.sanitizeMediaUrl(coverUrl)
        val safeAudio = UrlSecurityValidator.sanitizeMediaUrl(audioUrl).orEmpty()
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setDisplayTitle(title)
            .setArtist(artistText)
            .setSubtitle(artistText)
            .setAlbumTitle(albumText)
        if (durationSec > 0) {
            metadataBuilder.setDurationMs(durationSec * 1_000L)
        }
        if (safeCover != null) {
            metadataBuilder.setArtworkUri(Uri.parse(safeCover))
        }

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(safeAudio)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private companion object {
        // Muestreo a 10 Hz (ligero en proceso con Media3) como ancla de baja latencia para interpolación de letras
        const val PROGRESS_POLL_INTERVAL_MS: Long = 100L
        const val ACTION_VOLUME_CHANGED: String = "android.media.VOLUME_CHANGED_ACTION"
    }
}
