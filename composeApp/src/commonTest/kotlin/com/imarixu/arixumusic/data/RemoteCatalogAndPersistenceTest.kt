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
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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
}
