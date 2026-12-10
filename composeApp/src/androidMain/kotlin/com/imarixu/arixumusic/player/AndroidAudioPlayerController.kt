package com.imarixu.arixumusic.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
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
 */
class AndroidAudioPlayerController(
    context: Context,
    externalScope: CoroutineScope? = null,
) : AudioPlayerController {

    private val appContext = context.applicationContext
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

    private val _errorMessage = MutableStateFlow<String?>(null)
    override val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _playbackCompleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val playbackCompleted: SharedFlow<Unit> = _playbackCompleted.asSharedFlow()

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var progressJob: Job? = null
    private var isDisposed = false

    private val tracksById = linkedMapOf<String, Track>()
    private val pendingActions = mutableListOf<(MediaController) -> Unit>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                startProgressUpdates()
            } else {
                stopProgressUpdates()
                syncPositionAndDuration()
            }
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
                    _duration.value = matchedTrack.durationSec * 1_000L
                }
            }
            syncPositionAndDuration()
        }

        override fun onPlayerError(error: PlaybackException) {
            _isPlaying.value = false
            _isBuffering.value = false
            stopProgressUpdates()
            _errorMessage.value = error.localizedMessage
                ?: "Error al reproducir el audio (${error.errorCodeName})"
        }
    }

    init {
        connectToPlaybackService()
    }

    private fun connectToPlaybackService() {
        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, ArixuPlaybackService::class.java),
        )
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                if (isDisposed) {
                    MediaController.releaseFuture(future)
                    return@addListener
                }
                runCatching { future.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        controller.addListener(playerListener)
                        val queuedActions = pendingActions.toList()
                        pendingActions.clear()
                        queuedActions.forEach { action -> action(controller) }
                        syncFullStateFromController(controller)
                    }
                    .onFailure { throwable ->
                        _errorMessage.value = throwable.localizedMessage
                            ?: "No se pudo conectar con el servicio de reproducción de Android"
                    }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    override fun play(track: Track) {
        if (isDisposed) return
        tracksById[track.id] = track
        _currentTrack.value = track
        _duration.value = track.durationSec * 1_000L
        _errorMessage.value = null

        withController { controller ->
            val existingIndex = findMediaItemIndex(controller, track.id)
            if (existingIndex >= 0) {
                controller.seekTo(existingIndex, 0L)
            } else {
                controller.setMediaItem(track.toMediaItem())
                controller.prepare()
            }
            controller.play()
        }
    }

    override fun pause() {
        if (isDisposed) return
        withController { controller ->
            controller.pause()
        }
    }

    override fun resume() {
        if (isDisposed) return
        _errorMessage.value = null
        withController { controller ->
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            } else if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    override fun seekTo(positionMs: Long) {
        if (isDisposed) return
        val clamped = positionMs.coerceAtLeast(0L)
        _progress.value = clamped
        withController { controller ->
            controller.seekTo(clamped)
        }
    }

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        if (isDisposed) return
        tracksById.clear()
        tracks.forEach { tracksById[it.id] = it }

        if (tracks.isEmpty()) {
            _currentTrack.value = null
            _progress.value = 0L
            _duration.value = 0L
            withController { controller ->
                controller.stop()
                controller.clearMediaItems()
            }
            return
        }

        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val selectedTrack = tracks[safeIndex]
        _currentTrack.value = selectedTrack
        _duration.value = selectedTrack.durationSec * 1_000L

        withController { controller ->
            val mediaItems = tracks.map { it.toMediaItem() }
            val currentMediaId = controller.currentMediaItem?.mediaId
            val isSameTrackActive = currentMediaId == selectedTrack.id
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
    }

    override fun setRepeatMode(repeatMode: RepeatMode) {
        if (isDisposed) return
        val media3Mode = when (repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        withController { controller ->
            controller.repeatMode = media3Mode
        }
    }

    override fun clearError() {
        _errorMessage.value = null
    }

    override fun dispose() {
        if (isDisposed) return
        isDisposed = true
        stopProgressUpdates()
        pendingActions.clear()
        mediaController?.removeListener(playerListener)
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        if (ownsScope) {
            scope.cancel()
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            action(controller)
        } else {
            pendingActions += action
        }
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
        controller.currentMediaItem?.mediaId?.let { id ->
            tracksById[id]?.let { _currentTrack.value = it }
        }
        syncPositionAndDuration()
        if (controller.isPlaying) {
            startProgressUpdates()
        }
    }

    private fun findMediaItemIndex(controller: MediaController, trackId: String): Int {
        for (index in 0 until controller.mediaItemCount) {
            if (controller.getMediaItemAt(index).mediaId == trackId) {
                return index
            }
        }
        return -1
    }

    private fun Track.toMediaItem(): MediaItem {
        val artistText = credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artistText)
            .setAlbumTitle(credits.featuredIn ?: style)
            .setArtworkUri(Uri.parse(coverUrl))
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(audioUrl)
            .setMediaMetadata(metadata)
            .build()
    }

    private companion object {
        const val PROGRESS_POLL_INTERVAL_MS: Long = 250L
    }
}
