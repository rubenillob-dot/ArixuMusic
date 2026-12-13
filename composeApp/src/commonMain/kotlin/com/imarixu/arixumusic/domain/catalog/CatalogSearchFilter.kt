package com.imarixu.arixumusic.domain.catalog

import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track

/**
 * Lógica pura de filtrado, búsqueda instantánea y agrupación del catálogo,
 * desacoplada de la capa de UI para facilitar pruebas unitarias.
 */
object CatalogSearchFilter {

    /**
     * Filtra pistas por consulta instantánea (título, letra o `credits.lyricists`)
     * y filtros opcionales por `eraId` y `style`.
     */
    fun filterTracks(
        tracks: List<Track>,
        query: String = "",
        selectedEraId: String? = null,
        selectedStyle: String? = null,
    ): List<Track> {
        val normalizedQuery = InputSanitizer.sanitizeSearchQuery(query).trim().lowercase()
        val safeEraId = if (selectedEraId != null) {
            InputSanitizer.sanitizeIdentifier(selectedEraId) ?: return emptyList()
        } else {
            null
        }
        val safeStyle = selectedStyle?.let { InputSanitizer.sanitizeText(it, maxLength = 80) }?.ifBlank { null }
        return tracks.filter { track ->
            val matchesEra = safeEraId == null || track.eraId == safeEraId
            val matchesStyle = safeStyle == null || track.style.equals(safeStyle, ignoreCase = true)
            val matchesQuery = normalizedQuery.isEmpty() ||
                track.title.lowercase().contains(normalizedQuery) ||
                (track.lyrics?.lowercase()?.contains(normalizedQuery) == true) ||
                track.credits.lyricists.any { lyricist ->
                    lyricist.lowercase().contains(normalizedQuery)
                }

            matchesEra && matchesStyle && matchesQuery
        }
    }

    /** Devuelve los estilos únicos disponibles en el catálogo ordenados alfabéticamente. */
    fun availableStyles(tracks: List<Track>): List<String> =
        tracks.map { it.style }.distinct().sorted()

    /** Ordena novedades priorizando pistas destacadas (`isFeatured`) y fecha de lanzamiento reciente. */
    fun latestReleases(tracks: List<Track>): List<Track> =
        tracks.sortedWith(
            compareByDescending<Track> { it.isFeatured }
                .thenByDescending { it.releaseDate },
        )

    /** Resuelve la playlist destacada del catálogo, con respaldo a la primera disponible. */
    fun featuredPlaylist(catalog: Catalog): Playlist? =
        catalog.featuredPlaylistId?.let { featuredId ->
            catalog.playlists.firstOrNull { it.id == featuredId }
        } ?: catalog.playlists.firstOrNull()

    /** Resuelve las pistas ordenadas pertenecientes a una [Playlist]. */
    fun resolvePlaylistTracks(catalog: Catalog, playlist: Playlist): List<Track> {
        val tracksById = catalog.tracks.associateBy { it.id }
        return playlist.trackIds.mapNotNull { tracksById[it] }
    }
}
