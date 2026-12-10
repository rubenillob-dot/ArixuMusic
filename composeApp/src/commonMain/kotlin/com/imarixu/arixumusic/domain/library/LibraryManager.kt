package com.imarixu.arixumusic.domain.library

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Estado inmutable de la biblioteca personal del usuario (temazos favoritos y listas guardadas).
 */
@Immutable
data class LibraryState(
    val favoriteTrackIds: Set<String> = emptySet(),
    val savedPlaylistIds: Set<String> = emptySet(),
)

/**
 * Gestor reactivo en memoria para la pestaña Biblioteca.
 * En fases posteriores puede respaldarse en almacenamiento persistente local/remoto
 * sin alterar la interfaz consumida por la UI.
 */
class LibraryManager(
    initialFavoriteTrackIds: Set<String> = DEFAULT_FAVORITE_TRACK_IDS,
    initialSavedPlaylistIds: Set<String> = DEFAULT_SAVED_PLAYLIST_IDS,
) {
    private val _state = MutableStateFlow(
        LibraryState(
            favoriteTrackIds = initialFavoriteTrackIds,
            savedPlaylistIds = initialSavedPlaylistIds,
        ),
    )
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    fun toggleFavoriteTrack(trackId: String) {
        _state.update { current ->
            val updated = if (trackId in current.favoriteTrackIds) {
                current.favoriteTrackIds - trackId
            } else {
                current.favoriteTrackIds + trackId
            }
            current.copy(favoriteTrackIds = updated)
        }
    }

    fun toggleSavedPlaylist(playlistId: String) {
        _state.update { current ->
            val updated = if (playlistId in current.savedPlaylistIds) {
                current.savedPlaylistIds - playlistId
            } else {
                current.savedPlaylistIds + playlistId
            }
            current.copy(savedPlaylistIds = updated)
        }
    }

    fun isFavoriteTrack(trackId: String): Boolean =
        trackId in _state.value.favoriteTrackIds

    fun isSavedPlaylist(playlistId: String): Boolean =
        playlistId in _state.value.savedPlaylistIds

    companion object {
        val DEFAULT_FAVORITE_TRACK_IDS: Set<String> = setOf(
            "trk-chat-en-llamas",
            "trk-pixel-y-neon",
        )
        val DEFAULT_SAVED_PLAYLIST_IDS: Set<String> = setOf(
            "pl-esenciales-imarixu",
        )
    }
}
