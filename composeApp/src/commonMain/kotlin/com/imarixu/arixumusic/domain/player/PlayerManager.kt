package com.imarixu.arixumusic.domain.player

import com.imarixu.arixumusic.core.monotonicTimeMs
import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.PlayerState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.ShuffleState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.model.toMetaState
import com.imarixu.arixumusic.domain.model.toProgressState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Gestor global y reactivo del estado del reproductor de ArixuMusic.
 *
 * Mantiene desacoplada de la UI toda la lógica de dominio de la reproducción:
 * cola, pista actual, navegación siguiente/anterior, modo aleatorio determinista,
 * modos de repetición, progreso y manejo de errores.
 */
class PlayerManager(
    private val controller: AudioPlayerController,
    private val scope: CoroutineScope,
    private val random: Random = Random.Default,
    private val restartTrackThresholdMs: Long = DEFAULT_RESTART_THRESHOLD_MS,
    private val monotonicClockMs: () -> Long = ::monotonicTimeMs,
) {
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _metaState = MutableStateFlow(PlaybackMetaState())
    val metaState: StateFlow<PlaybackMetaState> = _metaState.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgressState())
    val progressState: StateFlow<PlaybackProgressState> = _progressState.asStateFlow()

    /** Volumen reactivo aislado en su propio flujo para evitar recomponer el reproductor al arrastrar. */
    val volumeState: StateFlow<Float>
        get() = controller.volume

    private val collectorJobs = mutableListOf<Job>()
    private var autoplayNextEnabled: Boolean = true
    private var seekGeneration: Long = 0L

    init {
        observeController()
    }

    private fun updatePlayerState(
        bumpSeekGeneration: Boolean = false,
        transform: (PlayerState) -> PlayerState,
    ): PlayerState {
        var latest = _state.value
        _state.update { current ->
            val updated = transform(current)
            latest = updated
            updated
        }
        // Proyecta el estado más reciente de _state para evitar desfasajes en actualizaciones concurrentes
        val snapshot = _state.value
        _metaState.value = snapshot.toMetaState()

        val previousProgress = _progressState.value
        val trackChanged = previousProgress.trackId != snapshot.currentTrack?.id
        val progressChanged = previousProgress.progressMs != snapshot.progressMs ||
            previousProgress.durationMs != snapshot.durationMs ||
            previousProgress.isPlaying != snapshot.isPlaying ||
            previousProgress.isBuffering != snapshot.isBuffering ||
            trackChanged

        if (bumpSeekGeneration || trackChanged) {
            seekGeneration++
        }

        if (progressChanged || bumpSeekGeneration) {
            _progressState.value = snapshot.toProgressState(
                updatedAtMonotonicMs = monotonicClockMs(),
                seekGeneration = seekGeneration,
            )
        }
        return latest
    }

    private fun observeController() {
        collectorJobs += scope.launch {
            controller.isPlaying.collect { playing ->
                updatePlayerState { it.copy(isPlaying = playing) }
            }
        }
        collectorJobs += scope.launch {
            controller.isBuffering.collect { buffering ->
                updatePlayerState { it.copy(isBuffering = buffering) }
            }
        }
        collectorJobs += scope.launch {
            controller.progress.collect { positionMs ->
                val safePos = positionMs.coerceAtLeast(0L)
                val prevPos = _state.value.progressMs
                val isExternalDiscontinuity =
                    (safePos < prevPos - EXTERNAL_SEEK_BACKWARD_TOLERANCE_MS) ||
                        (safePos - prevPos > EXTERNAL_SEEK_FORWARD_THRESHOLD_MS)
                updatePlayerState(bumpSeekGeneration = isExternalDiscontinuity) {
                    it.copy(progressMs = safePos)
                }
            }
        }
        collectorJobs += scope.launch {
            controller.duration.collect { durationMs ->
                updatePlayerState { current ->
                    val resolvedDuration = when {
                        durationMs > 0L -> durationMs
                        current.currentTrack != null -> current.currentTrack.durationSec.coerceAtLeast(0) * 1_000L
                        else -> 0L
                    }
                    current.copy(durationMs = resolvedDuration)
                }
            }
        }
        collectorJobs += scope.launch {
            controller.errorMessage.collect { error ->
                val safeError = error?.let {
                    InputSanitizer.sanitizeText(it, maxLength = InputSanitizer.MAX_MEDIUM_TEXT_LENGTH).ifBlank { null }
                }
                updatePlayerState { it.copy(errorMessage = safeError) }
            }
        }
        collectorJobs += scope.launch {
            controller.currentTrack.collect { track ->
                if (track != null) {
                    syncExternalTrackSelection(track)
                }
            }
        }
        collectorJobs += scope.launch {
            controller.playbackCompleted.collect {
                if (autoplayNextEnabled || _state.value.repeatMode == RepeatMode.ONE) {
                    next(fromTrackEnd = true)
                } else {
                    controller.pause()
                    updatePlayerState { it.copy(isPlaying = false) }
                }
            }
        }
    }

    /**
     * Reemplaza la cola actual y selecciona la pista en [startIndex].
     * Si [autoPlay] es `true`, comienza la reproducción inmediatamente.
     */
    fun setQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        autoPlay: Boolean = false,
    ) {
        if (tracks.isEmpty()) {
            clearQueue()
            return
        }

        val requestedIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val requestedTrackId = tracks[requestedIndex].id
        // Deduplica por ID para garantizar consistencia en navegación, shuffle y cola nativa
        val deduplicatedTracks = tracks.distinctBy { it.id }
        val safeIndex = deduplicatedTracks.indexOfFirst { it.id == requestedTrackId }.coerceAtLeast(0)
        val selectedTrack = deduplicatedTracks[safeIndex]
        val currentState = _state.value
        val updatedShuffle = if (currentState.shuffleState.isEnabled) {
            buildShuffleState(deduplicatedTracks, anchorTrackId = selectedTrack.id)
        } else {
            ShuffleState.Disabled
        }

        val updatedState = updatePlayerState { state ->
            state.copy(
                currentTrack = selectedTrack,
                queue = deduplicatedTracks,
                currentIndex = safeIndex,
                progressMs = 0L,
                durationMs = selectedTrack.durationSec.coerceAtLeast(0) * 1_000L,
                shuffleState = updatedShuffle,
                errorMessage = null,
            )
        }

        controller.clearError()
        controller.setAutoplayNext(autoplayNextEnabled)
        syncControllerQueue(updatedState)
        controller.setRepeatMode(updatedState.repeatMode)

        if (autoPlay) {
            controller.play(selectedTrack)
        }
    }

    /**
     * Carga una cola de pistas y comienza a reproducir desde [startIndex].
     */
    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        setQueue(tracks = tracks, startIndex = startIndex, autoPlay = true)
    }

    /**
     * Reproduce [track]. Si ya forma parte de la cola activa, salta a ella conservando la cola;
     * de lo contrario, inicia una cola individual con dicha pista.
     */
    fun playTrack(track: Track) {
        val currentState = _state.value
        val existingIndex = currentState.queue.indexOfFirst { it.id == track.id }
        if (existingIndex >= 0) {
            selectAndPlayTrack(track = currentState.queue[existingIndex], queueIndex = existingIndex)
        } else {
            setQueue(tracks = listOf(track), startIndex = 0, autoPlay = true)
        }
    }

    /**
     * Reanuda la reproducción de la pista actual o inicia la primera de la cola si no hay activa.
     */
    fun play() {
        val currentState = _state.value
        val activeTrack = currentState.currentTrack
        when {
            activeTrack != null -> {
                clearError()
                controller.resume()
            }
            currentState.queue.isNotEmpty() -> {
                selectAndPlayTrack(track = currentState.queue.first(), queueIndex = 0)
            }
        }
    }

    /** Pausa la reproducción activa. */
    fun pause() {
        controller.pause()
    }

    /** Alterna entre reproducción y pausa. */
    fun togglePlayPause() {
        if (_state.value.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    /**
     * Desplaza la reproducción a [positionMs], acotado de forma segura al rango válido.
     */
    fun seekTo(positionMs: Long) {
        val currentState = _state.value
        if (currentState.currentTrack == null) return

        val clamped = if (currentState.durationMs > 0L) {
            positionMs.coerceIn(0L, currentState.durationMs)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        updatePlayerState(bumpSeekGeneration = true) { it.copy(progressMs = clamped) }
        controller.seekTo(clamped)
    }

    /** Ajusta el volumen de salida en `[0f, 1f]` de forma continua sin interrumpir el audio. */
    fun setVolume(volume: Float) {
        controller.setVolume(volume.coerceIn(0f, 1f))
    }

    /** Incrementa o reduce el volumen actual en [delta] dentro de `[0f, 1f]`. */
    fun adjustVolume(delta: Float) {
        setVolume(controller.volume.value + delta)
    }

    /**
     * Avanza a la siguiente pista respetando el modo aleatorio y el modo de repetición.
     *
     * @param fromTrackEnd `true` cuando la llamada proviene del final natural de una pista
     * (en cuyo caso [RepeatMode.ONE] vuelve a reproducir la pista actual desde 0).
     */
    fun next(fromTrackEnd: Boolean = false) {
        val currentState = _state.value
        if (currentState.queue.isEmpty()) return

        val activeTrack = currentState.currentTrack ?: currentState.queue.first()

        if (fromTrackEnd && currentState.repeatMode == RepeatMode.ONE) {
            replayTrackFromStart(activeTrack)
            return
        }

        val orderedIds = effectiveTrackOrder(currentState)
        if (orderedIds.isEmpty()) return

        val currentOrderPos = orderedIds.indexOf(activeTrack.id).let { idx ->
            if (idx >= 0) idx else 0
        }
        val nextOrderPos = currentOrderPos + 1

        if (nextOrderPos < orderedIds.size) {
            val targetId = orderedIds[nextOrderPos]
            jumpToTrackId(targetId)
            return
        }

        // Estamos en el último elemento del orden efectivo
        when (currentState.repeatMode) {
            RepeatMode.ALL -> {
                jumpToTrackId(orderedIds.first())
            }
            RepeatMode.OFF,
            RepeatMode.ONE,
            -> {
                controller.pause()
                updatePlayerState { it.copy(isPlaying = false) }
            }
        }
    }

    /**
     * Retrocede a la pista anterior o reinicia la actual si ya superó [restartTrackThresholdMs].
     */
    fun previous() {
        val currentState = _state.value
        if (currentState.queue.isEmpty()) return

        val activeTrack = currentState.currentTrack ?: currentState.queue.first()
        if (currentState.progressMs > restartTrackThresholdMs) {
            seekTo(0L)
            return
        }

        val orderedIds = effectiveTrackOrder(currentState)
        if (orderedIds.isEmpty()) return

        val currentOrderPos = orderedIds.indexOf(activeTrack.id).let { idx ->
            if (idx >= 0) idx else 0
        }
        val prevOrderPos = currentOrderPos - 1

        if (prevOrderPos >= 0) {
            jumpToTrackId(orderedIds[prevOrderPos])
            return
        }

        // Estamos en el primer elemento del orden efectivo
        if (currentState.repeatMode == RepeatMode.ALL) {
            jumpToTrackId(orderedIds.last())
        } else {
            seekTo(0L)
        }
    }

    /** Activa o desactiva el modo aleatorio conservando la pista actual en reproducción. */
    fun setShuffle(enabled: Boolean) {
        val currentState = _state.value
        if (currentState.shuffleState.isEnabled == enabled) return

        val updatedShuffle = if (enabled) {
            buildShuffleState(
                tracks = currentState.queue,
                anchorTrackId = currentState.currentTrack?.id,
            )
        } else {
            ShuffleState.Disabled
        }

        val updatedState = updatePlayerState { it.copy(shuffleState = updatedShuffle) }
        syncControllerQueue(updatedState)
    }

    /** Activa o desactiva la reproducción continua al terminar una pista. */
    fun setAutoplayNext(enabled: Boolean) {
        autoplayNextEnabled = enabled
        controller.setAutoplayNext(enabled)
    }

    /** Alterna el modo aleatorio. */
    fun toggleShuffle() {
        setShuffle(!_state.value.shuffleState.isEnabled)
    }

    /** Establece explícitamente el modo de repetición. */
    fun setRepeatMode(mode: RepeatMode) {
        updatePlayerState { it.copy(repeatMode = mode) }
        controller.setRepeatMode(mode)
    }

    /** Rota el modo de repetición siguiendo el ciclo `OFF -> ALL -> ONE -> OFF`. */
    fun cycleRepeatMode() {
        val nextMode = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        setRepeatMode(nextMode)
    }

    /** Añade una pista al final de la cola (evitando duplicados por ID). */
    fun addToQueue(track: Track) {
        val currentState = _state.value
        if (currentState.queue.any { it.id == track.id }) return

        val updatedQueue = currentState.queue + track
        val updatedShuffle = if (currentState.shuffleState.isEnabled) {
            currentState.shuffleState.copy(
                shuffledTrackIds = currentState.shuffleState.shuffledTrackIds + track.id,
            )
        } else {
            ShuffleState.Disabled
        }

        val updatedState = updatePlayerState {
            it.copy(
                queue = updatedQueue,
                shuffleState = updatedShuffle,
            )
        }
        syncControllerQueue(updatedState)
    }

    /** Limpia por completo la cola y detiene la reproducción. */
    fun clearQueue() {
        controller.pause()
        controller.setQueue(emptyList(), 0)
        updatePlayerState {
            PlayerState(
                repeatMode = it.repeatMode,
                shuffleState = if (it.shuffleState.isEnabled) {
                    ShuffleState(isEnabled = true, shuffledTrackIds = emptyList())
                } else {
                    ShuffleState.Disabled
                },
            )
        }
    }

    /** Registra un error de dominio o reproducción visible en [PlayerState.errorMessage]. */
    fun reportError(message: String) {
        val safeMessage = InputSanitizer.sanitizeText(
            raw = message,
            maxLength = InputSanitizer.MAX_MEDIUM_TEXT_LENGTH,
        ).ifBlank { "No se pudo reproducir la pista seleccionada." }
        updatePlayerState { it.copy(errorMessage = safeMessage, isPlaying = false, isBuffering = false) }
    }

    /** Limpia el error actual tanto del estado como del controlador de plataforma. */
    fun clearError() {
        controller.clearError()
        updatePlayerState { it.copy(errorMessage = null) }
    }

    /** Libera los recursos de corrutinas y del motor de audio subyacente. */
    fun dispose() {
        collectorJobs.forEach { it.cancel() }
        collectorJobs.clear()
        controller.dispose()
    }

    private fun jumpToTrackId(trackId: String) {
        val currentState = _state.value
        val queueIndex = currentState.queue.indexOfFirst { it.id == trackId }
        if (queueIndex < 0) return
        selectAndPlayTrack(track = currentState.queue[queueIndex], queueIndex = queueIndex)
    }

    private fun selectAndPlayTrack(track: Track, queueIndex: Int) {
        updatePlayerState {
            it.copy(
                currentTrack = track,
                currentIndex = queueIndex,
                progressMs = 0L,
                durationMs = track.durationSec.coerceAtLeast(0) * 1_000L,
                errorMessage = null,
            )
        }
        controller.clearError()
        controller.play(track)
    }

    private fun replayTrackFromStart(track: Track) {
        updatePlayerState(bumpSeekGeneration = true) {
            it.copy(
                currentTrack = track,
                progressMs = 0L,
                durationMs = track.durationSec.coerceAtLeast(0) * 1_000L,
                errorMessage = null,
            )
        }
        controller.clearError()
        controller.seekTo(0L)
        controller.play(track)
    }

    private fun syncExternalTrackSelection(track: Track) {
        updatePlayerState { current ->
            if (current.currentTrack?.id == track.id) return@updatePlayerState current
            val existingIndex = current.queue.indexOfFirst { it.id == track.id }
            if (existingIndex >= 0) {
                current.copy(
                    currentTrack = current.queue[existingIndex],
                    currentIndex = existingIndex,
                    progressMs = 0L,
                    durationMs = current.queue[existingIndex].durationSec.coerceAtLeast(0) * 1_000L,
                )
            } else {
                current.copy(
                    currentTrack = track,
                    currentIndex = -1,
                    progressMs = 0L,
                    durationMs = track.durationSec.coerceAtLeast(0) * 1_000L,
                )
            }
        }
    }

    private fun buildShuffleState(tracks: List<Track>, anchorTrackId: String?): ShuffleState {
        if (tracks.isEmpty()) {
            return ShuffleState(isEnabled = true, shuffledTrackIds = emptyList())
        }
        val remainingIds = tracks
            .asSequence()
            .map { it.id }
            .filter { it != anchorTrackId }
            .toMutableList()
        remainingIds.shuffle(random)

        val ordered = buildList {
            if (anchorTrackId != null && tracks.any { it.id == anchorTrackId }) {
                add(anchorTrackId)
            }
            addAll(remainingIds)
        }
        return ShuffleState(isEnabled = true, shuffledTrackIds = ordered)
    }

    private fun effectiveTrackOrder(state: PlayerState): List<String> {
        if (state.queue.isEmpty()) return emptyList()
        val validIds = state.queue.map { it.id }.toSet()
        return if (state.shuffleState.isEnabled) {
            val shuffledValid = state.shuffleState.shuffledTrackIds.filter { it in validIds }
            if (shuffledValid.size == state.queue.size) {
                shuffledValid
            } else {
                state.queue.map { it.id }
            }
        } else {
            state.queue.map { it.id }
        }
    }

    private fun syncControllerQueue(state: PlayerState) {
        if (state.queue.isEmpty()) {
            controller.setQueue(emptyList(), 0)
            return
        }
        val tracksById = state.queue.associateBy { it.id }
        val orderedTracks = effectiveTrackOrder(state).mapNotNull { tracksById[it] }
        val activeId = state.currentTrack?.id
        val startIndex = orderedTracks.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
        controller.setQueue(orderedTracks, startIndex)
    }

    companion object {
        const val DEFAULT_RESTART_THRESHOLD_MS: Long = 3_000L
        private const val EXTERNAL_SEEK_BACKWARD_TOLERANCE_MS: Long = 250L
        private const val EXTERNAL_SEEK_FORWARD_THRESHOLD_MS: Long = 1_500L
    }
}
