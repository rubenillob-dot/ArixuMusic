package com.imarixu.arixumusic.domain.player

import com.imarixu.arixumusic.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato multiplataforma para controlar la reproducción de audio.
 *
 * Las implementaciones específicas de plataforma (Android Media3/ExoPlayer,
 * Web HTMLAudioElement / Media Session API) se proveerán en fases posteriores.
 */
interface AudioPlayerController {
    /** Pista actualmente cargada en el reproductor, o `null` si no hay sesión activa. */
    val currentTrack: StateFlow<Track?>

    /** Indica si la reproducción está activa en este instante. */
    val isPlaying: StateFlow<Boolean>

    /** Posición actual de reproducción en milisegundos. */
    val progress: StateFlow<Long>

    /** Duración total de la pista actual en milisegundos. */
    val duration: StateFlow<Long>

    /** Carga e inicia la reproducción de la pista indicada. */
    fun play(track: Track)

    /** Pausa la reproducción manteniendo la posición actual. */
    fun pause()

    /** Reanuda la reproducción desde la última posición pausada. */
    fun resume()

    /** Mueve la posición de reproducción al instante indicado en milisegundos. */
    fun seekTo(positionMs: Long)

    /** Establece la cola activa de pistas y el índice inicial opcional. */
    fun setQueue(tracks: List<Track>, startIndex: Int = 0)

    /** Libera los recursos de audio subyacentes al finalizar el ciclo de vida. */
    fun dispose()
}
