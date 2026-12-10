package com.imarixu.arixumusic.ui.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex

@Immutable
data class EraPlaylistGroup(
    val era: Era,
    val accentColor: Color,
    val playlists: List<Playlist>,
)

/**
 * Proyección inmutable precalculada del [Catalog] para evitar ordenaciones, búsquedas O(N),
 * parseo de colores hexadecimales y resolución de playlists repetidos dentro de los composables.
 */
@Immutable
data class CatalogUiModel(
    val catalog: Catalog,
    val erasById: Map<String, Era>,
    val eraAccentColors: Map<String, Color>,
    val tracksById: Map<String, Track>,
    val featuredPlaylist: Playlist?,
    val latestTracks: List<Track>,
    val availableStyles: List<String>,
    val playlistsByEra: List<EraPlaylistGroup>,
    val playlistTracksById: Map<String, List<Track>>,
) {
    fun accentForEra(eraId: String?): Color =
        eraId?.let { eraAccentColors[it] } ?: ArixuColors.AccentDefault

    fun tracksForPlaylist(playlistId: String): List<Track> =
        playlistTracksById[playlistId].orEmpty()

    companion object {
        fun from(catalog: Catalog): CatalogUiModel {
            val erasById = catalog.eras.associateBy { it.id }
            val eraAccentColors = catalog.eras.associate { era ->
                era.id to parseAccentHex(era.accentHex)
            }
            val tracksById = catalog.tracks.associateBy { it.id }
            val playlistTracksById = catalog.playlists.associate { playlist ->
                playlist.id to playlist.trackIds.mapNotNull { tracksById[it] }
            }
            val playlistsByEra = catalog.eras.mapNotNull { era ->
                val eraPlaylists = catalog.playlists.filter { it.eraId == era.id }
                if (eraPlaylists.isNotEmpty()) {
                    EraPlaylistGroup(
                        era = era,
                        accentColor = eraAccentColors[era.id] ?: ArixuColors.AccentDefault,
                        playlists = eraPlaylists,
                    )
                } else {
                    null
                }
            }

            return CatalogUiModel(
                catalog = catalog,
                erasById = erasById,
                eraAccentColors = eraAccentColors,
                tracksById = tracksById,
                featuredPlaylist = CatalogSearchFilter.featuredPlaylist(catalog),
                latestTracks = CatalogSearchFilter.latestReleases(catalog.tracks),
                availableStyles = CatalogSearchFilter.availableStyles(catalog.tracks),
                playlistsByEra = playlistsByEra,
                playlistTracksById = playlistTracksById,
            )
        }
    }
}
