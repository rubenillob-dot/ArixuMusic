package com.imarixu.arixumusic.player

import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.player.AudioPlayerController
import kotlinx.browser.document
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.w3c.dom.HTMLAudioElement
import org.w3c.dom.events.Event

/**
 * Implementación WebAssembly (`wasmJs`) de [AudioPlayerController] basada en HTML5 Audio
 * ([HTMLAudioElement]), sincronizada con los eventos de carga, progreso, error y fin de pista.
 */
class WebAudioPlayerController : AudioPlayerController {

    private val audio: HTMLAudioElement = (document.createElement("audio") as HTMLAudioElement).apply {
        preload = "metadata"
    }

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

    private var queue: List<Track> = emptyList()
    private var isDisposed = false

    private val onLoadStart: (Event) -> Unit = {
        _isBuffering.value = true
    }

    private val onWaiting: (Event) -> Unit = {
        _isBuffering.value = true
    }

    private val onMetadataOrDurationChange: (Event) -> Unit = {
        val rawSeconds = audio.duration
        if (rawSeconds.isFinite() && rawSeconds > 0.0) {
            _duration.value = (rawSeconds * 1_000.0).toLong()
        }
    }

    private val onCanPlay: (Event) -> Unit = {
        _isBuffering.value = false
        _errorMessage.value = null
    }

    private val onPlaying: (Event) -> Unit = {
        _isBuffering.value = false
        _isPlaying.value = true
        _errorMessage.value = null
    }

    private val onPlay: (Event) -> Unit = {
        _isPlaying.value = true
    }

    private val onPause: (Event) -> Unit = {
        _isPlaying.value = false
    }

    private val onTimeUpdate: (Event) -> Unit = {
        val currentSeconds = audio.currentTime
        if (currentSeconds.isFinite() && currentSeconds >= 0.0) {
            _progress.value = (currentSeconds * 1_000.0).toLong()
        }
    }

    private val onEnded: (Event) -> Unit = {
        _isPlaying.value = false
        _isBuffering.value = false
        val totalDuration = _duration.value
        if (totalDuration > 0L) {
            _progress.value = totalDuration
        }
        _playbackCompleted.tryEmit(Unit)
    }

    private val onError: (Event) -> Unit = {
        _isPlaying.value = false
        _isBuffering.value = false
        _errorMessage.value = mapMediaErrorMessage(audio.error?.code?.toInt())
    }

    init {
        attachListeners()
    }

    private fun attachListeners() {
        audio.addEventListener("loadstart", onLoadStart)
        audio.addEventListener("waiting", onWaiting)
        audio.addEventListener("loadedmetadata", onMetadataOrDurationChange)
        audio.addEventListener("durationchange", onMetadataOrDurationChange)
        audio.addEventListener("canplay", onCanPlay)
        audio.addEventListener("playing", onPlaying)
        audio.addEventListener("play", onPlay)
        audio.addEventListener("pause", onPause)
        audio.addEventListener("timeupdate", onTimeUpdate)
        audio.addEventListener("ended", onEnded)
        audio.addEventListener("error", onError)
    }

    private fun detachListeners() {
        audio.removeEventListener("loadstart", onLoadStart)
        audio.removeEventListener("waiting", onWaiting)
        audio.removeEventListener("loadedmetadata", onMetadataOrDurationChange)
        audio.removeEventListener("durationchange", onMetadataOrDurationChange)
        audio.removeEventListener("canplay", onCanPlay)
        audio.removeEventListener("playing", onPlaying)
        audio.removeEventListener("play", onPlay)
        audio.removeEventListener("pause", onPause)
        audio.removeEventListener("timeupdate", onTimeUpdate)
        audio.removeEventListener("ended", onEnded)
        audio.removeEventListener("error", onError)
    }

    override fun play(track: Track) {
        if (isDisposed) return
        val isDifferentSource = _currentTrack.value?.id != track.id || audio.src != track.audioUrl
        _currentTrack.value = track
        _errorMessage.value = null

        if (isDifferentSource) {
            _progress.value = 0L
            _duration.value = track.durationSec * 1_000L
            _isBuffering.value = true
            audio.src = track.audioUrl
            audio.load()
        } else {
            audio.currentTime = 0.0
            _progress.value = 0L
        }

        triggerPlay()
    }

    override fun pause() {
        if (isDisposed) return
        audio.pause()
        _isPlaying.value = false
    }

    override fun resume() {
        if (isDisposed) return
        if (audio.src.isBlank()) {
            _currentTrack.value?.let { play(it) }
            return
        }
        _errorMessage.value = null
        triggerPlay()
    }

    override fun seekTo(positionMs: Long) {
        if (isDisposed) return
        val clampedMs = positionMs.coerceAtLeast(0L)
        audio.currentTime = clampedMs / 1_000.0
        _progress.value = clampedMs
    }

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        if (isDisposed) return
        queue = tracks
        if (tracks.isEmpty()) {
            audio.pause()
            audio.removeAttribute("src")
            audio.load()
            _currentTrack.value = null
            _isPlaying.value = false
            _isBuffering.value = false
            _progress.value = 0L
            _duration.value = 0L
            return
        }

        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val selected = tracks[safeIndex]
        if (_currentTrack.value?.id != selected.id) {
            _currentTrack.value = selected
            _progress.value = 0L
            _duration.value = selected.durationSec * 1_000L
            audio.src = selected.audioUrl
            audio.load()
        }
    }

    override fun clearError() {
        _errorMessage.value = null
    }

    override fun dispose() {
        if (isDisposed) return
        isDisposed = true
        detachListeners()
        audio.pause()
        audio.removeAttribute("src")
        audio.load()
        queue = emptyList()
        _isPlaying.value = false
        _isBuffering.value = false
    }

    @OptIn(ExperimentalWasmJsInterop::class)
    private fun triggerPlay() {
        audio.play().catch {
            _isPlaying.value = false
            _isBuffering.value = false
            _errorMessage.value =
                "El navegador bloqueó o interrumpió la reproducción de audio. Pulsa reproducir de nuevo."
            null
        }
    }

    private fun mapMediaErrorMessage(errorCode: Int?): String = when (errorCode) {
        1 -> "La reproducción de audio fue cancelada."
        2 -> "Error de red al descargar el audio. Comprueba tu conexión."
        3 -> "No se pudo decodificar el archivo de audio."
        4 -> "El formato o la URL del audio no es compatible con este navegador."
        else -> "Error desconocido al reproducir el audio en el navegador."
    }
}
