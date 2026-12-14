package com.imarixu.arixumusic.core.security

import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.model.TrackCredits
import kotlinx.serialization.json.Json

/**
 * Validador y sanitizador estricto del esquema de [Catalog] proveniente de red o caché local.
 *
 * - Usa [StrictCatalogJson] con `ignoreUnknownKeys = false` y `isLenient = false` para rechazar
 *   campos desconocidos, tipos manipulados o JSON malformado en respuestas remotas.
 * - Verifica límites de tamaño/colecciones, integridad referencial, identificadores seguros,
 *   URLs HTTPS válidas y textos saneados frente a XSS/control chars.
 */
object CatalogValidator {

    const val MAX_CATALOG_BYTES: Int = 2 * 1024 * 1024 // 2 MB
    const val MAX_ERAS: Int = 50
    const val MAX_PLAYLISTS: Int = 100
    const val MAX_TRACKS: Int = 500
    const val MAX_DURATION_SEC: Int = 86_400 // 24h

    /**
     * Pistas retiradas permanentemente del catálogo: se bloquean tanto en respuestas remotas
     * (GitHub / espejo Supabase) como en cualquier caché local previa o enlace directo.
     */
    val BLOCKED_TRACK_IDS: Set<String> = setOf(
        "trk-ot-el-brillo-de-la-calle",
    )

    private val BLOCKED_TRACK_TITLES_NORMALIZED: Set<String> = setOf(
        "el brillo de la calle",
    )

    private val BLOCKED_MEDIA_SLUGS: Set<String> = setOf(
        "ot-el-brillo-de-la-calle",
    )

    fun isBlockedTrackId(trackId: String?): Boolean {
        val normalized = trackId?.trim()?.lowercase() ?: return false
        return normalized in BLOCKED_TRACK_IDS
    }

    fun isBlockedTrack(
        id: String,
        title: String,
        audioUrl: String,
        coverUrl: String = "",
    ): Boolean {
        if (id.trim().lowercase() in BLOCKED_TRACK_IDS) return true
        if (title.trim().lowercase() in BLOCKED_TRACK_TITLES_NORMALIZED) return true
        val lowerAudio = audioUrl.lowercase()
        val lowerCover = coverUrl.lowercase()
        return BLOCKED_MEDIA_SLUGS.any { slug ->
            lowerAudio.contains(slug) || lowerCover.contains(slug)
        }
    }

