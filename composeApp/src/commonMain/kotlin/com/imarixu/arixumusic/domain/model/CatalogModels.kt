package com.imarixu.arixumusic.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * Raíz inmutable del catálogo comunitario de ArixuMusic.
 */
@Immutable
@Serializable
data class Catalog(
    val version: Int,
    val updatedAt: String,
    val featuredPlaylistId: String? = null,
    val eras: List<Era>,
    val playlists: List<Playlist>,
    val tracks: List<Track>,
)

/**
 * Etapa o arco temático de la comunidad de ImArixu.
 */
@Immutable
@Serializable
data class Era(
    val id: String,
    val name: String,
    val description: String,
    val accentHex: String,
)

/**
 * Colección curada de pistas perteneciente a una era concreta.
 */
@Immutable
@Serializable
data class Playlist(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val eraId: String,
    val trackIds: List<String>,
)

/**
 * Créditos creativos y contexto comunitario de una pista.
 */
@Immutable
@Serializable
data class TrackCredits(
    val lyricists: List<String>,
    val producersOrTools: List<String>,
    val featuredIn: String? = null,
)

/**
 * Pista musical comunitaria dentro del catálogo de ArixuMusic.
 */
@Immutable
@Serializable
data class Track(
    val id: String,
    val title: String,
    val credits: TrackCredits,
    val style: String,
    val eraId: String,
    val durationSec: Int,
    val audioUrl: String,
    val coverUrl: String,
    val lyrics: String? = null,
    val loreNote: String? = null,
    val releaseDate: String,
    val isFeatured: Boolean = false,
)
