package com.imarixu.arixumusic.domain.player

import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato multiplataforma para controlar el motor de reproducción de audio.
 *
 * Implementado por Media3/ExoPlayer en Android (`androidMain`) y por HTML5 Audio
 * (`HTMLAudioElement`) en Web (`wasmJsMain` / `jsMain`).
 */
interface AudioPlayerController {
    /** Pista actualmente cargada en el reproductor, o `null` si no hay sesión activa. */
    val currentTrack: StateFlow<Track?>

    /** Indica si la reproducción está activa en este instante. */
    val isPlaying: StateFlow<Boolean>

    /** Indica si el motor de audio está cargando o haciendo buffering. */
    val isBuffering: StateFlow<Boolean>

    /** Posición actual de reproducción en milisegundos. */
    val progress: StateFlow<Long>

    /** Duración total de la pista actual en milisegundos. */
    val duration: StateFlow<Long>

    /** Volumen de reproducción normalizado en `[0f, 1f]` sincronizado con la plataforma. */
    val volume: StateFlow<Float>
        get() = DefaultVolumeFlow

    /** Último mensaje de error de reproducción, o `null` si no hay error activo. */
    val errorMessage: StateFlow<String?>

    /** Evento emitido cada vez que la pista actual finaliza de forma natural. */
    val playbackCompleted: SharedFlow<Unit>

    /** Carga e inicia la reproducción de la pista indicada. */
    fun play(track: Track)

    /** Pausa la reproducción manteniendo la posición actual. */
    fun pause()

    /** Reanuda la reproducción desde la última posición pausada. */
    fun resume()

    /** Mueve la posición de reproducción al instante indicado en milisegundos. */
    fun seekTo(positionMs: Long)

    /** Ajusta el volumen de salida en `[0f, 1f]` sin interrumpir la reproducción. */
    fun setVolume(volume: Float) {}

    /** Establece la cola activa de pistas y el índice inicial opcional. */
    fun setQueue(tracks: List<Track>, startIndex: Int = 0)

    /** Sincroniza el modo de repetición con el motor de plataforma si lo soporta. */
    fun setRepeatMode(repeatMode: RepeatMode) {}

    /** Sincroniza la reproducción continua automática al finalizar una pista (si el motor gestiona colas). */
    fun setAutoplayNext(enabled: Boolean) {}

    /** Limpia el estado de error actual del controlador. */
    fun clearError() {}

    /** Libera los recursos de audio subyacentes al finalizar el ciclo de vida. */
    fun dispose()

    companion object {
        private val DefaultVolumeFlow: StateFlow<Float> = MutableStateFlow(1f)
    }
}
