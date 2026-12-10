package com.imarixu.arixumusic.domain.repository

import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track

/**
 * Fuente de datos del catálogo comunitario de ArixuMusic.
 */
interface CatalogRepository {
    suspend fun getCatalog(): Catalog
    suspend fun getTrackById(trackId: String): Track?
    suspend fun getPlaylistById(playlistId: String): Playlist?
    suspend fun getTracksByEra(eraId: String): List<Track>
}
