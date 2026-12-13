package com.imarixu.arixumusic.data.local

import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.core.security.InputSanitizer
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
 *
 * Revalida el esquema y las URLs al leer desde disco/localStorage para neutralizar
 * cualquier manipulación local o corrupción de la caché.
 */
class LocalCatalogCache(
    private val storage: KeyValueStorage,
    private val json: Json = DefaultJson,
    private val allowLocalDevHttp: Boolean = false,
) {
    fun loadEnvelope(): CachedCatalogEnvelope? {
        val rawEnvelope = storage.getString(KEY_CACHED_ENVELOPE)
        if (rawEnvelope != null) {
            val decoded = runCatching {
                val parsed = json.decodeFromString(CachedCatalogEnvelope.serializer(), rawEnvelope)
                val safeCatalog = CatalogValidator.validateAndSanitize(
                    catalog = parsed.catalog,
                    allowLocalDevHttp = allowLocalDevHttp,
                )
                CachedCatalogEnvelope(
                    catalog = safeCatalog,
                    etag = InputSanitizer.sanitizeHttpValidator(parsed.etag),
                    lastModified = InputSanitizer.sanitizeHttpValidator(parsed.lastModified),
                )
            }.getOrNull()
            if (decoded != null) return decoded
            // Si el registro guardado está manipulado o corrupto, se limpia de forma segura
            storage.remove(KEY_CACHED_ENVELOPE)
        }

        // Compatibilidad hacia atrás si ya existía un catálogo guardado sin sobre de metadatos
        val legacyRaw = storage.getString(KEY_CACHED_CATALOG_LEGACY) ?: return null
        val legacyEnvelope = runCatching {
            val legacyCatalog = json.decodeFromString(Catalog.serializer(), legacyRaw)
            CachedCatalogEnvelope(
                catalog = CatalogValidator.validateAndSanitize(
                    catalog = legacyCatalog,
                    allowLocalDevHttp = allowLocalDevHttp,
                ),
            )
        }.getOrNull()
        if (legacyEnvelope == null) {
            storage.remove(KEY_CACHED_CATALOG_LEGACY)
        }
        return legacyEnvelope
    }

    fun loadCatalog(): Catalog? = loadEnvelope()?.catalog

    fun saveCatalog(
        catalog: Catalog,
        etag: String? = null,
        lastModified: String? = null,
    ) {
        val safeCatalog = runCatching {
            CatalogValidator.validateAndSanitize(
                catalog = catalog,
                allowLocalDevHttp = allowLocalDevHttp,
            )
        }.getOrNull() ?: return
        // No heredar ETag/Last-Modified de un origen anterior al guardar una respuesta nueva (evita 304 falsos tras fallback)
        val safeEtag = InputSanitizer.sanitizeHttpValidator(etag)
        val safeLastModified = InputSanitizer.sanitizeHttpValidator(lastModified)
        val envelope = CachedCatalogEnvelope(
            catalog = safeCatalog,
            etag = safeEtag,
            lastModified = safeLastModified,
        )
        runCatching {
            val encoded = json.encodeToString(CachedCatalogEnvelope.serializer(), envelope)
            storage.putString(KEY_CACHED_ENVELOPE, encoded)
            storage.remove(KEY_CACHED_CATALOG_LEGACY)
        }
    }

    fun updateValidators(etag: String?, lastModified: String?) {
        val existing = loadEnvelope() ?: return
        val updated = existing.copy(
            etag = InputSanitizer.sanitizeHttpValidator(etag) ?: existing.etag,
            lastModified = InputSanitizer.sanitizeHttpValidator(lastModified) ?: existing.lastModified,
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

        val DefaultJson: Json = CatalogValidator.SafeLocalJson
    }
}
