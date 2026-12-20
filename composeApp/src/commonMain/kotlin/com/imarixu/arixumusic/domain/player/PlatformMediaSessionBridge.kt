package com.imarixu.arixumusic.domain.player

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import kotlinx.coroutines.CoroutineScope

/**
 * Manejador multiplataforma de la sesión multimedia nativa (Android Media3, iOS MediaPlayer y Web MediaSession).
 * Permite liberar observadores y callbacks sin fugas al cerrar el ciclo de vida del reproductor.
 */
interface PlatformMediaSessionBridge {
    fun dispose()
}

/**
 * Instantánea inmutable y sanitizada de metadatos + estado de transporte lista para publicar
 * en las sesiones multimedia nativas (notificación Android, Centro de Control iOS, PWA Web).
 */
@Immutable
data class MediaSessionMetadataSnapshot(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val canSkipPrevious: Boolean,
    val canSkipNext: Boolean,
)

/**
 * Construye una instantánea segura para los controles del sistema a partir del estado reactivo
 * de [PlayerManager]. Devuelve `null` si no hay ninguna pista activa.
 */
fun buildMediaSessionMetadataSnapshot(
    meta: PlaybackMetaState,
    progress: PlaybackProgressState,
): MediaSessionMetadataSnapshot? {
    val track = meta.currentTrack ?: return null
    val artist = track.credits.lyricists
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .joinToString(", ")
        .ifBlank { "Comunidad ImArixu" }
    val album = track.credits.featuredIn
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: track.style.trim().ifBlank { "ArixuMusic" }
    val durationMs = when {
        progress.trackId == track.id && progress.durationMs > 0L -> progress.durationMs
        track.durationSec > 0 -> track.durationSec * 1_000L
        else -> 0L
    }
    val rawPos = if (progress.trackId == track.id) progress.progressMs.coerceAtLeast(0L) else 0L
    val clampedPos = if (durationMs > 0L) rawPos.coerceAtMost(durationMs) else rawPos
    return MediaSessionMetadataSnapshot(
        trackId = track.id,
        title = track.title,
        artist = artist,
        album = album,
        artworkUrl = UrlSecurityValidator.sanitizeMediaUrl(track.coverUrl),
        durationMs = durationMs,
        positionMs = clampedPos,
        isPlaying = meta.isPlaying,
        canSkipPrevious = meta.canSkipPrevious,
        canSkipNext = meta.canSkipNext,
    )
}

/**
 * Conecta [PlayerManager] con los controles multimedia nativos de la plataforma activa:
 * - **Android (`androidMain`)**: puente con `ArixuPlaybackService` / Media3 `MediaSession`.
 * - **iOS (`iosMain`)**: `MPNowPlayingInfoCenter` + `MPRemoteCommandCenter`.
 * - **Web (`webMain`)**: `navigator.mediaSession`.
 */
expect fun bindPlatformMediaSession(
    playerManager: PlayerManager,
    scope: CoroutineScope,
): PlatformMediaSessionBridge
