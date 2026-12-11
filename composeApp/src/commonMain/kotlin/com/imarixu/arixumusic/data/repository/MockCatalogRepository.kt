package com.imarixu.arixumusic.data.repository

import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.repository.CatalogRepository

/**
 * Repositorio local/inicial en memoria respaldado por el catálogo comunitario real
 * extraído de `Musica Arixu` (`GeneratedCommunityCatalog`).
 *
 * Para actualizarlo cuando se añadan nuevas canciones, portadas o letras a `Musica Arixu`,
 * ejecuta `python scripts/sync_musica_arixu.py`.
 */
class MockCatalogRepository(
    private val catalog: Catalog = GeneratedCommunityCatalog.catalog,
) : CatalogRepository {

    override suspend fun getCatalog(): Catalog = catalog

    override suspend fun getTrackById(trackId: String): Track? =
        catalog.tracks.firstOrNull { it.id == trackId }

    override suspend fun getPlaylistById(playlistId: String): Playlist? =
        catalog.playlists.firstOrNull { it.id == playlistId }

    override suspend fun getTracksByEra(eraId: String): List<Track> =
        catalog.tracks.filter { it.eraId == eraId }
}
