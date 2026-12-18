package com.imarixu.arixumusic.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * Modo de repetición de la cola de reproducción.
 */
@Serializable
enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

/**
 * Estado inmutable del modo aleatorio junto al orden barajado de IDs de pistas.
 */
@Immutable
@Serializable
data class ShuffleState(
    val isEnabled: Boolean = false,
    val shuffledTrackIds: List<String> = emptyList(),
) {
    companion object {
        val Disabled = ShuffleState(isEnabled = false, shuffledTrackIds = emptyList())
    }
}

/**
 * Instantánea inmutable del estado completo del reproductor de audio.
 */
@Immutable
@Serializable
data class PlayerState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val progressMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleState: ShuffleState = ShuffleState.Disabled,
    val errorMessage: String? = null,
) {
    val hasActiveTrack: Boolean
        get() = currentTrack != null

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Proyección inmutable de baja frecuencia del reproductor.
 * No incluye `progressMs`, evitando recomposiciones de pantallas completas durante los ticks de tiempo.
 */
@Immutable
data class PlaybackMetaState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val errorMessage: String? = null,
) {
    val hasActiveTrack: Boolean
        get() = currentTrack != null
}

/**
 * Proyección inmutable de alta frecuencia reservada únicamente para los composables hoja
 * que dibujan la barra de progreso, contadores de tiempo y sincronización de letras.
 *
 * Incluye la marca monotónica de muestreo ([updatedAtMonotonicMs]) y el estado de reproducción/buffering
 * para permitir interpolación suave entre ticks del reproductor sin recomponer las pantallas padre.
 */
@Immutable
data class PlaybackProgressState(
    val progressMs: Long = 0L,
    val durationMs: Long = 0L,
    val trackId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val updatedAtMonotonicMs: Long = 0L,
    val seekGeneration: Long = 0L,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

fun PlayerState.toMetaState(): PlaybackMetaState = PlaybackMetaState(
    currentTrack = currentTrack,
    queue = queue,
    currentIndex = currentIndex,
    isPlaying = isPlaying,
    isBuffering = isBuffering,
    repeatMode = repeatMode,
    shuffleEnabled = shuffleState.isEnabled,
    errorMessage = errorMessage,
)

fun PlayerState.toProgressState(
    updatedAtMonotonicMs: Long = 0L,
    seekGeneration: Long = 0L,
): PlaybackProgressState = PlaybackProgressState(
    progressMs = progressMs,
    durationMs = durationMs,
    trackId = currentTrack?.id,
    isPlaying = isPlaying,
    isBuffering = isBuffering,
    updatedAtMonotonicMs = updatedAtMonotonicMs,
    seekGeneration = seekGeneration,
)
