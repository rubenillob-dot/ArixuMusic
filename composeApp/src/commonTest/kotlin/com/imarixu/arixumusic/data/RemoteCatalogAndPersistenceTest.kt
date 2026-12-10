package com.imarixu.arixumusic.data

import com.imarixu.arixumusic.data.local.InMemoryKeyValueStorage
import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.repository.CatalogLoadState
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.minutes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteCatalogAndPersistenceTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun remoteDownloadPersistsCatalogAndServesOfflineCacheOnNextFailure() = runTest {
        val sampleCatalog = MockCatalogRepository().getCatalog()
        val sampleJson = json.encodeToString(Catalog.serializer(), sampleCatalog)
        val storage = InMemoryKeyValueStorage()
        val cache = LocalCatalogCache(storage)

        // 1. Primera carga online (sirviendo text/plain como GitHub Raw)
        val onlineClient = HttpClient(
            MockEngine {
                respond(
                    content = sampleJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "text/plain; charset=utf-8"),
                )
            },
        )
        val onlineRepo = RemoteCatalogRepository(
            remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = "https://example.test/catalogo.json",
                httpClient = onlineClient,
            ),
            localCache = cache,
        )

        onlineRepo.loadCatalog()
        val onlineState = assertIs<CatalogLoadState.Success>(onlineRepo.state.value)
        assertFalse(onlineState.isFromCache)
        assertNull(onlineState.syncWarning)
        assertEquals(sampleCatalog, onlineState.catalog)
        assertEquals(sampleCatalog, cache.loadCatalog())

        // 2. Segunda apertura sin conexión: debe recuperar el último catálogo válido desde caché
        val offlineClient = HttpClient(
            MockEngine {
                respond(
                    content = "Service Unavailable",
                    status = HttpStatusCode.ServiceUnavailable,
                )
            },
        )
        val offlineRepo = RemoteCatalogRepository(
            remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = "https://example.test/catalogo.json",
                httpClient = offlineClient,
            ),
            localCache = cache,
        )

        offlineRepo.loadCatalog()
        val cachedState = assertIs<CatalogLoadState.Success>(offlineRepo.state.value)
        assertTrue(cachedState.isFromCache)
        assertNotNull(cachedState.syncWarning)
        assertEquals(sampleCatalog, cachedState.catalog)
    }

    @Test
    fun emitsErrorWhenOfflineWithoutCacheAndRecoversOnRetry() = runTest {
        val sampleCatalog = MockCatalogRepository().getCatalog()
        val sampleJson = json.encodeToString(Catalog.serializer(), sampleCatalog)
        var shouldFail = true

        val toggleClient = HttpClient(
            MockEngine {
                if (shouldFail) {
                    respond(
                        content = "Internal Server Error",
                        status = HttpStatusCode.InternalServerError,
                    )
                } else {
                    respond(
                        content = sampleJson,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            },
        )

        val storage = InMemoryKeyValueStorage()
        val repo = RemoteCatalogRepository(
            remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = "https://example.test/catalogo.json",
                httpClient = toggleClient,
            ),
            localCache = LocalCatalogCache(storage),
        )

        repo.loadCatalog()
        val errorState = assertIs<CatalogLoadState.Error>(repo.state.value)
        assertTrue(errorState.message.contains("500"))

        // Reintento cuando vuelve la red
        shouldFail = false
        repo.retry()
        val recoveredState = assertIs<CatalogLoadState.Success>(repo.state.value)
        assertFalse(recoveredState.isFromCache)
        assertEquals(5, recoveredState.catalog.tracks.size)
    }

    @Test
    fun libraryManagerPersistsFavoritesSavedPlaylistsAndRecentHistory() {
        val storage = InMemoryKeyValueStorage()
        val prefs = LocalUserPreferences(storage)

        val firstSession = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = prefs,
        )
        firstSession.toggleFavoriteTrack("trk-chat-en-llamas")
        firstSession.toggleFavoriteTrack("trk-cumbia-del-mod")
        firstSession.toggleSavedPlaylist("pl-chill-post-stream")
        firstSession.recordPlayedTrack("trk-cafe-a-las-tres")
        firstSession.recordPlayedTrack("trk-pixel-y-neon")
        firstSession.recordPlayedTrack("trk-cafe-a-las-tres") // Reproducida de nuevo -> pasa al frente sin duplicar

        // Nueva sesión restaurando desde el mismo almacenamiento persistente
        val restoredSession = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = prefs,
        )

        assertEquals(
            setOf("trk-chat-en-llamas", "trk-cumbia-del-mod"),
            restoredSession.state.value.favoriteTrackIds,
        )
        assertEquals(
            setOf("pl-chill-post-stream"),
            restoredSession.state.value.savedPlaylistIds,
        )
        assertEquals(
            listOf("trk-cafe-a-las-tres", "trk-pixel-y-neon"),
            restoredSession.state.value.recentTrackIds,
        )
    }

    @Test
    fun revalidatesWithEtag304NotModifiedAndRespectsTtlDeduplication() = runTest {
        val sampleCatalog = MockCatalogRepository().getCatalog()
        val sampleJson = json.encodeToString(Catalog.serializer(), sampleCatalog)
        var requestCount = 0
        var receivedIfNoneMatch: String? = null

        val client = HttpClient(
            MockEngine { request ->
                requestCount++
                receivedIfNoneMatch = request.headers[HttpHeaders.IfNoneMatch]
                if (receivedIfNoneMatch == "\"v1-etag\"") {
                    respond(
                        content = "",
                        status = HttpStatusCode.NotModified,
                        headers = headersOf(HttpHeaders.ETag, "\"v1-etag\""),
                    )
                } else {
                    respond(
                        content = sampleJson,
                        status = HttpStatusCode.OK,
                        headers = headersOf(
                            HttpHeaders.ContentType to listOf("application/json"),
                            HttpHeaders.ETag to listOf("\"v1-etag\""),
                        ),
                    )
                }
            },
        )

        val storage = InMemoryKeyValueStorage()
        val cache = LocalCatalogCache(storage)
        val repo = RemoteCatalogRepository(
            remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = "https://example.test/catalogo.json",
                httpClient = client,
            ),
            localCache = cache,
            freshnessTtl = 5.minutes,
        )

        // Dos llamadas concurrentes deben coalescer en una única petición HTTP gracias a Mutex + TTL
        listOf(
            async { repo.loadCatalog() },
            async { repo.loadCatalog() },
        ).awaitAll()
        assertEquals(1, requestCount)
        assertEquals("\"v1-etag\"", cache.loadEnvelope()?.etag)

        // Reintento forzado debe enviar If-None-Match y aceptar HTTP 304 sin re-descargar JSON
        repo.retry()
        assertEquals(2, requestCount)
        assertEquals("\"v1-etag\"", receivedIfNoneMatch)
        val stateAfter304 = assertIs<CatalogLoadState.Success>(repo.state.value)
        assertFalse(stateAfter304.isFromCache)
        assertNull(stateAfter304.syncWarning)
        assertEquals(sampleCatalog, stateAfter304.catalog)
    }

    @Test
    fun recordingSameRecentTrackDoesNotRewriteStorage() {
        var writeCount = 0
        val countingStorage = object : com.imarixu.arixumusic.data.local.KeyValueStorage {
            private val delegate = InMemoryKeyValueStorage()
            override fun getString(key: String): String? = delegate.getString(key)
            override fun putString(key: String, value: String) {
                writeCount++
                delegate.putString(key, value)
            }
            override fun remove(key: String) = delegate.remove(key)
        }

        val manager = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = LocalUserPreferences(countingStorage),
        )

        manager.recordPlayedTrack("trk-chat-en-llamas")
        manager.recordPlayedTrack("trk-chat-en-llamas")
        manager.recordPlayedTrack("trk-chat-en-llamas")

        assertEquals(1, writeCount)
    }

    @Test
    fun deferredLibraryHydrationSkipsDiskReadDuringConstruction() = runTest {
        var readCount = 0
        val delegate = InMemoryKeyValueStorage()
        val seedPrefs = LocalUserPreferences(delegate)
        val seedManager = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = seedPrefs,
        )
        seedManager.toggleFavoriteTrack("trk-pixel-y-neon")
        seedManager.recordPlayedTrack("trk-cafe-a-las-tres")

        val countingStorage = object : com.imarixu.arixumusic.data.local.KeyValueStorage {
            override fun getString(key: String): String? {
                readCount++
                return delegate.getString(key)
            }
            override fun putString(key: String, value: String) = delegate.putString(key, value)
            override fun remove(key: String) = delegate.remove(key)
        }

        // Con autoHydrateSync = false el constructor no toca disco ni bloquea el primer frame
        val deferredManager = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = LocalUserPreferences(countingStorage),
            autoHydrateSync = false,
        )
        assertEquals(0, readCount)
        assertTrue(deferredManager.state.value.favoriteTrackIds.isEmpty())

        deferredManager.hydrate()
        assertEquals(1, readCount)
        assertEquals(setOf("trk-pixel-y-neon"), deferredManager.state.value.favoriteTrackIds)
        assertEquals(listOf("trk-cafe-a-las-tres"), deferredManager.state.value.recentTrackIds)
    }
}
