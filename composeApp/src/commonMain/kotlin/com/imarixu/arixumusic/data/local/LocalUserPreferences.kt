package com.imarixu.arixumusic.data.local

import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.core.security.InputSanitizer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PersistedLibrarySnapshot(
    val favoriteTrackIds: List<String> = emptyList(),
    val savedPlaylistIds: List<String> = emptyList(),
    val recentTrackIds: List<String> = emptyList(),
    val recentPlaylistIds: List<String> = emptyList(),
)

/**
 * Persistencia local de favoritos (`trackIds`), listas guardadas e historial reciente.
 *
 * Valida y sanea todos los identificadores al leer y guardar, y elimina la entrada
 * si el registro almacenado estuviera corrupto o vacío tras una limpieza de privacidad.
 */
class LocalUserPreferences(
    private val storage: KeyValueStorage,
    private val json: Json = CatalogValidator.SafeLocalJson,
) {
    fun loadSnapshot(): PersistedLibrarySnapshot? {
        val raw = storage.getString(KEY_USER_LIBRARY) ?: return null
        val decoded = runCatching {
            json.decodeFromString(PersistedLibrarySnapshot.serializer(), raw)
        }.getOrNull()
        if (decoded == null) {
            storage.remove(KEY_USER_LIBRARY)
            return null
        }
        return sanitizeSnapshot(decoded)
    }

    fun saveSnapshot(snapshot: PersistedLibrarySnapshot) {
        val safe = sanitizeSnapshot(snapshot)
        if (safe.isEmpty()) {
            storage.remove(KEY_USER_LIBRARY)
            return
        }
        runCatching {
            val encoded = json.encodeToString(PersistedLibrarySnapshot.serializer(), safe)
            storage.putString(KEY_USER_LIBRARY, encoded)
        }
    }

    fun clear() {
        storage.remove(KEY_USER_LIBRARY)
        storage.putString(KEY_DEFAULTS_SUPPRESSED, "1")
    }

    fun isDefaultsSuppressed(): Boolean =
        storage.getString(KEY_DEFAULTS_SUPPRESSED) == "1"

    fun markDefaultsSuppressed() {
        storage.putString(KEY_DEFAULTS_SUPPRESSED, "1")
    }

    private fun sanitizeSnapshot(snapshot: PersistedLibrarySnapshot): PersistedLibrarySnapshot =
        PersistedLibrarySnapshot(
            favoriteTrackIds = snapshot.favoriteTrackIds
                .asSequence()
                .mapNotNull(InputSanitizer::sanitizeIdentifier)
                .distinct()
                .take(MAX_PERSISTED_FAVORITES)
                .toList(),
            savedPlaylistIds = snapshot.savedPlaylistIds
                .asSequence()
                .mapNotNull(InputSanitizer::sanitizeIdentifier)
                .distinct()
                .take(MAX_PERSISTED_PLAYLISTS)
                .toList(),
            recentTrackIds = snapshot.recentTrackIds
                .asSequence()
                .mapNotNull(InputSanitizer::sanitizeIdentifier)
                .distinct()
                .take(MAX_PERSISTED_RECENT_TRACKS)
                .toList(),
            recentPlaylistIds = snapshot.recentPlaylistIds
                .asSequence()
                .mapNotNull(InputSanitizer::sanitizeIdentifier)
                .distinct()
                .take(MAX_PERSISTED_RECENT_PLAYLISTS)
                .toList(),
        )

    private fun PersistedLibrarySnapshot.isEmpty(): Boolean =
        favoriteTrackIds.isEmpty() &&
            savedPlaylistIds.isEmpty() &&
            recentTrackIds.isEmpty() &&
            recentPlaylistIds.isEmpty()

    companion object {
        private const val KEY_USER_LIBRARY = "arixumusic.user_library_snapshot"
        private const val KEY_DEFAULTS_SUPPRESSED = "arixumusic.user_library_defaults_suppressed"
        private const val MAX_PERSISTED_FAVORITES = 500
        private const val MAX_PERSISTED_PLAYLISTS = 100
        private const val MAX_PERSISTED_RECENT_TRACKS = 20
        private const val MAX_PERSISTED_RECENT_PLAYLISTS = 10
    }
}
