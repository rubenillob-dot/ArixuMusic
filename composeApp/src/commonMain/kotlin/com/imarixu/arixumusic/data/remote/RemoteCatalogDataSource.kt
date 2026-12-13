package com.imarixu.arixumusic.data.remote

import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.core.security.SafeUserMessageException
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.domain.model.Catalog
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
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
 * Fuente de datos remota basada en Ktor Client que descarga, valida y deserializa `catalogo.json`.
 *
 * Medidas de seguridad y resiliencia:
 * - Exige `HTTPS` estricto en todas las URLs remotas y rechaza esquemas/redirecciones inseguras
 *   (con excepción explícita de desarrollo local solo si [allowLocalDevHttp] es `true`).
 * - Limita el tamaño máximo de descarga ([CatalogValidator.MAX_CATALOG_BYTES]) y valida el esquema
 *   con `kotlinx.serialization` estricto ([CatalogValidator.StrictCatalogJson]).
 * - Sanea cabeceras de revalidación (`ETag` / `Last-Modified`) frente a inyección CRLF.
 * - Creación perezosa de [HttpClient] con timeouts acotados y espejo de respaldo.
 */
class RemoteCatalogDataSource(
    private val catalogUrl: String = CatalogConfig.DEFAULT_CATALOG_URL,
    private val fallbackCatalogUrls: List<String> = defaultFallbacksFor(catalogUrl),
    private val json: Json = CatalogValidator.StrictCatalogJson,
    private val allowLocalDevHttp: Boolean = false,
    httpClientProvider: () -> HttpClient = ::createDefaultHttpClient,
) {
    constructor(
        catalogUrl: String = CatalogConfig.DEFAULT_CATALOG_URL,
        json: Json = CatalogValidator.StrictCatalogJson,
        httpClient: HttpClient,
        fallbackCatalogUrls: List<String> = emptyList(),
        allowLocalDevHttp: Boolean = false,
    ) : this(
        catalogUrl = catalogUrl,
        fallbackCatalogUrls = fallbackCatalogUrls,
        json = json,
        allowLocalDevHttp = allowLocalDevHttp,
        httpClientProvider = { httpClient },
    )

    private val clientLazy = lazy(httpClientProvider)

    suspend fun fetchCatalog(
        etag: String? = null,
        lastModified: String? = null,
    ): RemoteCatalogResult {
        val candidateUrls = buildList {
            UrlSecurityValidator.sanitizeCatalogUrl(catalogUrl, allowLocalDevHttp)?.let(::add)
            fallbackCatalogUrls.forEach { mirror ->
                val safeMirror = UrlSecurityValidator.sanitizeCatalogUrl(mirror, allowLocalDevHttp)
                if (safeMirror != null && safeMirror !in this) {
                    add(safeMirror)
                }
            }
        }

        if (candidateUrls.isEmpty()) {
            throw SafeUserMessageException("La dirección configurada del catálogo no es segura.")
        }

        val safeEtag = InputSanitizer.sanitizeHttpValidator(etag)
        val safeLastModified = InputSanitizer.sanitizeHttpValidator(lastModified)

        var lastError: Throwable? = null
        for ((index, url) in candidateUrls.withIndex()) {
            val isPrimary = index == 0
            try {
                return fetchFromSingleUrl(
                    url = url,
                    etag = if (isPrimary) safeEtag else null,
                    lastModified = if (isPrimary) safeLastModified else null,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                lastError = error
            }
        }

        throw lastError ?: SafeUserMessageException(
            "No se pudo descargar el catálogo remoto. Comprueba tu conexión a internet.",
        )
    }

    private suspend fun fetchFromSingleUrl(
        url: String,
        etag: String?,
        lastModified: String?,
    ): RemoteCatalogResult {
        var currentUrl = url
        var response: HttpResponse? = null

        // Validación previa de cada salto de redirección (máximo MAX_REDIRECT_HOPS) para prevenir SSRF
        for (hop in 0..MAX_REDIRECT_HOPS) {
            val attempt = clientLazy.value.get(currentUrl) {
                // Evita descompresión gzip transparente parcial en OkHttp/emuladores Android y asegura Content-Length exacto
                header(HttpHeaders.AcceptEncoding, "identity")
                if (hop == 0 && !etag.isNullOrBlank()) {
                    header(HttpHeaders.IfNoneMatch, etag)
                }
                if (hop == 0 && !lastModified.isNullOrBlank()) {
                    header(HttpHeaders.IfModifiedSince, lastModified)
                }
            }

            if (attempt.status.value in REDIRECT_STATUS_CODES) {
                val location = attempt.headers[HttpHeaders.Location]
                if (hop >= MAX_REDIRECT_HOPS || location.isNullOrBlank()) {
                    throw SafeUserMessageException("Se bloqueó una redirección hacia una dirección no segura.")
                }
                val safeNextUrl = UrlSecurityValidator.sanitizeCatalogUrl(location, allowLocalDevHttp)
                    ?: throw SafeUserMessageException("Se bloqueó una redirección hacia una dirección no segura.")
                currentUrl = safeNextUrl
                continue
            }

            response = attempt
            break
        }

        val finalResponse = response
            ?: throw SafeUserMessageException("No se pudo descargar el catálogo remoto. Comprueba tu conexión a internet.")

        // Doble verificación defensiva por si un cliente inyectado en tests/host tiene followRedirects = true
        val finalUrl = finalResponse.request.url.toString()
        if (!UrlSecurityValidator.isValidCatalogUrl(finalUrl, allowLocalDevHttp)) {
            throw SafeUserMessageException("Se bloqueó una redirección hacia una dirección no segura.")
        }

        val responseEtag = InputSanitizer.sanitizeHttpValidator(finalResponse.headers[HttpHeaders.ETag])
        val responseLastModified = InputSanitizer.sanitizeHttpValidator(finalResponse.headers[HttpHeaders.LastModified])

        if (finalResponse.status == HttpStatusCode.NotModified) {
            return RemoteCatalogResult.NotModified(
                etag = responseEtag ?: etag,
                lastModified = responseLastModified ?: lastModified,
            )
        }

        if (!finalResponse.status.isSuccess()) {
            throw SafeUserMessageException(
                "El servidor devolvió un error temporal (HTTP ${finalResponse.status.value}). Inténtalo de nuevo.",
            )
        }

        val expectedLength = finalResponse.headers[HttpHeaders.ContentLength]?.toLongOrNull()
        if (expectedLength != null && expectedLength > CatalogValidator.MAX_CATALOG_BYTES) {
            throw SafeUserMessageException("El catálogo remoto excede el tamaño máximo permitido.")
        }

        // Lectura en streaming acotada a MAX_CATALOG_BYTES para evitar OOM en respuestas chunked sin Content-Length
        val rawBytes = readBoundedBytes(finalResponse, CatalogValidator.MAX_CATALOG_BYTES)
        if (expectedLength != null && expectedLength > 0L && rawBytes.size.toLong() < expectedLength) {
            throw SafeUserMessageException("La descarga del catálogo quedó incompleta. Inténtalo de nuevo.")
        }

        val catalog = CatalogValidator.decodeAndValidateRemote(
            rawBytes = rawBytes,
            allowLocalDevHttp = allowLocalDevHttp,
            json = json,
        )
        return RemoteCatalogResult.Updated(
            catalog = catalog,
            etag = responseEtag,
            lastModified = responseLastModified,
        )
    }

    private suspend fun readBoundedBytes(
        response: HttpResponse,
        maxBytes: Int,
    ): ByteArray {
        val channel = response.bodyAsChannel()
        val chunk = ByteArray(16_384)
        var buffer = ByteArray(16_384)
        var total = 0

        while (!channel.isClosedForRead) {
            val read = channel.readAvailable(chunk, 0, chunk.size)
            if (read <= 0) break
            if (total + read > maxBytes) {
                throw SafeUserMessageException("El catálogo remoto excede el tamaño máximo permitido.")
            }
            if (total + read > buffer.size) {
                val newSize = maxOf(buffer.size * 2, total + read).coerceAtMost(maxBytes)
                buffer = buffer.copyOf(newSize)
            }
            chunk.copyInto(buffer, destinationOffset = total, startIndex = 0, endIndex = read)
            total += read
        }

        return if (total == buffer.size) buffer else buffer.copyOf(total)
    }

    fun close() {
        if (clientLazy.isInitialized()) {
            clientLazy.value.close()
        }
    }

    companion object {
        private const val MAX_REDIRECT_HOPS: Int = 3
        private val REDIRECT_STATUS_CODES: Set<Int> = setOf(301, 302, 303, 307, 308)

        private fun defaultFallbacksFor(primaryUrl: String): List<String> =
            if (primaryUrl == CatalogConfig.DEFAULT_CATALOG_URL) {
                listOf(CatalogConfig.FALLBACK_CATALOG_URL)
            } else {
                emptyList()
            }

        fun createDefaultHttpClient(): HttpClient =
            HttpClient {
                followRedirects = false
                install(HttpTimeout) {
                    connectTimeoutMillis = 10_000
                    requestTimeoutMillis = 20_000
                    socketTimeoutMillis = 20_000
                }
            }
    }
}
