package com.imarixu.arixumusic.data.remote

import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.domain.model.Catalog
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

sealed interface RemoteCatalogResult {
    data class Updated(
        val catalog: Catalog,
        val etag: String?,
        val lastModified: String?,
    ) : RemoteCatalogResult

    data class NotModified(
        val etag: String?,
        val lastModified: String?,
    ) : RemoteCatalogResult
}

/**
 * Fuente de datos remota basada en Ktor Client que descarga y deserializa `catalogo.json`.
 *
 * Optimizaciones de arranque y resiliencia:
 * - Creación perezosa de [HttpClient] (no inicializa OkHttp/TLS en el arranque en frío).
 * - Deserialización directa con `kotlinx.serialization` sin cargar `ContentNegotiation`.
 * - Revalidación condicional HTTP (`If-None-Match` / `If-Modified-Since` / `304 Not Modified`).
 * - Petición con `Accept-Encoding: identity` + lectura íntegra por bytes + espejo de respaldo
 *   para evitar cortes de stream gzip (8 KB) en redes móviles o emuladores Android.
 */
class RemoteCatalogDataSource(
    private val catalogUrl: String = CatalogConfig.DEFAULT_CATALOG_URL,
    private val fallbackCatalogUrls: List<String> = defaultFallbacksFor(catalogUrl),
    private val json: Json = LocalCatalogCache.DefaultJson,
    httpClientProvider: () -> HttpClient = ::createDefaultHttpClient,
) {
    constructor(
        catalogUrl: String = CatalogConfig.DEFAULT_CATALOG_URL,
        json: Json = LocalCatalogCache.DefaultJson,
        httpClient: HttpClient,
        fallbackCatalogUrls: List<String> = emptyList(),
    ) : this(
        catalogUrl = catalogUrl,
        fallbackCatalogUrls = fallbackCatalogUrls,
        json = json,
        httpClientProvider = { httpClient },
    )

    private val clientLazy = lazy(httpClientProvider)

    suspend fun fetchCatalog(
        etag: String? = null,
        lastModified: String? = null,
    ): RemoteCatalogResult {
        val candidateUrls = buildList {
            add(catalogUrl)
            fallbackCatalogUrls.forEach { mirror ->
                if (mirror.isNotBlank() && mirror != catalogUrl) {
                    add(mirror)
                }
            }
        }

        var lastError: Throwable? = null
        for ((index, url) in candidateUrls.withIndex()) {
            val isPrimary = index == 0
            try {
                return fetchFromSingleUrl(
                    url = url,
                    etag = if (isPrimary) etag else null,
                    lastModified = if (isPrimary) lastModified else null,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                lastError = error
            }
        }

        throw lastError ?: IllegalStateException("No se pudo descargar el catálogo remoto.")
    }

    private suspend fun fetchFromSingleUrl(
        url: String,
        etag: String?,
        lastModified: String?,
    ): RemoteCatalogResult {
        val response = clientLazy.value.get(url) {
            // Evita descompresión gzip transparente parcial en OkHttp/emuladores Android y asegura Content-Length exacto
            header(HttpHeaders.AcceptEncoding, "identity")
            if (!etag.isNullOrBlank()) {
                header(HttpHeaders.IfNoneMatch, etag)
            }
            if (!lastModified.isNullOrBlank()) {
                header(HttpHeaders.IfModifiedSince, lastModified)
            }
        }

        val responseEtag = response.headers[HttpHeaders.ETag]
        val responseLastModified = response.headers[HttpHeaders.LastModified]

        if (response.status == HttpStatusCode.NotModified) {
            return RemoteCatalogResult.NotModified(
                etag = responseEtag ?: etag,
                lastModified = responseLastModified ?: lastModified,
            )
        }

        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                "El servidor devolvió HTTP ${response.status.value} (${response.status.description}) al descargar el catálogo.",
            )
        }

        val rawBytes = response.bodyAsBytes()
        val expectedLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
        if (expectedLength != null && expectedLength > 0L && rawBytes.size.toLong() < expectedLength) {
            throw IllegalStateException(
                "Respuesta incompleta del catálogo (${rawBytes.size} de $expectedLength bytes).",
            )
        }

        val rawBody = rawBytes.decodeToString()
        val catalog = json.decodeFromString(Catalog.serializer(), rawBody)
        require(catalog.version >= 1) {
            "La versión del catálogo remoto (${catalog.version}) no es válida."
        }
        require(catalog.tracks.isNotEmpty()) {
            "El catálogo remoto no contiene pistas válidas."
        }
        return RemoteCatalogResult.Updated(
            catalog = catalog,
            etag = responseEtag,
            lastModified = responseLastModified,
        )
    }

    fun close() {
        if (clientLazy.isInitialized()) {
            clientLazy.value.close()
        }
    }

    companion object {
        private fun defaultFallbacksFor(primaryUrl: String): List<String> =
            if (primaryUrl == CatalogConfig.DEFAULT_CATALOG_URL) {
                listOf(CatalogConfig.FALLBACK_CATALOG_URL)
            } else {
                emptyList()
            }

        fun createDefaultHttpClient(): HttpClient =
            HttpClient {
                install(HttpTimeout) {
                    connectTimeoutMillis = 15_000
                    requestTimeoutMillis = 30_000
                    socketTimeoutMillis = 30_000
                }
            }
    }
}
