package com.imarixu.arixumusic.domain.player

import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.model.TrackCredits
import com.imarixu.arixumusic.ui.components.MINI_PLAYER_WIDE_BREAKPOINT_DP
import com.imarixu.arixumusic.ui.components.MiniPlayerLayoutMode
import com.imarixu.arixumusic.ui.components.resolveMiniPlayerLayoutMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MiniPlayerAndMediaSessionTest {

    private fun sampleTracks(): List<Track> = listOf(
        Track(
            id = "trk-1",
            title = "Arixu en la casa",
            credits = TrackCredits(
                lyricists = listOf("Neeusgoomiiis"),
                producersOrTools = listOf("Comunidad ImArixu"),
                featuredIn = "Operación Temazo",
            ),
            style = "Operación Temazo",
            eraId = "era-operacion-temazo",
            durationSec = 121,
            audioUrl = "https://example.com/audio/1.mp3",
            coverUrl = "https://example.com/covers/1.webp",
            releaseDate = "2026-12-11",
        ),
        Track(
            id = "trk-2",
            title = "Aquí Seguimos, Ari (Feliz Cumpleaños)",
            credits = TrackCredits(
                lyricists = listOf("Rubenillo"),
                producersOrTools = listOf("Comunidad ImArixu"),
                featuredIn = "Cumpleaños de Arixu",
            ),
            style = "Homenaje / Cumpleaños",
            eraId = "era-cumpleanos-arixu",
            durationSec = 150,
            audioUrl = "https://example.com/audio/2.mp3",
            coverUrl = "https://example.com/covers/2.webp",
            releaseDate = "2026-12-11",
        ),
        Track(
            id = "trk-3",
            title = "RIP LiViNg",
            credits = TrackCredits(
                lyricists = emptyList(),
                producersOrTools = listOf("Comunidad ImArixu"),
                featuredIn = null,
            ),
            style = "Batalla / Rap",
            eraId = "era-batalla-arixulitos",
            durationSec = 98,
            audioUrl = "https://example.com/audio/3.mp3",
            coverUrl = "javascript:alert(1)",
            releaseDate = "2026-12-11",
        ),
    )

    @Test
    fun miniPlayerLayoutSwitchesBetweenCompactMobileAndWideSingleRow() {
        assertEquals(MiniPlayerLayoutMode.COMPACT_TWO_ROW, resolveMiniPlayerLayoutMode(360f))
        assertEquals(MiniPlayerLayoutMode.COMPACT_TWO_ROW, resolveMiniPlayerLayoutMode(412f))
        assertEquals(
            MiniPlayerLayoutMode.COMPACT_TWO_ROW,
            resolveMiniPlayerLayoutMode(MINI_PLAYER_WIDE_BREAKPOINT_DP - 1f),
        )
        assertEquals(
            MiniPlayerLayoutMode.WIDE_SINGLE_ROW,
            resolveMiniPlayerLayoutMode(MINI_PLAYER_WIDE_BREAKPOINT_DP),
        )
        assertEquals(MiniPlayerLayoutMode.WIDE_SINGLE_ROW, resolveMiniPlayerLayoutMode(720f))
        assertEquals(MiniPlayerLayoutMode.WIDE_SINGLE_ROW, resolveMiniPlayerLayoutMode(1280f))
    }

    @Test
    fun playbackMetaTracksSkipAvailabilityAcrossQueueRepeatAndShuffle() {
        val scope = TestScope()
        val fake = FakeAudioPlayerController()
        val manager = PlayerManager(
            controller = fake,
            scope = scope,
            random = Random(7),
        )
        val tracks = sampleTracks()

        // Cola vacía -> sin controles de salto
        assertFalse(manager.metaState.value.canSkipPrevious)
        assertFalse(manager.metaState.value.canSkipNext)

        // Cola de 1 pista -> anterior disponible (reiniciar), siguiente deshabilitado
        manager.playQueue(listOf(tracks.first()), startIndex = 0)
        assertTrue(manager.metaState.value.canSkipPrevious)
        assertFalse(manager.metaState.value.canSkipNext)

        // Cola de 3 pistas en inicio (Repeat OFF)
        manager.playQueue(tracks, startIndex = 0)
        assertTrue(manager.metaState.value.canSkipPrevious)
        assertTrue(manager.metaState.value.canSkipNext)
        assertEquals(0, manager.metaState.value.effectiveQueueIndex)
        assertEquals(3, manager.metaState.value.effectiveQueueSize)

        // Al llegar a la última pista con Repeat OFF, canSkipNext pasa a false
        manager.next()
        assertEquals("trk-2", manager.metaState.value.currentTrack?.id)
        manager.next()
        assertEquals("trk-3", manager.metaState.value.currentTrack?.id)
        assertFalse(manager.metaState.value.canSkipNext)

        // Al activar RepeatMode.ALL en la última pista, canSkipNext vuelve a true y da la vuelta
        manager.setRepeatMode(RepeatMode.ALL)
        assertTrue(manager.metaState.value.canSkipNext)
        manager.next()
        assertEquals("trk-1", manager.metaState.value.currentTrack?.id)

        // En modo aleatorio conserva la pista actual en índice efectivo 0 y permite avanzar
        manager.setRepeatMode(RepeatMode.OFF)
        manager.setShuffle(true)
        assertEquals("trk-1", manager.metaState.value.currentTrack?.id)
        assertEquals(0, manager.metaState.value.effectiveQueueIndex)
        assertTrue(manager.metaState.value.canSkipNext)

        manager.dispose()
    }

    @Test
    fun mediaSessionMetadataSnapshotSanitizesUrlsAppliesFallbacksAndClampsPosition() {
        val scope = TestScope()
        val fake = FakeAudioPlayerController()
        val manager = PlayerManager(controller = fake, scope = scope)
        val tracks = sampleTracks()

        // Sin pista activa -> null
        assertNull(buildMediaSessionMetadataSnapshot(manager.metaState.value, manager.progressState.value))

        // Pista con metadatos completos y portada HTTPS válida
        manager.playQueue(tracks, startIndex = 0)
        val snap1 = assertNotNull(
            buildMediaSessionMetadataSnapshot(
                meta = manager.metaState.value,
                progress = PlaybackProgressState(
                    progressMs = 45_000L,
                    durationMs = 121_000L,
                    trackId = "trk-1",
                    isPlaying = true,
                ),
            ),
        )
        assertEquals("Arixu en la casa", snap1.title)
        assertEquals("Neeusgoomiiis", snap1.artist)
        assertEquals("Operación Temazo", snap1.album)
        assertEquals("https://example.com/covers/1.webp", snap1.artworkUrl)
        assertEquals(45_000L, snap1.positionMs)
        assertEquals(121_000L, snap1.durationMs)
        assertTrue(snap1.canSkipPrevious)
        assertTrue(snap1.canSkipNext)

        // Pista sin letristas, sin featuredIn y con URL de portada maliciosa -> fallback seguro y posición acotada
        manager.playQueue(tracks, startIndex = 2)
        val snap3 = assertNotNull(
            buildMediaSessionMetadataSnapshot(
                meta = manager.metaState.value,
                progress = PlaybackProgressState(
                    progressMs = 999_000L,
                    durationMs = 98_000L,
                    trackId = "trk-3",
                    isPlaying = false,
                ),
            ),
        )
        assertEquals("Comunidad ImArixu", snap3.artist)
        assertEquals("Batalla / Rap", snap3.album)
        assertNull(snap3.artworkUrl)
        assertEquals(98_000L, snap3.positionMs)
        assertTrue(snap3.canSkipPrevious)
        assertFalse(snap3.canSkipNext)

        manager.dispose()
    }
}
