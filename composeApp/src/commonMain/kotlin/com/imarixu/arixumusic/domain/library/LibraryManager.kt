package com.imarixu.arixumusic.domain.library

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.core.AppIoDispatcher
import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.local.PersistedLibrarySnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    private val persistenceMutex = Mutex()
    private var isHydrated: Boolean = false
    private var hasLocalMutation: Boolean = false
    private var pendingPrivacyFlushAfterHydrate: Boolean = false
    private var persistFavoritesEnabled: Boolean = true
    private var saveRecentHistoryEnabled: Boolean = true

    init {
        val persisted = if (autoHydrateSync) {
            isHydrated = true
            localPreferences?.loadSnapshot()
        } else {
            null
        }
        val suppressedDefaults = if (autoHydrateSync && persisted == null) {
            localPreferences?.isDefaultsSuppressed() == true
        } else {
            false
        }
        val initialState = when {
            persisted != null -> persisted.toLibraryState()
            suppressedDefaults -> LibraryState()
            else -> LibraryState(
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
     * el primer renderizado de la app. Es idempotente y respeta mutaciones locales previas.
     */
    suspend fun hydrate() {
        if (isHydrated || localPreferences == null) return
        val (persisted, defaultsSuppressed) = persistenceMutex.withLock {
            withContext(ioDispatcher) {
                val snap = localPreferences.loadSnapshot()
                // Solo consultar la marca de defaults suprimidos si no existe snapshot (ahorra lecturas de disco)
                val suppressed = if (snap == null) localPreferences.isDefaultsSuppressed() else false
                snap to suppressed
            }
        }
        isHydrated = true
        if (!hasLocalMutation) {
            when {
                persisted != null -> {
                    _state.value = persisted.toLibraryState()
                }
                defaultsSuppressed -> {
                    _state.value = LibraryState()
                }
            }
        }
        if (pendingPrivacyFlushAfterHydrate) {
            pendingPrivacyFlushAfterHydrate = false
            persistCurrentState(_state.value)
        }
    }

    fun toggleFavoriteTrack(trackId: String) {
        val safeId = InputSanitizer.sanitizeIdentifier(trackId) ?: return
        updateAndPersist { current ->
            val updated = if (safeId in current.favoriteTrackIds) {
                current.favoriteTrackIds - safeId
            } else {
                current.favoriteTrackIds + safeId
            }
            current.copy(favoriteTrackIds = updated)
        }
    }

    fun toggleSavedPlaylist(playlistId: String) {
        val safeId = InputSanitizer.sanitizeIdentifier(playlistId) ?: return
        updateAndPersist { current ->
            val updated = if (safeId in current.savedPlaylistIds) {
                current.savedPlaylistIds - safeId
            } else {
                current.savedPlaylistIds + safeId
            }
            current.copy(savedPlaylistIds = updated)
        }
    }

    fun configurePrivacy(
        saveRecentHistory: Boolean,
        persistFavoritesLocally: Boolean,
    ) {
        val disabledRecentPersistence = saveRecentHistoryEnabled && !saveRecentHistory
        val disabledFavoritesPersistence = persistFavoritesEnabled && !persistFavoritesLocally
        saveRecentHistoryEnabled = saveRecentHistory
        persistFavoritesEnabled = persistFavoritesLocally
        if (disabledRecentPersistence || disabledFavoritesPersistence) {
            // Purga en disco la categoría desactivada, sin sobrescribir con defaults antes de completar hydrate()
            if (isHydrated || localPreferences == null) {
                persistCurrentState(_state.value)
            } else {
                pendingPrivacyFlushAfterHydrate = true
            }
        }
    }

    /**
     * Registra una pista reproducida en el historial reciente (más reciente primero, sin duplicados).
     * Respeta el ajuste de privacidad [saveRecentHistoryEnabled] y evita escrituras redundantes.
     */
    fun recordPlayedTrack(trackId: String) {
        val safeId = InputSanitizer.sanitizeIdentifier(trackId) ?: return
        if (!saveRecentHistoryEnabled) return
        if (_state.value.recentTrackIds.firstOrNull() == safeId) return
        updateAndPersist { current ->
            val updatedRecent = buildList {
                add(safeId)
                addAll(current.recentTrackIds.filter { it != safeId })
            }.take(MAX_RECENT_TRACKS)
            current.copy(recentTrackIds = updatedRecent)
        }
    }

    /**
     * Registra una playlist visitada/reproducida recientemente (más reciente primero, sin duplicados).
     */
    fun recordVisitedPlaylist(playlistId: String) {
        val safeId = InputSanitizer.sanitizeIdentifier(playlistId) ?: return
        if (!saveRecentHistoryEnabled) return
        if (_state.value.recentPlaylistIds.firstOrNull() == safeId) return
        updateAndPersist { current ->
            val updatedPlaylists = buildList {
                add(safeId)
                addAll(current.recentPlaylistIds.filter { it != safeId })
            }.take(MAX_RECENT_PLAYLISTS)
            current.copy(recentPlaylistIds = updatedPlaylists)
        }
    }

    /** Limpia el historial reciente de pistas y playlists manteniendo favoritos y listas guardadas. */
    fun clearRecentHistory() {
        val current = _state.value
        if (current.recentTrackIds.isEmpty() && current.recentPlaylistIds.isEmpty()) {
            // Aun estando vacío en memoria, asegura sincronización con disco para no dejar residuos
            persistCurrentState(current)
            return
        }
        updateAndPersist { state ->
            state.copy(
                recentTrackIds = emptyList(),
                recentPlaylistIds = emptyList(),
            )
        }
    }

    /** Elimina todos los datos locales del usuario (favoritos, listas guardadas y recientes). */
    fun clearAllLocalData() {
        hasLocalMutation = true
        pendingPrivacyFlushAfterHydrate = false
        _state.value = LibraryState()
        val prefs = localPreferences ?: return
        val scope = persistenceScope
        if (scope != null) {
            scope.launch(ioDispatcher) {
                persistenceMutex.withLock { prefs.clear() }
            }
        } else {
            prefs.clear()
        }
    }

    fun isFavoriteTrack(trackId: String): Boolean =
        trackId in _state.value.favoriteTrackIds

    fun isSavedPlaylist(playlistId: String): Boolean =
        playlistId in _state.value.savedPlaylistIds

    private fun updateAndPersist(transform: (LibraryState) -> LibraryState) {
        hasLocalMutation = true
        var nextState: LibraryState? = null
        _state.update { current ->
            transform(current).also { nextState = it }
        }
        val snapshotToSave = nextState ?: return
        persistCurrentState(snapshotToSave)
    }

    private fun persistCurrentState(snapshotToSave: LibraryState) {
        val prefs = localPreferences ?: return
        val payload = PersistedLibrarySnapshot(
            favoriteTrackIds = if (persistFavoritesEnabled) snapshotToSave.favoriteTrackIds.toList() else emptyList(),
            savedPlaylistIds = if (persistFavoritesEnabled) snapshotToSave.savedPlaylistIds.toList() else emptyList(),
            recentTrackIds = if (saveRecentHistoryEnabled) snapshotToSave.recentTrackIds else emptyList(),
            recentPlaylistIds = if (saveRecentHistoryEnabled) snapshotToSave.recentPlaylistIds else emptyList(),
        )
        val shouldSuppressDefaults = payload.favoriteTrackIds.isEmpty() &&
            payload.savedPlaylistIds.isEmpty() &&
            payload.recentTrackIds.isEmpty() &&
            payload.recentPlaylistIds.isEmpty()
        val scope = persistenceScope
        if (scope != null) {
            scope.launch(ioDispatcher) {
                persistenceMutex.withLock {
                    prefs.saveSnapshot(payload)
                    if (shouldSuppressDefaults) {
                        prefs.markDefaultsSuppressed()
                    }
                }
            }
        } else {
            prefs.saveSnapshot(payload)
            if (shouldSuppressDefaults) {
                prefs.markDefaultsSuppressed()
            }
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
