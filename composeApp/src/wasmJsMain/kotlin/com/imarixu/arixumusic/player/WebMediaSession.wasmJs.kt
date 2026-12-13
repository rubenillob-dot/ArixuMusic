@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.imarixu.arixumusic.player

import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.domain.player.PlayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private fun registerWasmMediaSessionHandlers(
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Double) -> Unit,
): Unit = js(
    """
    {
        if (typeof navigator !== 'undefined' && 'mediaSession' in navigator) {
            const ms = navigator.mediaSession;
            const safeSet = (action, handler) => {
                try { ms.setActionHandler(action, handler); } catch (e) {}
            };
            safeSet('play', () => onPlay());
            safeSet('pause', () => onPause());
            safeSet('previoustrack', () => onPrev());
            safeSet('nexttrack', () => onNext());
            safeSet('seekto', (details) => {
                if (details && typeof details.seekTime === 'number' && isFinite(details.seekTime)) {
                    onSeekTo(details.seekTime);
                }
            });
        }
    }
    """
)

private fun updateWasmMediaSessionMetadata(
    title: String,
    artist: String,
    album: String,
    artworkUrl: String,
): Unit = js(
    """
    {
        if (typeof navigator !== 'undefined' && 'mediaSession' in navigator && typeof MediaMetadata !== 'undefined') {
            try {
                const artwork = artworkUrl ? [{ src: artworkUrl }] : [];
                navigator.mediaSession.metadata = new MediaMetadata({
                    title: title,
                    artist: artist,
                    album: album,
                    artwork: artwork
                });
            } catch (e) {}
        }
    }
    """
)

private fun updateWasmMediaSessionPlaybackState(state: String): Unit = js(
    """
    {
        if (typeof navigator !== 'undefined' && 'mediaSession' in navigator) {
            try { navigator.mediaSession.playbackState = state; } catch (e) {}
        }
    }
    """
)

private fun updateWasmMediaSessionPosition(durationSec: Double, positionSec: Double): Unit = js(
    """
    {
        if (typeof navigator !== 'undefined' && 'mediaSession' in navigator) {
            const ms = navigator.mediaSession;
            if (typeof ms.setPositionState === 'function' && isFinite(durationSec) && durationSec > 0) {
                const clamped = Math.max(0, Math.min(positionSec, durationSec));
                try {
                    ms.setPositionState({
                        duration: durationSec,
                        playbackRate: 1.0,
                        position: clamped
                    });
                } catch (e) {}
            }
        }
    }
    """
)

internal actual fun bindWebMediaSession(
    playerManager: PlayerManager,
    scope: CoroutineScope,
) {
    registerWasmMediaSessionHandlers(
        onPlay = { playerManager.play() },
        onPause = { playerManager.pause() },
        onPrev = { playerManager.previous() },
        onNext = { playerManager.next() },
        onSeekTo = { seekTimeSec -> playerManager.seekTo((seekTimeSec * 1_000.0).toLong()) },
    )

    scope.launch {
        playerManager.metaState
            .map { it.currentTrack to it.isPlaying }
            .distinctUntilChanged()
            .collect { (track, isPlaying) ->
                if (track != null) {
                    val artist = track.credits.lyricists
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString(", ")
                        ?: "Comunidad ImArixu"
                    val artwork = UrlSecurityValidator.sanitizeMediaUrl(track.coverUrl) ?: "./icons/icon-512.png"
                    updateWasmMediaSessionMetadata(
                        title = track.title,
                        artist = artist,
                        album = track.credits.featuredIn ?: "ArixuMusic",
                        artworkUrl = artwork,
                    )
                    updateWasmMediaSessionPlaybackState(if (isPlaying) "playing" else "paused")
                } else {
                    updateWasmMediaSessionPlaybackState("none")
                }
            }
    }

    scope.launch {
        playerManager.progressState
            .map { (it.durationMs / 1_000L) to (it.progressMs / 1_000L) }
            .distinctUntilChanged()
            .collect { (durationSec, positionSec) ->
                if (durationSec > 0L) {
                    updateWasmMediaSessionPosition(
                        durationSec = durationSec.toDouble(),
                        positionSec = positionSec.toDouble(),
                    )
                }
            }
    }
}
