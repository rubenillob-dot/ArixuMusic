package com.imarixu.arixumusic.domain

import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryManager
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogSearchAndLibraryTest {

    private val repository = MockCatalogRepository()

    @Test
    fun searchFiltersByTitleLyricsAndLyricistsCaseInsensitively() = runTest {
        val tracks = repository.getCatalog().tracks

        val byTitle = CatalogSearchFilter.filterTracks(tracks, query = "cumbia")
        assertEquals(listOf("trk-cumbia-del-mod"), byTitle.map { it.id })

        val byLyrics = CatalogSearchFilter.filterTracks(tracks, query = "espada verde")
        assertEquals(listOf("trk-cumbia-del-mod"), byLyrics.map { it.id })

        val byLyricist = CatalogSearchFilter.filterTracks(tracks, query = "vegasynth")
        assertEquals(listOf("trk-pixel-y-neon"), byLyricist.map { it.id })
    }

    @Test
    fun filtersByEraAndStyleCanBeCombined() = runTest {
        val tracks = repository.getCatalog().tracks

        val byEra = CatalogSearchFilter.filterTracks(tracks, selectedEraId = "era-neon-madrugada")
        assertEquals(setOf("trk-cafe-a-las-tres", "trk-pixel-y-neon"), byEra.map { it.id }.toSet())

        val combined = CatalogSearchFilter.filterTracks(
            tracks = tracks,
            selectedEraId = "era-neon-madrugada",
            selectedStyle = "Lo-Fi Hip-Hop",
        )
        assertEquals(listOf("trk-cafe-a-las-tres"), combined.map { it.id })
    }

    @Test
    fun libraryManagerTogglesFavoriteTracksAndSavedPlaylists() {
        val library = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
        )

        assertFalse(library.isFavoriteTrack("trk-chat-en-llamas"))
        library.toggleFavoriteTrack("trk-chat-en-llamas")
        assertTrue(library.isFavoriteTrack("trk-chat-en-llamas"))
        library.toggleFavoriteTrack("trk-chat-en-llamas")
        assertFalse(library.isFavoriteTrack("trk-chat-en-llamas"))

        assertFalse(library.isSavedPlaylist("pl-esenciales-imarixu"))
        library.toggleSavedPlaylist("pl-esenciales-imarixu")
        assertTrue(library.isSavedPlaylist("pl-esenciales-imarixu"))
        library.toggleSavedPlaylist("pl-esenciales-imarixu")
        assertFalse(library.isSavedPlaylist("pl-esenciales-imarixu"))
    }
}
