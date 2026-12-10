package com.imarixu.arixumusic.data.remote

import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.domain.model.Catalog
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Fuente de datos remota basada en Ktor Client que descarga y deserializa `catalogo.json`.
 *
 * Soporta respuestas servidas tanto como `application/json` como `text/plain`
 * (habitual en GitHub Raw).
 */
class RemoteCatalogDataSource(
    private val catalogUrl: String = CatalogConfig.DEFAULT_CATALOG_URL,
    private val json: Json = LocalCatalogCache.DefaultJson,
    private val httpClient: HttpClient = createDefaultHttpClient(json),
) {
    suspend fun fetchCatalog(): Catalog {
        val response = httpClient.get(catalogUrl)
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
        return catalog
    }

    fun close() {
        httpClient.close()
    }

    companion object {
        fun createDefaultHttpClient(json: Json = LocalCatalogCache.DefaultJson): HttpClient =
            HttpClient {
                install(ContentNegotiation) {
                    json(json, contentType = ContentType.Application.Json)
                    json(json, contentType = ContentType.Text.Plain)
                }
                install(HttpTimeout) {
                    connectTimeoutMillis = 15_000
                    requestTimeoutMillis = 15_000
                    socketTimeoutMillis = 15_000
                }
            }
    }
}
