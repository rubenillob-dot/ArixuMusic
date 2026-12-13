package com.imarixu.arixumusic.security

import com.imarixu.arixumusic.core.AppLinks
import com.imarixu.arixumusic.core.ImArixuLinks
import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.core.security.SafeUserMessageException
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.data.local.InMemoryKeyValueStorage
import com.imarixu.arixumusic.data.local.LocalCatalogCache
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.local.StorageIntegrityEnvelope
import com.imarixu.arixumusic.data.remote.RemoteCatalogDataSource
import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.data.repository.RemoteCatalogRepository
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.model.TrackCredits
import com.imarixu.arixumusic.domain.repository.CatalogLoadState
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SecurityHardeningTest {

    @Test
    fun inputSanitizerNeutralizesXssControlCharsBidiAndPathTraversal() {
        val raw = "Hola <script>alert('xss')</script><b>Arixu</b> \u0000\u202Ejavascript:alert(1)"
        val cleaned = InputSanitizer.sanitizeText(raw)
        assertFalse(cleaned.contains("<script>", ignoreCase = true))
        assertFalse(cleaned.contains("<b>"))
        assertFalse(cleaned.contains("javascript:", ignoreCase = true))
        assertFalse(cleaned.contains('\u0000'))
        assertFalse(cleaned.contains('\u202E'))
        assertTrue(cleaned.contains("Hola"))
        assertTrue(cleaned.contains("Arixu"))

        // Longitud máxima de consulta de búsqueda
        val oversized = "a".repeat(500)
        assertEquals(InputSanitizer.MAX_SEARCH_QUERY_LENGTH, InputSanitizer.sanitizeSearchQuery(oversized).length)

        // Identificadores seguros
        assertEquals("trk-ot-arixu-1", InputSanitizer.sanitizeIdentifier("trk-ot-arixu-1"))
        assertNull(InputSanitizer.sanitizeIdentifier("../etc/passwd"))
        assertNull(InputSanitizer.sanitizeIdentifier("trk' OR '1'='1"))
        assertNull(InputSanitizer.sanitizeIdentifier("trk/evil"))

        // Rutas relativas seguras
        assertEquals("audio/song.mp3", InputSanitizer.sanitizeRelativePath("audio/song.mp3"))
        assertNull(InputSanitizer.sanitizeRelativePath("../../secret.txt"))
        assertNull(InputSanitizer.sanitizeRelativePath("/etc/passwd"))
        assertNull(InputSanitizer.sanitizeRelativePath("audio/%2e%2e/secret.mp3"))

        // Cabeceras HTTP contra CRLF injection
        assertEquals("\"etag-v3\"", InputSanitizer.sanitizeHttpValidator("\"etag-v3\""))
        assertNull(InputSanitizer.sanitizeHttpValidator("\"v1\"\r\nX-Injected: evil"))

        // Mensajes de error seguros: nunca filtrar mensajes internos de excepciones arbitrarias
        val rawError = RuntimeException("java.net.ConnectException: Failed to connect to internal-db.local/10.0.0.5:5432")
        val userMsg = InputSanitizer.sanitizeUserErrorMessage(rawError, fallback = "Error de conexión.")
        assertEquals("Error de conexión.", userMsg)

        val safeEx = SafeUserMessageException("El servidor devolvió un error temporal (HTTP 503).")
        assertEquals(
            "El servidor devolvió un error temporal (HTTP 503).",
            InputSanitizer.sanitizeUserErrorMessage(safeEx),
        )
    }

    @Test
    fun urlValidatorEnforcesHttpsRejectsDangerousSchemesAndProtectsExternalLinks() {
        // HTTPS válidos
        assertNotNull(UrlSecurityValidator.sanitizeCatalogUrl("https://raw.githubusercontent.com/user/repo/main/catalogo.json"))
        assertNotNull(UrlSecurityValidator.sanitizeMediaUrl("https://cdn.example.com/audio/song.mp3"))

        // Esquemas inseguros y payloads peligrosos bloqueados
        val dangerousUrls = listOf(
            "http://example.com/catalogo.json",
            "javascript:alert(1)",
            "data:text/html,<script>alert(1)</script>",
            "vbscript:msgbox(1)",
            "file:///etc/passwd",
            "content://com.android.contacts/data",
            "intent://scan/#Intent;end",
            "https://user:secret@example.com/audio.mp3",
            "https://example.com/audio/../../secret.mp3",
            "https://example.com/audio/%2e%2e/secret.mp3",
            "https://example.com/song\r\nInjected: 1",
        )
        dangerousUrls.forEach { badUrl ->
            assertNull(UrlSecurityValidator.sanitizeCatalogUrl(badUrl), "Debía bloquear catálogo: $badUrl")
            assertNull(UrlSecurityValidator.sanitizeMediaUrl(badUrl), "Debía bloquear media: $badUrl")
            assertNull(UrlSecurityValidator.sanitizeExternalLink(badUrl), "Debía bloquear enlace: $badUrl")
        }

        // HTTP local únicamente si allowLocalDevHttp = true
        assertNull(UrlSecurityValidator.sanitizeCatalogUrl("http://127.0.0.1:8080/catalogo.json"))
        assertNotNull(
            UrlSecurityValidator.sanitizeCatalogUrl(
                "http://127.0.0.1:8080/catalogo.json",
                allowLocalDevHttp = true,
            ),
        )
        assertNotNull(
            UrlSecurityValidator.sanitizeCatalogUrl(
                "http://10.0.2.2:8080/catalogo.json",
                allowLocalDevHttp = true,
            ),
        )
        assertNull(
            UrlSecurityValidator.sanitizeCatalogUrl(
                "http://evil.example.com/catalogo.json",
                allowLocalDevHttp = true,
            ),
        )

        // Allowlist de enlaces externos: todos los oficiales deben pasar, dominios ajenos deben bloquearse
        assertNotNull(UrlSecurityValidator.sanitizeExternalLink(AppLinks.DEVELOPER_GITHUB_URL))
        assertNotNull(UrlSecurityValidator.sanitizeExternalLink(ImArixuLinks.EPIC_GAMES_STORE_URL))
        ImArixuLinks.OFFICIAL_SOCIAL_LINKS.forEach { link ->
            assertNotNull(
                UrlSecurityValidator.sanitizeExternalLink(link.url),
                "El enlace oficial ${link.platform} debe ser válido",
            )
        }
        assertNull(UrlSecurityValidator.sanitizeExternalLink("https://evil-phishing.example.com/imarixu"))
        assertNull(UrlSecurityValidator.sanitizeExternalLink("https://twitch.tv.evil.com/imarixu"))
    }

    @Test
    fun catalogValidatorRejectsUnknownFieldsAndInsecureTrackUrlsAndSanitizesText() {
        // 1. StrictCatalogJson rechaza campos desconocidos inyectados en JSON remoto
        val jsonWithUnknownField = """
            {
              "version": 1,
              "updatedAt": "2026-12-13",
              "injectedEvilField": true,
              "eras": [],
              "playlists": [],
              "tracks": []
            }
        """.trimIndent()

        assertFailsWith<SafeUserMessageException> {
            CatalogValidator.decodeAndValidateRemote(jsonWithUnknownField.encodeToByteArray())
        }

        // 2. Valida y sanea catálogo con una pista segura + una pista con URL insegura
        val dirtyCatalog = Catalog(
            version = 3,
            updatedAt = "2026-12-13",
            eras = listOf(
                Era(
                    id = "era-test",
                    name = "Era <b>Segura</b>",
                    description = "Desc <script>evil()</script>",
                    accentHex = "not-a-color",
                ),
            ),
            playlists = emptyList(),
            tracks = listOf(
                Track(
                    id = "trk-bad-http",
                    title = "Insegura",
                    credits = TrackCredits(listOf("Autor"), emptyList()),
                    style = "Rap",
                    eraId = "era-test",
                    durationSec = 100,
                    audioUrl = "http://insecure.example.com/song.mp3",
                    coverUrl = "javascript:alert(1)",
                    releaseDate = "2026-12-13",
                ),
                Track(
                    id = "trk-good",
                    title = "Temazo <script>alert(1)</script> Limpio",
                    credits = TrackCredits(listOf("Arixu"), emptyList()),
                    style = "Pop",
                    eraId = "era-test",
                    durationSec = 180,
                    audioUrl = "https://cdn.example.com/audio/good.mp3",
                    coverUrl = "javascript:alert(2)",
                    lyrics = "Verso 1\n<script>hack()</script>Verso 2",
                    releaseDate = "2026-12-13",
                ),
            ),
        )

        val sanitized = CatalogValidator.validateAndSanitize(dirtyCatalog)
        assertEquals(1, sanitized.tracks.size)
        val goodTrack = sanitized.tracks.first()
        assertEquals("trk-good", goodTrack.id)
        assertEquals("Temazo Limpio", goodTrack.title)
        assertEquals("", goodTrack.coverUrl) // coverUrl insegura limpiada a fallback seguro
        assertEquals("Verso 1\nVerso 2", goodTrack.lyrics)
        assertEquals("#C084FC", sanitized.eras.first().accentHex)
    }

    @Test
    fun remoteDataSourceBlocksNonHttpsCatalogUrlWithoutNetworkCall() = runTest {
        var calls = 0
        val client = HttpClient(
            MockEngine {
                calls++
                respond(content = "{}", status = HttpStatusCode.OK)
            },
        )

        val dataSource = RemoteCatalogDataSource(
            catalogUrl = "http://insecure.example.com/catalogo.json",
            fallbackCatalogUrls = listOf("javascript:alert(1)"),
            httpClient = client,
        )

        assertFailsWith<SafeUserMessageException> {
            dataSource.fetchCatalog()
        }
        assertEquals(0, calls)
    }

    @Test
    fun remoteRepositoryHidesInternalExceptionDetailsInUserError() = runTest {
        val failingClient = HttpClient(
            MockEngine {
                throw IllegalStateException("Secret internal socket trace 192.168.1.99:8443")
            },
        )
        val repo = RemoteCatalogRepository(
            remoteDataSource = RemoteCatalogDataSource(
                catalogUrl = "https://example.test/catalogo.json",
                httpClient = failingClient,
            ),
            localCache = LocalCatalogCache(InMemoryKeyValueStorage()),
        )

        repo.loadCatalog()
        val errorState = assertIs<CatalogLoadState.Error>(repo.state.value)
        assertFalse(errorState.message.contains("192.168.1.99"))
        assertFalse(errorState.message.contains("Secret internal"))
    }

    @Test
    fun storageIntegrityEnvelopeDetectsTamperingAndKeySwapping() {
        val keyA = "arixumusic.user_library_snapshot"
        val keyB = "arixumusic.app_settings_v1"
        val wrapped = StorageIntegrityEnvelope.wrap(keyA, "{\"favoriteTrackIds\":[\"trk-1\"]}")
        assertNotNull(wrapped)

        val ok = StorageIntegrityEnvelope.unwrap(keyA, wrapped)
        assertIs<StorageIntegrityEnvelope.UnwrapResult.Valid>(ok)
        assertFalse(ok.isLegacyPlaintext)

        // Intercambio de clave (key-swapping) debe detectarse como corrupto
        assertIs<StorageIntegrityEnvelope.UnwrapResult.Corrupted>(
            StorageIntegrityEnvelope.unwrap(keyB, wrapped),
        )

        // Payload alterado debe detectarse como corrupto
        val tampered = wrapped.replace("trk-1", "trk-9")
        assertIs<StorageIntegrityEnvelope.UnwrapResult.Corrupted>(
            StorageIntegrityEnvelope.unwrap(keyA, tampered),
        )

        // Claves fuera de namespace rechazadas
        assertFalse(StorageIntegrityEnvelope.isAllowedKey("otherapp.token"))
        assertNull(StorageIntegrityEnvelope.wrap("otherapp.token", "secret"))
    }

    @Test
    fun disablingPrivacyCategoriesImmediatelyPurgesPersistedDataAndSearchSanitizes() = runTest {
        val storage = InMemoryKeyValueStorage()
        val prefs = LocalUserPreferences(storage)
        val manager = LibraryManager(
            initialFavoriteTrackIds = setOf("trk-ot-arixu-cortar-papas"),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = prefs,
        )
        manager.recordPlayedTrack("trk-ot-arixu-cortar-papas")
        assertEquals(listOf("trk-ot-arixu-cortar-papas"), prefs.loadSnapshot()?.recentTrackIds)

        // Desactivar historial debe purgar inmediatamente los recientes del almacenamiento persistente
        manager.configurePrivacy(saveRecentHistory = false, persistFavoritesLocally = true)
        assertEquals(emptyList(), prefs.loadSnapshot()?.recentTrackIds)

        // Desactivar también persistencia de favoritos debe eliminar la entrada persistida por completo
        manager.configurePrivacy(saveRecentHistory = false, persistFavoritesLocally = false)
        assertNull(prefs.loadSnapshot())

        // Búsqueda con caracteres de control e inyección no falla y filtra de forma segura
        val catalog = MockCatalogRepository().getCatalog()
        val results = CatalogSearchFilter.filterTracks(
            tracks = catalog.tracks,
            query = "  cortar\u0000 papas  ",
        )
        assertTrue(results.any { it.id == "trk-ot-arixu-cortar-papas" })
    }
}
