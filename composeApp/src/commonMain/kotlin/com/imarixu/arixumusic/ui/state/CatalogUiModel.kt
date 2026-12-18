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
 * Modelo precalculado para las tarjetas cuadradas estilo "Daily Mix" de la comunidad.
 */
@Immutable
data class CommunityMixUi(
    val playlist: Playlist,
    val eraName: String,
    val accentColor: Color,
    val trackCount: Int,
    val collageCoverUrls: List<String>,
    val authorsSummary: String,
)

/**
 * Modelo precalculado para el carrusel circular de autores destacados de la comunidad.
 */
@Immutable
data class CommunityArtistUi(
    val name: String,
    val trackCount: Int,
    val coverUrl: String?,
    val accentColor: Color,
    val primaryEraName: String,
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
    val playlistsById: Map<String, Playlist>,
    val featuredPlaylist: Playlist?,
    val latestTracks: List<Track>,
    val availableStyles: List<String>,
    val playlistsByEra: List<EraPlaylistGroup>,
    val playlistTracksById: Map<String, List<Track>>,
    val communityMixes: List<CommunityMixUi>,
    val communityArtists: List<CommunityArtistUi>,
    val featuredEra: Era?,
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
            val playlistsById = catalog.playlists.associateBy { it.id }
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

            val usedMixLeadCovers = mutableSetOf<String>()
            val usedMixCollageCovers = mutableSetOf<String>()
            val communityMixes = catalog.playlists.mapIndexed { mixIndex, playlist ->
                val tracks = playlistTracksById[playlist.id].orEmpty()
                val accent = playlist.eraId?.let { eraAccentColors[it] } ?: ArixuColors.AccentCommunity
                val eraName = playlist.eraId?.let { erasById[it]?.name } ?: "Comunidad"
                val trackCovers = tracks
                    .mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }
                    .distinct()
                val playlistCover = playlist.coverUrl.takeIf(String::isNotBlank)
                val allCandidateCovers = buildList {
                    // Alterna punto de partida y prioriza portadas aún no vistas para evitar collages repetitivos
                    if (trackCovers.isNotEmpty()) {
                        val rotated = if (mixIndex > 0 && trackCovers.size > 1) {
                            val shift = (mixIndex * 2) % trackCovers.size
                            trackCovers.drop(shift) + trackCovers.take(shift)
                        } else {
                            trackCovers
                        }
                        val unseenFirst = rotated.filter { it !in usedMixCollageCovers }
                        val alreadySeen = rotated.filter { it in usedMixCollageCovers }
                        addAll(unseenFirst)
                        addAll(alreadySeen)
                    }
                    if (playlistCover != null && playlistCover !in this) {
                        if (playlistCover !in usedMixLeadCovers && isEmpty()) {
                            add(0, playlistCover)
                        } else {
                            add(playlistCover)
                        }
                    }
                }.distinct()

                val collageCovers = allCandidateCovers.take(3)
                collageCovers.firstOrNull()?.let(usedMixLeadCovers::add)
                usedMixCollageCovers.addAll(collageCovers)
                val topAuthors = tracks
                    .flatMap { it.credits.lyricists }
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !it.equals("Comunidad ImArixu", ignoreCase = true) }
                    .distinct()
                val authorsSummary = when {
                    topAuthors.size > 3 -> "${topAuthors.take(3).joinToString(", ")} y más"
                    topAuthors.isNotEmpty() -> topAuthors.joinToString(", ")
                    else -> playlist.subtitle
                }
                CommunityMixUi(
                    playlist = playlist,
                    eraName = eraName,
                    accentColor = accent,
                    trackCount = tracks.size,
                    collageCoverUrls = collageCovers,
                    authorsSummary = authorsSummary,
                )
            }

            // Agrupa autores reales por su nombre normalizado para el carrusel circular
            val groupedByAuthor = linkedMapOf<String, MutableList<Track>>()
            val displayNames = linkedMapOf<String, String>()
            for (track in catalog.tracks) {
                for (rawAuthor in track.credits.lyricists) {
                    val cleaned = rawAuthor.trim()
                    if (cleaned.isBlank() || cleaned.equals("Comunidad ImArixu", ignoreCase = true)) continue
                    val key = cleaned.lowercase()
                    if (key !in displayNames) {
                        displayNames[key] = cleaned
                    }
                    groupedByAuthor.getOrPut(key) { mutableListOf() }.add(track)
                }
            }

            val communityArtists = groupedByAuthor.entries
                .sortedWith(compareByDescending<Map.Entry<String, MutableList<Track>>> { it.value.size }.thenBy { it.key })
                .take(12)
                .map { (key, authorTracks) ->
                    val leadTrack = authorTracks.first()
                    val accent = eraAccentColors[leadTrack.eraId] ?: ArixuColors.AccentCommunity
                    val eraName = erasById[leadTrack.eraId]?.name ?: "Comunidad ImArixu"
                    CommunityArtistUi(
                        name = displayNames[key] ?: key,
                        trackCount = authorTracks.size,
                        coverUrl = authorTracks.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) },
                        accentColor = accent,
                        primaryEraName = eraName,
                    )
                }

            val featuredPlaylist = CatalogSearchFilter.featuredPlaylist(catalog)
            val featuredEra = featuredPlaylist?.eraId?.let { erasById[it] } ?: catalog.eras.firstOrNull()

            return CatalogUiModel(
                catalog = catalog,
                erasById = erasById,
                eraAccentColors = eraAccentColors,
                tracksById = tracksById,
                playlistsById = playlistsById,
                featuredPlaylist = featuredPlaylist,
                latestTracks = CatalogSearchFilter.latestReleases(catalog.tracks),
                availableStyles = CatalogSearchFilter.availableStyles(catalog.tracks),
                playlistsByEra = playlistsByEra,
                playlistTracksById = playlistTracksById,
                communityMixes = communityMixes,
                communityArtists = communityArtists,
                featuredEra = featuredEra,
            )
        }
    }
}
