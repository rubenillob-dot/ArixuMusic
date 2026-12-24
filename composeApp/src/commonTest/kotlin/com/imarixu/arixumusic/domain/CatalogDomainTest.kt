package com.imarixu.arixumusic.domain

import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.PlayerState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.ShuffleState
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CatalogDomainTest {

    private val repository = MockCatalogRepository()
    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    @Test
    fun catalogSerializesAndDeserializesRoundTrip() = runTest {
        val original = repository.getCatalog()
        val encoded = json.encodeToString(Catalog.serializer(), original)
        val decoded = json.decodeFromString(Catalog.serializer(), encoded)

        assertEquals(original, decoded)
        assertEquals(42, decoded.tracks.size)
        assertEquals(4, decoded.eras.size)
        assertEquals(5, decoded.playlists.size)
        assertNotNull(decoded.featuredPlaylistId)
        assertTrue(decoded.tracks.none { it.id == "trk-ot-el-brillo-de-la-calle" })
        assertTrue(decoded.tracks.none { it.title.equals("El brillo de la Calle", ignoreCase = true) })
        assertTrue(decoded.playlists.all { "trk-ot-el-brillo-de-la-calle" !in it.trackIds })
    }

    @Test
    fun mockCatalogReferencesAreConsistent() = runTest {
        val catalog = repository.getCatalog()
        val eraIds = catalog.eras.map { it.id }.toSet()
        val trackIds = catalog.tracks.map { it.id }.toSet()
        val playlistIds = catalog.playlists.map { it.id }.toSet()

        catalog.featuredPlaylistId?.let { featuredId ->
            assertTrue(featuredId in playlistIds, "featuredPlaylistId debe existir en playlists")
        }

        LibraryManager.DEFAULT_FAVORITE_TRACK_IDS.forEach { favId ->
            assertTrue(favId in trackIds, "Favorito por defecto $favId debe existir en tracks")
        }
        LibraryManager.DEFAULT_SAVED_PLAYLIST_IDS.forEach { plId ->
            assertTrue(plId in playlistIds, "Playlist guardada por defecto $plId debe existir en playlists")
        }

        catalog.tracks.forEach { track ->
            assertTrue(track.eraId in eraIds, "Track ${track.id} referencia era inexistente ${track.eraId}")
            assertTrue(track.durationSec > 0, "Track ${track.id} debe tener duración positiva")
            assertTrue(track.title.isNotBlank(), "Track ${track.id} debe tener título")
            assertTrue(track.audioUrl.isNotBlank(), "Track ${track.id} debe tener audioUrl")
            assertTrue(track.coverUrl.isNotBlank(), "Track ${track.id} debe tener coverUrl")
            assertNotNull(track.lyrics, "Track ${track.id} debe incluir letra sincronizada")
        }

        catalog.playlists.forEach { playlist ->
            assertTrue(playlist.eraId in eraIds, "Playlist ${playlist.id} referencia era inexistente ${playlist.eraId}")
            playlist.trackIds.forEach { tid ->
                assertTrue(tid in trackIds, "Playlist ${playlist.id} referencia track inexistente $tid")
            }
        }
    }

    @Test
    fun playerStateComputesProgressFractionSafely() = runTest {
        val emptyState = PlayerState()
        assertFalse(emptyState.hasActiveTrack)
        assertEquals(0f, emptyState.progressFraction)

        val firstTrack = repository.getCatalog().tracks.first()
        val activeState = PlayerState(
            currentTrack = firstTrack,
            queue = listOf(firstTrack),
            currentIndex = 0,
            isPlaying = true,
            progressMs = 50_000L,
            durationMs = 100_000L,
            repeatMode = RepeatMode.ALL,
            shuffleState = ShuffleState(isEnabled = true, shuffledTrackIds = listOf(firstTrack.id)),
        )
        assertTrue(activeState.hasActiveTrack)
        assertEquals(0.5f, activeState.progressFraction)
    }
}
