@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.imarixu.arixumusic.player

import com.imarixu.arixumusic.core.security.UrlSecurityValidator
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

private fun startBrowserInterval(callback: () -> Unit, intervalMs: Int): Int =
    js("window.setInterval(callback, intervalMs)")

private fun clearBrowserInterval(handle: Int): Unit =
    js("window.clearInterval(handle)")

private fun isBrowserDocumentHidden(): Boolean =
    js("typeof document !== 'undefined' && document.hidden === true")

/**
 * Implementación WebAssembly (`wasmJs`) de [AudioPlayerController] basada en HTML5 Audio
 * ([HTMLAudioElement]), endurecida frente a cambios rápidos de pista (`AbortError`),
 * `seekTo` antes de `loadedmetadata`, pestañas en segundo plano (`visibilitychange`)
 * y fugas o registros duplicados de listeners DOM.
 */
class WebAudioPlayerController : AudioPlayerController {

    private val audio: HTMLAudioElement = (document.createElement("audio") as HTMLAudioElement).apply {
        preload = "metadata"
        setAttribute("playsinline", "true")
        setAttribute("webkit-playsinline", "true")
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

    private val _volume = MutableStateFlow(
        if (audio.muted) 0f else audio.volume.toFloat().coerceIn(0f, 1f),
    )
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    override val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _playbackCompleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val playbackCompleted: SharedFlow<Unit> = _playbackCompleted.asSharedFlow()

    private var loadedAudioUrl: String? = null
    private var pendingSeekMs: Long? = null
    private var playbackRequestId: Long = 0L
    private var listenersAttached: Boolean = false
    private var progressTimerId: Int? = null
    private var isDisposed: Boolean = false

    private val onLoadStart: (Event) -> Unit = {
        if (!isDisposed) {
            _isBuffering.value = true
        }
    }

    private val onWaiting: (Event) -> Unit = {
        if (!isDisposed) {
            _isBuffering.value = true
            stopProgressTimer()
            syncCurrentTimeFromAudio()
        }
    }

    private val onMetadataOrDurationChange: (Event) -> Unit = {
        if (!isDisposed) {
            syncDurationFromAudio()
            applyPendingSeekIfReady()
            syncCurrentTimeFromAudio()
        }
    }

    private val onCanPlay: (Event) -> Unit = {
        if (!isDisposed) {
            _isBuffering.value = false
            _errorMessage.value = null
            applyPendingSeekIfReady()
            syncCurrentTimeFromAudio()
        }
    }

    private val onPlaying: (Event) -> Unit = {
        if (!isDisposed) {
            _isBuffering.value = false
            _isPlaying.value = true
            _errorMessage.value = null
            syncCurrentTimeFromAudio()
            startProgressTimer()
        }
    }

    private val onPlay: (Event) -> Unit = {
        if (!isDisposed) {
            _isPlaying.value = true
            _isBuffering.value = audio.readyState.toInt() < READY_STATE_HAVE_FUTURE_DATA
            syncCurrentTimeFromAudio()
        }
    }

    private val onPause: (Event) -> Unit = {
        if (!isDisposed) {
            _isPlaying.value = false
            stopProgressTimer()
            syncCurrentTimeFromAudio()
        }
    }

    private val onSeeking: (Event) -> Unit = {
        if (!isDisposed) {
            if (audio.readyState.toInt() < READY_STATE_HAVE_FUTURE_DATA) {
                _isBuffering.value = true
            }
            syncCurrentTimeFromAudio()
        }
    }

    private val onSeeked: (Event) -> Unit = {
        if (!isDisposed) {
            _isBuffering.value = false
            syncCurrentTimeFromAudio()
            if (!audio.paused && !audio.ended) {
                startProgressTimer()
            }
        }
    }

    private val onTimeUpdate: (Event) -> Unit = {
        if (!isDisposed) {
            syncCurrentTimeFromAudio()
        }
    }

    private val onEnded: (Event) -> Unit = {
        if (!isDisposed) {
            _isPlaying.value = false
            _isBuffering.value = false
            stopProgressTimer()
            val totalDuration = _duration.value
            if (totalDuration > 0L) {
                _progress.value = totalDuration
            }
            _playbackCompleted.tryEmit(Unit)
        }
    }

    private val onError: (Event) -> Unit = {
        if (!isDisposed && loadedAudioUrl != null) {
            _isPlaying.value = false
            _isBuffering.value = false
            stopProgressTimer()
            _errorMessage.value = mapMediaErrorMessage(audio.error?.code?.toInt())
        }
    }

    private val onVolumeChange: (Event) -> Unit = {
        if (!isDisposed) {
            val nextVol = if (audio.muted) 0f else audio.volume.toFloat().coerceIn(0f, 1f)
            _volume.value = nextVol
        }
    }

    private val onVisibilityChange: (Event) -> Unit = {
        if (!isDisposed) {
            // Al volver de una pestaña en segundo plano, re-sincronizamos progreso y estado real
            syncDurationFromAudio()
            syncCurrentTimeFromAudio()
            val actuallyPlaying = !audio.paused && !audio.ended
            _isPlaying.value = actuallyPlaying
            if (isBrowserDocumentHidden() || !actuallyPlaying) {
                stopProgressTimer()
            } else {
                startProgressTimer()
            }
        }
    }

    init {
        attachListeners()
    }

    private fun attachListeners() {
        if (listenersAttached) return
        audio.addEventListener("loadstart", onLoadStart)
        audio.addEventListener("waiting", onWaiting)
        audio.addEventListener("loadedmetadata", onMetadataOrDurationChange)
        audio.addEventListener("durationchange", onMetadataOrDurationChange)
        audio.addEventListener("canplay", onCanPlay)
        audio.addEventListener("playing", onPlaying)
        audio.addEventListener("play", onPlay)
        audio.addEventListener("pause", onPause)
        audio.addEventListener("seeking", onSeeking)
        audio.addEventListener("seeked", onSeeked)
        audio.addEventListener("timeupdate", onTimeUpdate)
        audio.addEventListener("ended", onEnded)
        audio.addEventListener("error", onError)
        audio.addEventListener("volumechange", onVolumeChange)
        document.addEventListener("visibilitychange", onVisibilityChange)
        listenersAttached = true
    }

    private fun detachListeners() {
        if (!listenersAttached) return
        audio.removeEventListener("loadstart", onLoadStart)
        audio.removeEventListener("waiting", onWaiting)
        audio.removeEventListener("loadedmetadata", onMetadataOrDurationChange)
        audio.removeEventListener("durationchange", onMetadataOrDurationChange)
        audio.removeEventListener("canplay", onCanPlay)
        audio.removeEventListener("playing", onPlaying)
        audio.removeEventListener("play", onPlay)
        audio.removeEventListener("pause", onPause)
        audio.removeEventListener("seeking", onSeeking)
        audio.removeEventListener("seeked", onSeeked)
        audio.removeEventListener("timeupdate", onTimeUpdate)
        audio.removeEventListener("ended", onEnded)
        audio.removeEventListener("error", onError)
        audio.removeEventListener("volumechange", onVolumeChange)
        document.removeEventListener("visibilitychange", onVisibilityChange)
        listenersAttached = false
    }

    override fun play(track: Track) {
        if (isDisposed) return
        val safeAudioUrl = UrlSecurityValidator.sanitizeMediaUrl(track.audioUrl)
        if (safeAudioUrl == null) {
            _errorMessage.value = "La dirección de audio de esta pista no es segura y fue bloqueada."
            return
        }
        val safeTrack = if (safeAudioUrl == track.audioUrl) track else track.copy(audioUrl = safeAudioUrl)
        val requestId = ++playbackRequestId
        val isDifferentSource = loadedAudioUrl != safeTrack.audioUrl || _currentTrack.value?.id != safeTrack.id
        _currentTrack.value = safeTrack
        _errorMessage.value = null
        pendingSeekMs = null

        if (isDifferentSource) {
            stopProgressTimer()
            audio.pause()
            loadedAudioUrl = safeTrack.audioUrl
            _progress.value = 0L
            _duration.value = safeTrack.durationSec * 1_000L
            _isBuffering.value = true
            audio.src = safeTrack.audioUrl
            audio.load()
        } else {
            if (audio.readyState.toInt() >= READY_STATE_HAVE_METADATA) {
                runCatching { audio.currentTime = 0.0 }
            }
            _progress.value = 0L
        }

        triggerPlay(requestId)
    }

    override fun pause() {
        if (isDisposed) return
        playbackRequestId++
        stopProgressTimer()
        audio.pause()
        syncCurrentTimeFromAudio()
        _isPlaying.value = false
        _isBuffering.value = false
    }

    override fun resume() {
        if (isDisposed) return
        if (loadedAudioUrl.isNullOrBlank()) {
            _currentTrack.value?.let { play(it) }
            return
        }
        val requestId = ++playbackRequestId
        _errorMessage.value = null
        triggerPlay(requestId)
    }

    override fun seekTo(positionMs: Long) {
        if (isDisposed) return
        val maxDuration = _duration.value
        val clampedMs = if (maxDuration > 0L) {
            positionMs.coerceIn(0L, maxDuration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        _progress.value = clampedMs

        if (audio.readyState.toInt() >= READY_STATE_HAVE_METADATA) {
            pendingSeekMs = null
            runCatching { audio.currentTime = clampedMs / 1_000.0 }
        } else {
            pendingSeekMs = clampedMs
        }
    }

    override fun setVolume(volume: Float) {
        if (isDisposed) return
        val clamped = volume.coerceIn(0f, 1f)
        _volume.value = clamped
        runCatching {
            audio.volume = clamped.toDouble()
            audio.muted = clamped <= 0.001f
        }
    }

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        if (isDisposed) return
        if (tracks.isEmpty()) {
            playbackRequestId++
            pendingSeekMs = null
            loadedAudioUrl = null
            stopProgressTimer()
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
        val safeAudioUrl = UrlSecurityValidator.sanitizeMediaUrl(selected.audioUrl)
        if (safeAudioUrl == null) {
            _errorMessage.value = "La dirección de audio de esta pista no es segura y fue bloqueada."
            return
        }
        val safeSelected = if (safeAudioUrl == selected.audioUrl) selected else selected.copy(audioUrl = safeAudioUrl)
        if (_currentTrack.value?.id != safeSelected.id || loadedAudioUrl != safeSelected.audioUrl) {
            playbackRequestId++
            pendingSeekMs = null
            stopProgressTimer()
            audio.pause()
            loadedAudioUrl = safeSelected.audioUrl
            _currentTrack.value = safeSelected
            _progress.value = 0L
            _duration.value = safeSelected.durationSec * 1_000L
            audio.src = safeSelected.audioUrl
            audio.load()
        }
    }

    override fun clearError() {
        _errorMessage.value = null
    }

    override fun dispose() {
        if (isDisposed) return
        isDisposed = true
        playbackRequestId++
        pendingSeekMs = null
        loadedAudioUrl = null
        stopProgressTimer()
        detachListeners()
        audio.pause()
        audio.removeAttribute("src")
        audio.load()
        _isPlaying.value = false
        _isBuffering.value = false
    }

    private fun startProgressTimer() {
        if (isDisposed || progressTimerId != null || isBrowserDocumentHidden()) return
        progressTimerId = startBrowserInterval(
            callback = {
                if (isDisposed || audio.paused || audio.ended) {
                    stopProgressTimer()
                } else {
                    syncCurrentTimeFromAudio()
                }
            },
            intervalMs = PROGRESS_SYNC_INTERVAL_MS,
        )
    }

    private fun stopProgressTimer() {
        val id = progressTimerId ?: return
        progressTimerId = null
        clearBrowserInterval(id)
    }

    private fun syncDurationFromAudio() {
        val rawSeconds = audio.duration
        if (rawSeconds.isFinite() && rawSeconds > 0.0) {
            _duration.value = (rawSeconds * 1_000.0).toLong()
        }
    }

    private fun syncCurrentTimeFromAudio() {
        val currentSeconds = audio.currentTime
        if (currentSeconds.isFinite() && currentSeconds >= 0.0) {
            _progress.value = (currentSeconds * 1_000.0).toLong()
        }
    }

    private fun applyPendingSeekIfReady() {
        val targetMs = pendingSeekMs ?: return
        if (audio.readyState.toInt() >= READY_STATE_HAVE_METADATA) {
            pendingSeekMs = null
            runCatching { audio.currentTime = targetMs / 1_000.0 }
            syncCurrentTimeFromAudio()
        }
    }

    @OptIn(ExperimentalWasmJsInterop::class)
    private fun triggerPlay(requestId: Long) {
        audio.play().catch {
            // Ignora rechazos obsoletos (`AbortError`) provocados por cambios rápidos de canción o dispose
            if (!isDisposed && requestId == playbackRequestId) {
                _isPlaying.value = false
                _isBuffering.value = false
                if (audio.error == null && _errorMessage.value == null) {
                    _errorMessage.value =
                        "El navegador bloqueó o interrumpió la reproducción de audio. Pulsa reproducir de nuevo."
                }
            }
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

    private companion object {
        const val READY_STATE_HAVE_METADATA: Int = 1
        const val READY_STATE_HAVE_FUTURE_DATA: Int = 3
        // Supera la cadencia gruesa de `timeupdate` (~250-350 ms) con muestreo de 100 ms solo mientras suena
        const val PROGRESS_SYNC_INTERVAL_MS: Int = 100
    }
}
