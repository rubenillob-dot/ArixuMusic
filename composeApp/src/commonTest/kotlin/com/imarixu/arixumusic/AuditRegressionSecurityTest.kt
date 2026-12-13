package com.imarixu.arixumusic

import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.data.local.InMemoryKeyValueStorage
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.local.StorageIntegrityEnvelope
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.model.TrackCredits
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuditRegressionSecurityTest {

    @Test
    fun inputSanitizerBlocksNullByteReconstructionAndSvgAndDataHtml() {
        val nullByteScript = InputSanitizer.sanitizeText("<scr\u0000ipt>alert(1)</scr\u0000ipt>Hola")
        assertFalse(nullByteScript.lowercase().contains("script"))
        assertEquals("Hola", nullByteScript)

        val nullByteScheme = InputSanitizer.sanitizeText("java\u0000script:alert(1)")
        assertFalse(nullByteScheme.lowercase().contains("javascript:"))

        val nestedScript = InputSanitizer.sanitizeText("<scr<script></script>ipt>alert(1)</script>OK")
        assertFalse(nestedScript.lowercase().contains("script"))
        assertTrue(nestedScript.contains("OK"))

        val svgPayload = InputSanitizer.sanitizeText("<svg/onload=alert(1)>Temazo")
        assertEquals("Temazo", svgPayload)

        val dataHtml = InputSanitizer.sanitizeText("data:text/html,<script>alert(1)</script>Safe")
        assertFalse(dataHtml.lowercase().contains("data:text/html"))
        assertFalse(dataHtml.lowercase().contains("script"))

        assertEquals("cortar papas", InputSanitizer.sanitizeSearchQuery("cortar\tpapas"))
        assertEquals("Hola mundo", InputSanitizer.sanitizeText("Hola\nmundo", preserveNewlines = false))
    }

    @Test
    fun urlValidatorBlocksPrivateHttpsSsrfPunycodeAndEncodedTraversal() {
        val blockedUrls = listOf(
            "https://127.0.0.1/catalogo.json",
            "https://169.254.169.254/latest/meta-data/",
            "https://10.0.0.1/audio.mp3",
            "https://192.168.1.1/audio.mp3",
            "https://127.1/audio.mp3",
            "https://0177.0.0.1/audio.mp3",
            "https://router.local/catalogo.json",
            "https://service.internal/catalogo.json",
            "https://xn--evil-domain.com/catalogo.json",
            "https://example.com/audio/..%2f..%2fsecret.mp3",
            "https://example.com/audio/%252e%252e/secret.mp3",
            "https://example.com/audio/..;bypass/secret.mp3",
        )
        blockedUrls.forEach { bad ->
            assertNull(UrlSecurityValidator.sanitizeCatalogUrl(bad), "Should block: $bad")
            assertNull(UrlSecurityValidator.sanitizeMediaUrl(bad), "Should block media: $bad")
        }

        // Valid public HTTPS URLs remain accepted
        assertNotNull(UrlSecurityValidator.sanitizeCatalogUrl("https://raw.githubusercontent.com/rubenillob-dot/ArixuMusic/main/catalog-template/catalogo.json"))
        assertNotNull(UrlSecurityValidator.sanitizeExternalLink("https://www.twitch.tv/imarixu"))

        // External links reject non-443 ports and known redirectors
        assertNull(UrlSecurityValidator.sanitizeExternalLink("https://github.com:8443/rubenillob-dot"))
        assertNull(UrlSecurityValidator.sanitizeExternalLink("https://l.instagram.com/?u=https://evil.example"))
        assertNull(UrlSecurityValidator.sanitizeExternalLink("https://www.youtube.com/redirect?q=https://evil.example"))
    }

    @Test
    fun storageEnvelopeRejectsTraversalAndNonAsciiKeys() {
        assertFalse(StorageIntegrityEnvelope.isAllowedKey("arixumusic..evil"))
        assertFalse(StorageIntegrityEnvelope.isAllowedKey("arixumusic.claveñ"))
        assertTrue(StorageIntegrityEnvelope.isAllowedKey("arixumusic.user_library_snapshot"))
    }

    @Test
    fun searchFilterReturnsEmptyForInvalidEraId() {
        val sampleTrack = Track(
            id = "trk-1",
            title = "Temazo",
            credits = TrackCredits(
                lyricists = listOf("Ari"),
                producersOrTools = listOf("Comunidad ImArixu"),
            ),
            style = "Pop",
            eraId = "era-1",
            durationSec = 120,
            audioUrl = "https://example.com/a.mp3",
            coverUrl = "https://example.com/c.webp",
            releaseDate = "2026-12-11",
        )
        val filtered = CatalogSearchFilter.filterTracks(
            tracks = listOf(sampleTrack),
            selectedEraId = "../invalid",
        )
        assertTrue(filtered.isEmpty())
    }

    @Test
    fun libraryClearAllDoesNotResurrectDefaultsOnColdStart() = runTest {
        val storage = InMemoryKeyValueStorage()
        val prefs = LocalUserPreferences(storage)

        val firstSession = LibraryManager(localPreferences = prefs, autoHydrateSync = true)
        assertTrue(firstSession.state.value.favoriteTrackIds.isNotEmpty())
        firstSession.clearAllLocalData()
        assertTrue(firstSession.state.value.favoriteTrackIds.isEmpty())

        // Simulate next cold start with async hydration (as in Android/Web)
        val secondSession = LibraryManager(localPreferences = prefs, autoHydrateSync = false)
        secondSession.hydrate()
        assertTrue(secondSession.state.value.favoriteTrackIds.isEmpty())
        assertTrue(secondSession.state.value.savedPlaylistIds.isEmpty())
    }

    @Test
    fun configurePrivacyBeforeHydrationDoesNotOverwritePersistedFavorites() = runTest {
        val storage = InMemoryKeyValueStorage()
        val prefs = LocalUserPreferences(storage)

        val writer = LibraryManager(
            initialFavoriteTrackIds = setOf("trk-custom-fav"),
            initialSavedPlaylistIds = emptySet(),
            localPreferences = prefs,
            autoHydrateSync = true,
        )
        writer.toggleFavoriteTrack("trk-custom-second")

        // Simulate startup where configurePrivacy fires before hydrate completes
        val reader = LibraryManager(localPreferences = prefs, autoHydrateSync = false)
        reader.configurePrivacy(saveRecentHistory = false, persistFavoritesLocally = true)
        reader.hydrate()

        assertTrue("trk-custom-fav" in reader.state.value.favoriteTrackIds)
        assertTrue("trk-custom-second" in reader.state.value.favoriteTrackIds)
    }
}