    /**
     * Instancia estricta de `kotlinx.serialization` para deserializar `catalogo.json` remoto:
     * rechaza campos no declarados en el modelo y sintaxis no estándar.
     */
    val StrictCatalogJson: Json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        coerceInputValues = false
        explicitNulls = false
    }

    /**
     * Instancia segura para almacenamiento local interno (permite compatibilidad futura de campos
     * opcionales sin modo laxo).
     */
    val SafeLocalJson: Json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        coerceInputValues = false
        explicitNulls = false
    }

    /**
     * Decodifica y valida de forma estricta un payload JSON remoto de catálogo.
     * Lanza [SafeUserMessageException] si el esquema, tamaño o contenido no es válido.
     */
    fun decodeAndValidateRemote(
        rawBytes: ByteArray,
        allowLocalDevHttp: Boolean = false,
        json: Json = StrictCatalogJson,
    ): Catalog {
        if (rawBytes.isEmpty()) {
            throw SafeUserMessageException("El catálogo remoto llegó vacío. Inténtalo de nuevo.")
        }
        if (rawBytes.size > MAX_CATALOG_BYTES) {
            throw SafeUserMessageException("El catálogo remoto excede el tamaño máximo permitido.")
        }

        val rawBody = runCatching { rawBytes.decodeToString(throwOnInvalidSequence = true) }
            .getOrElse {
                throw SafeUserMessageException("El formato del catálogo remoto no es válido.", it)
            }

        val parsed = runCatching { json.decodeFromString(Catalog.serializer(), rawBody) }
            .getOrElse {
                throw SafeUserMessageException(
                    "El catálogo remoto tiene un formato incompatible o corrupto.",
                    it,
                )
            }

        return validateAndSanitize(parsed, allowLocalDevHttp = allowLocalDevHttp)
    }

    /**
     * Valida y sanea un [Catalog] completo garantizando invariantes de seguridad e integridad.
     */
    fun validateAndSanitize(
        catalog: Catalog,
        allowLocalDevHttp: Boolean = false,
    ): Catalog {
        if (catalog.version < 1) {
            throw SafeUserMessageException("La versión del catálogo remoto no es válida.")
        }

        val sanitizedEras = sanitizeEras(catalog.eras)
        val validEraIds = sanitizedEras.map { it.id }.toSet()

        val sanitizedTracks = sanitizeTracks(
            tracks = catalog.tracks,
            validEraIds = validEraIds,
            allowLocalDevHttp = allowLocalDevHttp,
        )
        if (sanitizedTracks.isEmpty()) {
            throw SafeUserMessageException("El catálogo remoto no contiene pistas válidas y seguras.")
        }

        val validTrackIds = sanitizedTracks.map { it.id }.toSet()
        val sanitizedPlaylists = sanitizePlaylists(
            playlists = catalog.playlists,
            validEraIds = validEraIds,
            validTrackIds = validTrackIds,
            allowLocalDevHttp = allowLocalDevHttp,
        )

        val validPlaylistIds = sanitizedPlaylists.map { it.id }.toSet()
        val safeFeaturedPlaylistId = InputSanitizer.sanitizeIdentifier(catalog.featuredPlaylistId)
            ?.takeIf { it in validPlaylistIds }

        val safeUpdatedAt = InputSanitizer.sanitizeText(
            raw = catalog.updatedAt,
            maxLength = 64,
        )

        return Catalog(
            version = catalog.version,
            updatedAt = safeUpdatedAt,
            featuredPlaylistId = safeFeaturedPlaylistId,
            eras = sanitizedEras,
            playlists = sanitizedPlaylists,
            tracks = sanitizedTracks,
        )
    }

    private fun sanitizeEras(eras: List<Era>): List<Era> {
        val seenIds = hashSetOf<String>()
        return eras
            .asSequence()
            .take(MAX_ERAS)
            .mapNotNull { era ->
                val id = InputSanitizer.sanitizeIdentifier(era.id) ?: return@mapNotNull null
                if (!seenIds.add(id)) return@mapNotNull null
                val name = InputSanitizer.sanitizeText(era.name, maxLength = 80)
                if (name.isBlank()) return@mapNotNull null
                Era(
                    id = id,
                    name = name,
                    description = InputSanitizer.sanitizeText(
                        era.description,
                        maxLength = InputSanitizer.MAX_MEDIUM_TEXT_LENGTH,
                    ),
                    accentHex = InputSanitizer.sanitizeHexColor(era.accentHex),
                )
            }
            .toList()
    }

    private fun sanitizeTracks(
        tracks: List<Track>,
        validEraIds: Set<String>,
        allowLocalDevHttp: Boolean,
    ): List<Track> {
        val seenIds = hashSetOf<String>()
        return tracks
            .asSequence()
            .take(MAX_TRACKS)
            .mapNotNull { track ->
                val id = InputSanitizer.sanitizeIdentifier(track.id) ?: return@mapNotNull null
                if (!seenIds.add(id)) return@mapNotNull null

                val title = InputSanitizer.sanitizeText(track.title, maxLength = InputSanitizer.MAX_SHORT_TEXT_LENGTH)
                if (title.isBlank()) return@mapNotNull null

                val safeAudioUrl = UrlSecurityValidator.sanitizeMediaUrl(
                    rawUrl = track.audioUrl,
                    allowLocalDevHttp = allowLocalDevHttp,
                ) ?: return@mapNotNull null

                val safeCoverUrl = UrlSecurityValidator.sanitizeMediaUrl(
                    rawUrl = track.coverUrl,
                    allowLocalDevHttp = allowLocalDevHttp,
                ).orEmpty()

                if (isBlockedTrack(id = id, title = title, audioUrl = safeAudioUrl, coverUrl = safeCoverUrl)) {
                    return@mapNotNull null
                }

                val eraId = InputSanitizer.sanitizeIdentifier(track.eraId)
                    ?.takeIf { validEraIds.isEmpty() || it in validEraIds }
                    ?: validEraIds.firstOrNull()
                    ?: return@mapNotNull null

                val sanitizedCredits = TrackCredits(
                    lyricists = track.credits.lyricists
                        .asSequence()
                        .take(12)
                        .map { InputSanitizer.sanitizeText(it, maxLength = 80) }
                        .filter { it.isNotBlank() }
                        .toList(),
                    producersOrTools = track.credits.producersOrTools
                        .asSequence()
                        .take(12)
                        .map { InputSanitizer.sanitizeText(it, maxLength = 80) }
                        .filter { it.isNotBlank() }
                        .toList(),
                    featuredIn = track.credits.featuredIn
                        ?.let { InputSanitizer.sanitizeText(it, maxLength = 120) }
                        ?.ifBlank { null },
                )

                val safeLyrics = track.lyrics
                    ?.let {
                        InputSanitizer.sanitizeText(
                            raw = it,
                            maxLength = InputSanitizer.MAX_LYRICS_LENGTH,
                            preserveNewlines = true,
                        )
                    }
                    ?.ifBlank { null }

                val safeLoreNote = track.loreNote
                    ?.let { InputSanitizer.sanitizeText(it, maxLength = InputSanitizer.MAX_MEDIUM_TEXT_LENGTH) }
                    ?.ifBlank { null }

                Track(
                    id = id,
                    title = title,
                    credits = sanitizedCredits,
                    style = InputSanitizer.sanitizeText(track.style, maxLength = 80).ifBlank { "Comunidad" },
                    eraId = eraId,
                    durationSec = track.durationSec.coerceIn(0, MAX_DURATION_SEC),
                    audioUrl = safeAudioUrl,
                    coverUrl = safeCoverUrl,
                    lyrics = safeLyrics,
                    loreNote = safeLoreNote,
                    releaseDate = InputSanitizer.sanitizeText(track.releaseDate, maxLength = 32),
                    isFeatured = track.isFeatured,
                )
            }
            .toList()
    }

    private fun sanitizePlaylists(
        playlists: List<Playlist>,
        validEraIds: Set<String>,
        validTrackIds: Set<String>,
        allowLocalDevHttp: Boolean,
    ): List<Playlist> {
        val seenIds = hashSetOf<String>()
        return playlists
            .asSequence()
            .take(MAX_PLAYLISTS)
            .mapNotNull { playlist ->
                val id = InputSanitizer.sanitizeIdentifier(playlist.id) ?: return@mapNotNull null
                if (!seenIds.add(id)) return@mapNotNull null
                val title = InputSanitizer.sanitizeText(playlist.title, maxLength = 120)
                if (title.isBlank()) return@mapNotNull null

                val eraId = InputSanitizer.sanitizeIdentifier(playlist.eraId)
                    ?.takeIf { validEraIds.isEmpty() || it in validEraIds }
                    ?: validEraIds.firstOrNull()
                    ?: return@mapNotNull null

                val safeCoverUrl = UrlSecurityValidator.sanitizeMediaUrl(
                    rawUrl = playlist.coverUrl,
                    allowLocalDevHttp = allowLocalDevHttp,
                ).orEmpty()

                val safeTrackIds = playlist.trackIds
                    .asSequence()
                    .take(MAX_TRACKS)
                    .mapNotNull(InputSanitizer::sanitizeIdentifier)
                    .filter { it in validTrackIds }
                    .distinct()
                    .toList()

                Playlist(
                    id = id,
                    title = title,
                    subtitle = InputSanitizer.sanitizeText(playlist.subtitle, maxLength = 240),
                    coverUrl = safeCoverUrl,
                    eraId = eraId,
                    trackIds = safeTrackIds,
                )
            }
            .toList()
    }
}
