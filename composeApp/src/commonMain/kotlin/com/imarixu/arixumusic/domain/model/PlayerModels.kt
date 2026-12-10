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
