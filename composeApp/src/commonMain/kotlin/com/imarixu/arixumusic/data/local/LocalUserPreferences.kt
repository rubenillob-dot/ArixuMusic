package com.imarixu.arixumusic.data.local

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
 */
class LocalUserPreferences(
    private val storage: KeyValueStorage,
    private val json: Json = LocalCatalogCache.DefaultJson,
) {
    fun loadSnapshot(): PersistedLibrarySnapshot? {
        val raw = storage.getString(KEY_USER_LIBRARY) ?: return null
        return runCatching {
            json.decodeFromString(PersistedLibrarySnapshot.serializer(), raw)
        }.getOrNull()
    }

    fun saveSnapshot(snapshot: PersistedLibrarySnapshot) {
        runCatching {
            val encoded = json.encodeToString(PersistedLibrarySnapshot.serializer(), snapshot)
            storage.putString(KEY_USER_LIBRARY, encoded)
        }
    }

    fun clear() {
        storage.remove(KEY_USER_LIBRARY)
    }

    companion object {
        private const val KEY_USER_LIBRARY = "arixumusic.user_library_snapshot"
    }
}
