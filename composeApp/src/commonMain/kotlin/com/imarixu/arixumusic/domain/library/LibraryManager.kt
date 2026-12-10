package com.imarixu.arixumusic.domain.library

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.local.PersistedLibrarySnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Estado inmutable de la biblioteca personal del usuario:
 * temazos favoritos, listas guardadas e historial de reproducción reciente.
 */
@Immutable
data class LibraryState(
    val favoriteTrackIds: Set<String> = emptySet(),
    val savedPlaylistIds: Set<String> = emptySet(),
    val recentTrackIds: List<String> = emptyList(),
)

/**
 * Gestor reactivo de biblioteca con persistencia local opcional ([LocalUserPreferences]).
 */
class LibraryManager(
    initialFavoriteTrackIds: Set<String> = DEFAULT_FAVORITE_TRACK_IDS,
    initialSavedPlaylistIds: Set<String> = DEFAULT_SAVED_PLAYLIST_IDS,
    initialRecentTrackIds: List<String> = emptyList(),
    private val localPreferences: LocalUserPreferences? = null,
) {
    private val _state: MutableStateFlow<LibraryState>
    val state: StateFlow<LibraryState>

    init {
        val persisted = localPreferences?.loadSnapshot()
        val initialState = if (persisted != null) {
            LibraryState(
                favoriteTrackIds = persisted.favoriteTrackIds.toSet(),
                savedPlaylistIds = persisted.savedPlaylistIds.toSet(),
                recentTrackIds = persisted.recentTrackIds.take(MAX_RECENT_TRACKS),
            )
        } else {
            LibraryState(
                favoriteTrackIds = initialFavoriteTrackIds,
                savedPlaylistIds = initialSavedPlaylistIds,
                recentTrackIds = initialRecentTrackIds.take(MAX_RECENT_TRACKS),
            )
        }
        _state = MutableStateFlow(initialState)
        state = _state.asStateFlow()
    }

    fun toggleFavoriteTrack(trackId: String) {
        updateAndPersist { current ->
            val updated = if (trackId in current.favoriteTrackIds) {
                current.favoriteTrackIds - trackId
            } else {
                current.favoriteTrackIds + trackId
            }
            current.copy(favoriteTrackIds = updated)
        }
    }

    fun toggleSavedPlaylist(playlistId: String) {
        updateAndPersist { current ->
            val updated = if (playlistId in current.savedPlaylistIds) {
                current.savedPlaylistIds - playlistId
            } else {
                current.savedPlaylistIds + playlistId
            }
            current.copy(savedPlaylistIds = updated)
        }
    }

    /**
     * Registra una pista reproducida en el historial reciente (más reciente primero, sin duplicados).
     * Evita escrituras innecesarias en disco/localStorage si ya es la pista más reciente.
     */
    fun recordPlayedTrack(trackId: String) {
        if (trackId.isBlank()) return
        if (_state.value.recentTrackIds.firstOrNull() == trackId) return
        updateAndPersist { current ->
            val updatedRecent = buildList {
                add(trackId)
                addAll(current.recentTrackIds.filter { it != trackId })
            }.take(MAX_RECENT_TRACKS)
            current.copy(recentTrackIds = updatedRecent)
        }
    }

    fun clearRecentHistory() {
        updateAndPersist { current ->
            current.copy(recentTrackIds = emptyList())
        }
    }

    fun isFavoriteTrack(trackId: String): Boolean =
        trackId in _state.value.favoriteTrackIds

    fun isSavedPlaylist(playlistId: String): Boolean =
        playlistId in _state.value.savedPlaylistIds

    private fun updateAndPersist(transform: (LibraryState) -> LibraryState) {
        var nextState: LibraryState? = null
        _state.update { current ->
            transform(current).also { nextState = it }
        }
        val snapshotToSave = nextState ?: return
        localPreferences?.saveSnapshot(
            PersistedLibrarySnapshot(
                favoriteTrackIds = snapshotToSave.favoriteTrackIds.toList(),
                savedPlaylistIds = snapshotToSave.savedPlaylistIds.toList(),
                recentTrackIds = snapshotToSave.recentTrackIds,
            ),
        )
    }

    companion object {
        const val MAX_RECENT_TRACKS: Int = 20

        val DEFAULT_FAVORITE_TRACK_IDS: Set<String> = setOf(
            "trk-chat-en-llamas",
            "trk-pixel-y-neon",
        )
        val DEFAULT_SAVED_PLAYLIST_IDS: Set<String> = setOf(
            "pl-esenciales-imarixu",
        )
    }
}
