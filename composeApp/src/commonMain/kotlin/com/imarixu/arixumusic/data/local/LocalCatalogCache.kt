package com.imarixu.arixumusic.data.local

import com.imarixu.arixumusic.domain.model.Catalog
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CachedCatalogEnvelope(
    val catalog: Catalog,
    val etag: String? = null,
    val lastModified: String? = null,
)

/**
 * Caché local del último [Catalog] válido descargado junto a sus metadatos HTTP
 * (`ETag` y `Last-Modified`) para revalidación ligera `304 Not Modified`.
 */
class LocalCatalogCache(
    private val storage: KeyValueStorage,
    private val json: Json = DefaultJson,
) {
    fun loadEnvelope(): CachedCatalogEnvelope? {
        val rawEnvelope = storage.getString(KEY_CACHED_ENVELOPE)
        if (rawEnvelope != null) {
            val decoded = runCatching {
                json.decodeFromString(CachedCatalogEnvelope.serializer(), rawEnvelope)
            }.getOrNull()
            if (decoded != null) return decoded
        }

        // Compatibilidad hacia atrás si ya existía un catálogo guardado sin sobre de metadatos
        val legacyRaw = storage.getString(KEY_CACHED_CATALOG_LEGACY) ?: return null
        return runCatching {
            val legacyCatalog = json.decodeFromString(Catalog.serializer(), legacyRaw)
            CachedCatalogEnvelope(catalog = legacyCatalog)
        }.getOrNull()
    }

    fun loadCatalog(): Catalog? = loadEnvelope()?.catalog

    fun saveCatalog(
        catalog: Catalog,
        etag: String? = null,
        lastModified: String? = null,
    ) {
        val previous = loadEnvelope()
        val envelope = CachedCatalogEnvelope(
            catalog = catalog,
            etag = etag ?: previous?.etag,
            lastModified = lastModified ?: previous?.lastModified,
        )
        runCatching {
            val encoded = json.encodeToString(CachedCatalogEnvelope.serializer(), envelope)
            storage.putString(KEY_CACHED_ENVELOPE, encoded)
        }
    }

    fun updateValidators(etag: String?, lastModified: String?) {
        val existing = loadEnvelope() ?: return
        val updated = existing.copy(
            etag = etag ?: existing.etag,
            lastModified = lastModified ?: existing.lastModified,
        )
        runCatching {
            val encoded = json.encodeToString(CachedCatalogEnvelope.serializer(), updated)
            storage.putString(KEY_CACHED_ENVELOPE, encoded)
        }
    }

    fun clear() {
        storage.remove(KEY_CACHED_ENVELOPE)
        storage.remove(KEY_CACHED_CATALOG_LEGACY)
    }

    companion object {
        private const val KEY_CACHED_ENVELOPE = "arixumusic.cached_catalog_envelope_v2"
        private const val KEY_CACHED_CATALOG_LEGACY = "arixumusic.cached_catalog_json"

        val DefaultJson: Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }
}
