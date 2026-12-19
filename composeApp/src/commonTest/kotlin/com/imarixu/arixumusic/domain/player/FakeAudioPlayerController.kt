package com.imarixu.arixumusic.domain.player

import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.Track
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Implementación en memoria de [AudioPlayerController] para pruebas unitarias deterministas
 * en `commonTest` (sin dependencias de Android ni del navegador).
 */
class FakeAudioPlayerController : AudioPlayerController {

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

    private val _volume = MutableStateFlow(1f)
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    override val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _playbackCompleted = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    override val playbackCompleted: SharedFlow<Unit> = _playbackCompleted.asSharedFlow()

    val playedTrackIds = mutableListOf<String>()
    val seekHistory = mutableListOf<Long>()
    var lastQueuedTrackIds: List<String> = emptyList()
        private set
    var lastRepeatMode: RepeatMode = RepeatMode.OFF
        private set
    var isDisposed: Boolean = false
        private set

    override fun play(track: Track) {
        _currentTrack.value = track
        _duration.value = track.durationSec * 1_000L
        _progress.value = 0L
        _errorMessage.value = null
        _isBuffering.value = false
        _isPlaying.value = true
        playedTrackIds += track.id
    }

    override fun pause() {
        _isPlaying.value = false
    }

    override fun resume() {
        if (_currentTrack.value != null) {
            _errorMessage.value = null
            _isPlaying.value = true
        }
    }

    override fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        _progress.value = clamped
        seekHistory += clamped
    }

    override fun setVolume(volume: Float) {
        _volume.value = volume.coerceIn(0f, 1f)
    }

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        lastQueuedTrackIds = tracks.map { it.id }
        if (tracks.isEmpty()) {
            _currentTrack.value = null
            _progress.value = 0L
            _duration.value = 0L
            _isPlaying.value = false
        } else {
            val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
            val selected = tracks[safeIndex]
            _currentTrack.value = selected
            _duration.value = selected.durationSec * 1_000L
        }
    }

    override fun setRepeatMode(repeatMode: RepeatMode) {
        lastRepeatMode = repeatMode
    }

    override fun clearError() {
        _errorMessage.value = null
    }

    override fun dispose() {
        isDisposed = true
        _isPlaying.value = false
    }

    fun emitProgress(positionMs: Long) {
        _progress.value = positionMs
    }

    fun emitBuffering(buffering: Boolean) {
        _isBuffering.value = buffering
    }

    fun emitError(message: String) {
        _isPlaying.value = false
        _isBuffering.value = false
        _errorMessage.value = message
    }

    fun simulateTrackEnded() {
        _isPlaying.value = false
        _progress.value = _duration.value
        _playbackCompleted.tryEmit(Unit)
    }

    fun simulateExternalTrackTransition(track: Track) {
        _currentTrack.value = track
        _duration.value = track.durationSec * 1_000L
        _progress.value = 0L
    }
}
