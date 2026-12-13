package com.imarixu.arixumusic.player

import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.domain.player.PlayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Suppress("UNUSED_PARAMETER")
private fun registerJsMediaSessionHandlers(
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Double) -> Unit,
) {
    js(
        """
        (function() {
            if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
            var ms = navigator.mediaSession;
            function safeSet(action, handler) {
                try { ms.setActionHandler(action, handler); } catch (e) {}
            }
            safeSet('play', function() { onPlay(); });
            safeSet('pause', function() { onPause(); });
            safeSet('previoustrack', function() { onPrev(); });
            safeSet('nexttrack', function() { onNext(); });
            safeSet('seekto', function(details) {
                if (details && typeof details.seekTime === 'number' && isFinite(details.seekTime)) {
                    onSeekTo(details.seekTime);
                }
            });
        })();
        """
    )
}

@Suppress("UNUSED_PARAMETER")
private fun updateJsMediaSessionMetadata(
    title: String,
    artist: String,
    album: String,
    artworkUrl: String,
) {
    js(
        """
        (function() {
            if (typeof navigator === 'undefined' || !('mediaSession' in navigator) || typeof MediaMetadata === 'undefined') return;
            try {
                var artwork = artworkUrl ? [{ src: artworkUrl }] : [];
                navigator.mediaSession.metadata = new MediaMetadata({
                    title: title,
                    artist: artist,
                    album: album,
                    artwork: artwork
                });
            } catch (e) {}
        })();
        """
    )
}

@Suppress("UNUSED_PARAMETER")
private fun updateJsMediaSessionPlaybackState(state: String) {
    js(
        """
        (function() {
            if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
            try { navigator.mediaSession.playbackState = state; } catch (e) {}
        })();
        """
    )
}

@Suppress("UNUSED_PARAMETER")
private fun updateJsMediaSessionPosition(durationSec: Double, positionSec: Double) {
    js(
        """
        (function() {
            if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
            var ms = navigator.mediaSession;
            if (typeof ms.setPositionState !== 'function') return;
            if (!isFinite(durationSec) || durationSec <= 0) return;
            var clamped = Math.max(0, Math.min(positionSec, durationSec));
            try {
                ms.setPositionState({
                    duration: durationSec,
                    playbackRate: 1.0,
                    position: clamped
                });
            } catch (e) {}
        })();
        """
    )
}

internal actual fun bindWebMediaSession(
    playerManager: PlayerManager,
    scope: CoroutineScope,
) {
    registerJsMediaSessionHandlers(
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
                    updateJsMediaSessionMetadata(
                        title = track.title,
                        artist = artist,
                        album = track.credits.featuredIn ?: "ArixuMusic",
                        artworkUrl = artwork,
                    )
                    updateJsMediaSessionPlaybackState(if (isPlaying) "playing" else "paused")
                } else {
                    updateJsMediaSessionPlaybackState("none")
                }
            }
    }

    // Sincroniza la barra de tiempo de la pantalla de bloqueo cada segundo redondeado
    scope.launch {
        playerManager.progressState
            .map { (it.durationMs / 1_000L) to (it.progressMs / 1_000L) }
            .distinctUntilChanged()
            .collect { (durationSec, positionSec) ->
                if (durationSec > 0L) {
                    updateJsMediaSessionPosition(
                        durationSec = durationSec.toDouble(),
                        positionSec = positionSec.toDouble(),
                    )
                }
            }
    }
}
