package com.imarixu.arixumusic.domain.library

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.core.AppIoDispatcher
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.local.PersistedLibrarySnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado inmutable de la biblioteca personal del usuario:
 * temazos favoritos, listas guardadas e historial de reproducción reciente.
 */
@Immutable
data class LibraryState(
    val favoriteTrackIds: Set<String> = emptySet(),
    val savedPlaylistIds: Set<String> = emptySet(),
    val recentTrackIds: List<String> = emptyList(),
    val recentPlaylistIds: List<String> = emptyList(),
)

/**
 * Gestor reactivo de biblioteca con soporte para hidratación y guardado asíncrono
 * fuera del hilo principal (`AppIoDispatcher`), acelerando el arranque en frío.
 */
class LibraryManager(
    initialFavoriteTrackIds: Set<String> = DEFAULT_FAVORITE_TRACK_IDS,
    initialSavedPlaylistIds: Set<String> = DEFAULT_SAVED_PLAYLIST_IDS,
    initialRecentTrackIds: List<String> = emptyList(),
    private val localPreferences: LocalUserPreferences? = null,
    private val persistenceScope: CoroutineScope? = null,
    private val ioDispatcher: CoroutineDispatcher = AppIoDispatcher,
    autoHydrateSync: Boolean = true,
) {
    private val _state: MutableStateFlow<LibraryState>
    val state: StateFlow<LibraryState>
    private var isHydrated: Boolean = false
    private var persistFavoritesEnabled: Boolean = true
    private var saveRecentHistoryEnabled: Boolean = true

    init {
        val persisted = if (autoHydrateSync) {
            isHydrated = true
            localPreferences?.loadSnapshot()
        } else {
            null
        }
        val initialState = if (persisted != null) {
            persisted.toLibraryState()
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

    /**
     * Hidrata los datos persistidos desde disco/localStorage en [ioDispatcher] sin bloquear
     * el primer renderizado de la app. Es idempotente.
     */
    suspend fun hydrate() {
        if (isHydrated || localPreferences == null) return
        isHydrated = true
        val persisted = withContext(ioDispatcher) {
            localPreferences.loadSnapshot()
        } ?: return
        _state.value = persisted.toLibraryState()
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

    fun configurePrivacy(
        saveRecentHistory: Boolean,
        persistFavoritesLocally: Boolean,
    ) {
        saveRecentHistoryEnabled = saveRecentHistory
        persistFavoritesEnabled = persistFavoritesLocally
    }

    /**
     * Registra una pista reproducida en el historial reciente (más reciente primero, sin duplicados).
     * Respeta el ajuste de privacidad [saveRecentHistoryEnabled] y evita escrituras redundantes.
     */
    fun recordPlayedTrack(trackId: String) {
        if (!saveRecentHistoryEnabled || trackId.isBlank()) return
        if (_state.value.recentTrackIds.firstOrNull() == trackId) return
        updateAndPersist { current ->
            val updatedRecent = buildList {
                add(trackId)
                addAll(current.recentTrackIds.filter { it != trackId })
            }.take(MAX_RECENT_TRACKS)
            current.copy(recentTrackIds = updatedRecent)
        }
    }

    /**
     * Registra una playlist visitada/reproducida recientemente (más reciente primero, sin duplicados).
     */
    fun recordVisitedPlaylist(playlistId: String) {
        if (!saveRecentHistoryEnabled || playlistId.isBlank()) return
        if (_state.value.recentPlaylistIds.firstOrNull() == playlistId) return
        updateAndPersist { current ->
            val updatedPlaylists = buildList {
                add(playlistId)
                addAll(current.recentPlaylistIds.filter { it != playlistId })
            }.take(MAX_RECENT_PLAYLISTS)
            current.copy(recentPlaylistIds = updatedPlaylists)
        }
    }

    /** Limpia el historial reciente de pistas y playlists manteniendo favoritos y listas guardadas. */
    fun clearRecentHistory() {
        if (_state.value.recentTrackIds.isEmpty() && _state.value.recentPlaylistIds.isEmpty()) return
        updateAndPersist { current ->
            current.copy(
                recentTrackIds = emptyList(),
                recentPlaylistIds = emptyList(),
            )
        }
    }

    /** Elimina todos los datos locales del usuario (favoritos, listas guardadas y recientes). */
    fun clearAllLocalData() {
        _state.value = LibraryState()
        val prefs = localPreferences ?: return
        val scope = persistenceScope
        if (scope != null) {
            scope.launch(ioDispatcher) { prefs.clear() }
        } else {
            prefs.clear()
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
        val prefs = localPreferences ?: return
        val payload = PersistedLibrarySnapshot(
            favoriteTrackIds = if (persistFavoritesEnabled) snapshotToSave.favoriteTrackIds.toList() else emptyList(),
            savedPlaylistIds = if (persistFavoritesEnabled) snapshotToSave.savedPlaylistIds.toList() else emptyList(),
            recentTrackIds = if (saveRecentHistoryEnabled) snapshotToSave.recentTrackIds else emptyList(),
            recentPlaylistIds = if (saveRecentHistoryEnabled) snapshotToSave.recentPlaylistIds else emptyList(),
        )
        val scope = persistenceScope
        if (scope != null) {
            scope.launch(ioDispatcher) {
                prefs.saveSnapshot(payload)
            }
        } else {
            prefs.saveSnapshot(payload)
        }
    }

    private fun PersistedLibrarySnapshot.toLibraryState(): LibraryState = LibraryState(
        favoriteTrackIds = favoriteTrackIds.toSet(),
        savedPlaylistIds = savedPlaylistIds.toSet(),
        recentTrackIds = recentTrackIds.take(MAX_RECENT_TRACKS),
        recentPlaylistIds = recentPlaylistIds.take(MAX_RECENT_PLAYLISTS),
    )

    companion object {
        const val MAX_RECENT_TRACKS: Int = 20
        const val MAX_RECENT_PLAYLISTS: Int = 10

        val DEFAULT_FAVORITE_TRACK_IDS: Set<String> = setOf(
            "trk-ot-arixu-cortar-papas",
            "trk-ca-aqui-seguimos-ari-rubenillo",
        )
        val DEFAULT_SAVED_PLAYLIST_IDS: Set<String> = setOf(
            "pl-esenciales-imarixu",
        )
    }
}
