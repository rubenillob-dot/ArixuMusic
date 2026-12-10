package com.imarixu.arixumusic.data.remote

import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.domain.model.Catalog
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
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
 * Optimizaciones de arranque y red:
 * - Creación perezosa de [HttpClient] (no inicializa OkHttp/TLS en el arranque en frío).
 * - Deserialización directa con `kotlinx.serialization` sin cargar `ContentNegotiation`.
 * - Revalidación condicional HTTP (`If-None-Match` / `If-Modified-Since` / `304 Not Modified`).
 */
class RemoteCatalogDataSource(
    private val catalogUrl: String = CatalogConfig.DEFAULT_CATALOG_URL,
    private val json: Json = LocalCatalogCache.DefaultJson,
    httpClientProvider: () -> HttpClient = ::createDefaultHttpClient,
) {
    constructor(
        catalogUrl: String = CatalogConfig.DEFAULT_CATALOG_URL,
        json: Json = LocalCatalogCache.DefaultJson,
        httpClient: HttpClient,
    ) : this(
        catalogUrl = catalogUrl,
        json = json,
        httpClientProvider = { httpClient },
    )

    private val clientLazy = lazy(httpClientProvider)

    suspend fun fetchCatalog(
        etag: String? = null,
        lastModified: String? = null,
    ): RemoteCatalogResult {
        val response = clientLazy.value.get(catalogUrl) {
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

        val rawBody = response.bodyAsText()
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
        fun createDefaultHttpClient(): HttpClient =
            HttpClient {
                install(HttpTimeout) {
                    connectTimeoutMillis = 10_000
                    requestTimeoutMillis = 15_000
                    socketTimeoutMillis = 15_000
                }
            }
    }
}
