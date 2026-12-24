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

        val byTitle = CatalogSearchFilter.filterTracks(tracks, query = "cortar papas")
        assertEquals(listOf("trk-ot-arixu-cortar-papas"), byTitle.map { it.id })

        val byLyrics = CatalogSearchFilter.filterTracks(tracks, query = "cortamos papas")
        assertEquals(listOf("trk-ot-arixu-cortar-papas"), byLyrics.map { it.id })

        val byLyricist = CatalogSearchFilter.filterTracks(tracks, query = "livingbenidorm")
        assertEquals(
            setOf(
                "trk-ot-xenodeformo-arixu",
                "trk-ba-livingbenidorm-living-the-king",
                "trk-ca-ey-arixu-livingbenidorm",
                "trk-otn-livingbenidorm-ticket-pirata",
            ),
            byLyricist.map { it.id }.toSet(),
        )
    }

    @Test
    fun filtersByEraAndStyleCanBeCombined() = runTest {
        val tracks = repository.getCatalog().tracks

        val byEra = CatalogSearchFilter.filterTracks(tracks, selectedEraId = "era-cumpleanos-arixu")
        assertEquals(5, byEra.size)
        assertTrue("trk-ca-aqui-seguimos-ari-rubenillo" in byEra.map { it.id })

        val combined = CatalogSearchFilter.filterTracks(
            tracks = tracks,
            selectedEraId = "era-batalla-arixulitos",
            selectedStyle = "Batalla / Rap",
        )
        assertEquals(11, combined.size)
        assertTrue("trk-ba-piyuyin-rip-living" in combined.map { it.id })

        val christmasEra = CatalogSearchFilter.filterTracks(
            tracks = tracks,
            selectedEraId = "era-operacion-temazo-navideno",
        )
        assertEquals(13, christmasEra.size)
        assertTrue("trk-otn-adri-sandok-rumbita-de-navidad" in christmasEra.map { it.id })
    }

    @Test
    fun libraryManagerTogglesFavoriteTracksAndSavedPlaylists() {
        val library = LibraryManager(
            initialFavoriteTrackIds = emptySet(),
            initialSavedPlaylistIds = emptySet(),
        )

        assertFalse(library.isFavoriteTrack("trk-ot-arixu-cortar-papas"))
        library.toggleFavoriteTrack("trk-ot-arixu-cortar-papas")
        assertTrue(library.isFavoriteTrack("trk-ot-arixu-cortar-papas"))
        library.toggleFavoriteTrack("trk-ot-arixu-cortar-papas")
        assertFalse(library.isFavoriteTrack("trk-ot-arixu-cortar-papas"))

        assertFalse(library.isSavedPlaylist("pl-esenciales-imarixu"))
        library.toggleSavedPlaylist("pl-esenciales-imarixu")
        assertTrue(library.isSavedPlaylist("pl-esenciales-imarixu"))
        library.toggleSavedPlaylist("pl-esenciales-imarixu")
        assertFalse(library.isSavedPlaylist("pl-esenciales-imarixu"))
    }
}
