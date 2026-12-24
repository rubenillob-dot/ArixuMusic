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
        assertEquals(sampleCatalog.tracks.size, recoveredState.catalog.tracks.size)
        assertEquals(42, recoveredState.catalog.tracks.size)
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
        firstSession.toggleFavoriteTrack("trk-ot-arixu-cortar-papas")
        firstSession.toggleFavoriteTrack("trk-ba-piyuyin-rip-living")
        firstSession.toggleSavedPlaylist("pl-cumpleanos-arixu")
        firstSession.recordPlayedTrack("trk-ca-aqui-seguimos-ari-rubenillo")
        firstSession.recordPlayedTrack("trk-ot-codigo-arixu")
        firstSession.recordPlayedTrack("trk-ca-aqui-seguimos-ari-rubenillo") // Reproducida de nuevo -> pasa al frente sin duplicar

        // Nueva sesión restaurando desde el mismo almacenamiento persistente
        val restoredSession = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = prefs,
        )

        assertEquals(
            setOf("trk-ot-arixu-cortar-papas", "trk-ba-piyuyin-rip-living"),
            restoredSession.state.value.favoriteTrackIds,
        )
        assertEquals(
            setOf("pl-cumpleanos-arixu"),
            restoredSession.state.value.savedPlaylistIds,
        )
        assertEquals(
            listOf("trk-ca-aqui-seguimos-ari-rubenillo", "trk-ot-codigo-arixu"),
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

        manager.recordPlayedTrack("trk-ot-arixu-cortar-papas")
        manager.recordPlayedTrack("trk-ot-arixu-cortar-papas")
        manager.recordPlayedTrack("trk-ot-arixu-cortar-papas")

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
        seedManager.toggleFavoriteTrack("trk-ot-codigo-arixu")
        seedManager.recordPlayedTrack("trk-ca-aqui-seguimos-ari-rubenillo")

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
        assertEquals(setOf("trk-ot-codigo-arixu"), deferredManager.state.value.favoriteTrackIds)
        assertEquals(listOf("trk-ca-aqui-seguimos-ari-rubenillo"), deferredManager.state.value.recentTrackIds)
    }

    @Test
    fun fallsBackToMirrorUrlWhenPrimaryResponseIsTruncated() = runTest {
        val sampleCatalog = MockCatalogRepository().getCatalog()
        val sampleJson = json.encodeToString(Catalog.serializer(), sampleCatalog)
        val truncatedJson = sampleJson.take(256)
        val requestedUrls = mutableListOf<String>()

        val client = HttpClient(
            MockEngine { request ->
                val url = request.url.toString()
                requestedUrls += url
                if (url == "https://primary.test/catalogo.json") {
                    respond(
                        content = truncatedJson,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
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

        val dataSource = RemoteCatalogDataSource(
            catalogUrl = "https://primary.test/catalogo.json",
            fallbackCatalogUrls = listOf("https://mirror.test/catalogo.json"),
            httpClient = client,
        )

        val result = dataSource.fetchCatalog()
        val updated = assertIs<com.imarixu.arixumusic.data.remote.RemoteCatalogResult.Updated>(result)
        assertEquals(listOf("https://primary.test/catalogo.json", "https://mirror.test/catalogo.json"), requestedUrls)
        assertEquals(sampleCatalog.tracks.size, updated.catalog.tracks.size)
    }

    @Test
    fun coldStartSeedShowsEmbeddedCatalogImmediatelyAndKeepsUsableStateWhenOffline() = runTest {
        val offlineClient = HttpClient(
            MockEngine {
                respond(
                    content = "Service Unavailable",
                    status = HttpStatusCode.ServiceUnavailable,
                )
            },
        )
        val repo = RemoteCatalogRepository(
            remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = "https://example.test/catalogo.json",
                httpClient = offlineClient,
            ),
            localCache = LocalCatalogCache(InMemoryKeyValueStorage()),
            seedWithFallbackOnColdStart = true,
        )

        repo.loadCatalog()
        val seededState = assertIs<CatalogLoadState.Success>(repo.state.value)
        assertTrue(seededState.isFromCache)
        assertNotNull(seededState.syncWarning)
        assertTrue(seededState.catalog.tracks.isNotEmpty())
    }
}
