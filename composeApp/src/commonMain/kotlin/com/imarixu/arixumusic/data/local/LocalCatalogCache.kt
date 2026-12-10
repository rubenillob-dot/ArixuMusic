package com.imarixu.arixumusic.data.local

import com.imarixu.arixumusic.domain.model.Catalog
import kotlinx.serialization.json.Json

/**
 * Caché local del último [Catalog] válido descargado para soporte offline inmediato.
 */
class LocalCatalogCache(
    private val storage: KeyValueStorage,
    private val json: Json = DefaultJson,
) {
    fun loadCatalog(): Catalog? {
        val raw = storage.getString(KEY_CACHED_CATALOG) ?: return null
        return runCatching {
            json.decodeFromString(Catalog.serializer(), raw)
        }.getOrNull()
    }

    fun saveCatalog(catalog: Catalog) {
        runCatching {
            val encoded = json.encodeToString(Catalog.serializer(), catalog)
            storage.putString(KEY_CACHED_CATALOG, encoded)
        }
    }

    fun clear() {
        storage.remove(KEY_CACHED_CATALOG)
    }

    companion object {
        private const val KEY_CACHED_CATALOG = "arixumusic.cached_catalog_json"

        val DefaultJson: Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }
}
