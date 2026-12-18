package com.imarixu.arixumusic.domain.lyrics

import com.imarixu.arixumusic.data.repository.GeneratedCommunityCatalog
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LyricsTimelineTest {

    @Test
    fun parsesLrcTimestampsAndTracksActiveLineAccurately() {
        val rawLrc = """
            [ti:Temazo de prueba]
            [ar:Comunidad ImArixu]
            [offset:500]
            [00:05.00] Primera línea del directo
            [00:12.50][00:25.00] Coro repetido del chat
            [00:18.00] Segunda línea del verso
        """.trimIndent()

        val timeline = LyricsTimelineParser.parse(
            rawLyrics = rawLrc,
            durationMs = 40_000L,
        )

        assertEquals(LyricsSyncMode.TIMED_LRC, timeline.syncMode)
        assertEquals(4, timeline.totalLyricLines)

        val lines = timeline.items.filterIsInstance<LyricsItem.LyricLine>()
        assertEquals(listOf(5_500L, 13_000L, 18_500L, 25_500L), lines.map { it.startMs })

        // Antes del primer timestamp LRC no hay línea activa todavía
        assertEquals(-1, timeline.findActiveItemIndex(2_000L))
        assertEquals(0, timeline.findActiveItemIndex(5_500L))
        assertEquals(1, timeline.findActiveItemIndex(15_000L))
        assertEquals(2, timeline.findActiveItemIndex(20_000L))
        assertEquals(3, timeline.findActiveItemIndex(30_000L))

        assertEquals(LyricLineState.PAST, timeline.stateForItem(itemIndex = 0, activeItemIndex = 2))
        assertEquals(LyricLineState.ACTIVE, timeline.stateForItem(itemIndex = 2, activeItemIndex = 2))
        assertEquals(LyricLineState.UPCOMING, timeline.stateForItem(itemIndex = 3, activeItemIndex = 2))
    }

    @Test
    fun estimatesMonotonicTimelineForPlainLyricsWithoutTimestamps() {
        val rawPlain = """
            [Intro]
            Arixu en directo empieza el show

            [Coro]
            Código Arixu en la tienda de Fortnite
            El chat entero cantando al compás
        """.trimIndent()

        val timeline = LyricsTimelineParser.parse(
            rawLyrics = rawPlain,
            durationMs = 0L,
            fallbackDurationSec = 90,
        )

        assertEquals(LyricsSyncMode.ESTIMATED, timeline.syncMode)
        assertEquals(3, timeline.totalLyricLines)

        val lyricItems = timeline.items.filterIsInstance<LyricsItem.LyricLine>()
        assertEquals(3, lyricItems.size)
        assertTrue(lyricItems[0].startMs < lyricItems[1].startMs)
        assertTrue(lyricItems[1].startMs < lyricItems[2].startMs)
        assertTrue(lyricItems.last().endMs <= 90_000L)

        // En 0ms selecciona suavemente la primera línea cantable para guiar la vista
        val firstLyricIndex = timeline.items.indexOfFirst { it is LyricsItem.LyricLine }
        assertEquals(firstLyricIndex, timeline.findActiveItemIndex(0L))

        // Al final de la pista apunta a la última línea
        val lastLyricIndex = timeline.items.indexOfLast { it is LyricsItem.LyricLine }
        assertEquals(lastLyricIndex, timeline.findActiveItemIndex(89_000L))
    }

    @Test
    fun handlesNullOrBlankLyricsSafely() {
        val emptyTimeline = LyricsTimelineParser.parse(
            rawLyrics = "   \n  ",
            durationMs = 120_000L,
        )
        assertTrue(emptyTimeline.isEmpty)
        assertEquals(-1, emptyTimeline.findActiveItemIndex(30_000L))
    }

    @Test
    fun parsesTimedBlockLyricsWithPriorityOverPlainEstimation() {
        val rawBlocks = """
            [00:10.00] [Verso 1]
            Primera línea corta
            Segunda línea bastante más larga y densa para comprobar el reparto

            [00:30.00] [Coro]
            Coro del canal explotando sin parar
            Código Arixu en la tienda de Fortnite
        """.trimIndent()

        val timeline = LyricsTimelineParser.parse(
            rawLyrics = rawBlocks,
            durationMs = 50_000L,
        )

        assertEquals(LyricsSyncMode.TIMED_BLOCKS, timeline.syncMode)
        assertEquals(4, timeline.totalLyricLines)

        val lines = timeline.items.filterIsInstance<LyricsItem.LyricLine>()
        assertEquals(10_000L, lines[0].startMs)
        assertTrue(lines[1].startMs in 10_001L..29_999L)
        assertEquals(30_000L, lines[2].startMs)
        assertTrue(lines[3].startMs in 30_001L..49_999L)

        // La línea larga debe recibir más tiempo que la línea corta dentro del mismo bloque
        val shortDuration = lines[0].endMs - lines[0].startMs
        val longDuration = lines[1].endMs - lines[1].startMs
        assertTrue(longDuration > shortDuration)

        // Antes del primer bloque marcado no hay línea activa
        assertEquals(-1, timeline.findActiveItemIndex(4_000L))
        assertEquals(timeline.items.indexOf(lines[0]), timeline.findActiveItemIndex(10_000L))
        assertEquals(timeline.items.indexOf(lines[2]), timeline.findActiveItemIndex(30_000L))
    }

    @Test
    fun appliesConfigurableLyricOffsetAndScrollAnticipation() {
        val rawLrc = """
            [00:10.00] Línea uno
            [00:20.00] Línea dos
        """.trimIndent()

        val timeline = LyricsTimelineParser.parse(rawLyrics = rawLrc, durationMs = 35_000L)

        // Sin offset: a los 19.7s sigue activa la línea 0
        assertEquals(0, timeline.findActiveItemIndex(19_700L, lyricOffsetMs = 0L))

        // Con offset positivo (+500ms): adelanta el resaltado y activa la línea 1 a los 19.7s
        assertEquals(1, timeline.findActiveItemIndex(19_700L, lyricOffsetMs = 500L))

        // Con offset negativo (-500ms): atrasa el resaltado; a los 20.2s sigue activa la línea 0
        assertEquals(0, timeline.findActiveItemIndex(20_200L, lyricOffsetMs = -500L))

        // Con antelación de scroll (260ms): prepara el scroll hacia línea 1 a los 19.76s mientras el resaltado espera a 20.0s
        assertEquals(0, timeline.findActiveItemIndex(19_760L, lyricOffsetMs = 0L, anticipationMs = 0L))
        assertEquals(1, timeline.findActiveItemIndex(19_760L, lyricOffsetMs = 0L, anticipationMs = 260L))

        // Al pulsar una línea con offset +500ms, el seek compensa para caer justo en esa línea
        assertEquals(19_500L, LyricsSyncClock.seekPositionForLine(lineStartMs = 20_000L, lyricOffsetMs = 500L, durationMs = 35_000L))
    }

    @Test
    fun weightsPlainLyricsByDensityInstrumentalBreaksAndRepetitionsWithoutClampingLongBars() {
        val rawPlain = """
            [Verso 1]
            Ey
            Esta es una barra mucho más larga con varias palabras, pausas respiratorias y densidad real para que no se desfase el resto de la canción (x2)

            [Break]

            [Coro]
            Código Arixu sonando en el chat
        """.trimIndent()

        val timeline = LyricsTimelineParser.parse(
            rawLyrics = rawPlain,
            durationMs = 120_000L,
        )

        assertEquals(LyricsSyncMode.ESTIMATED, timeline.syncMode)
        val lines = timeline.items.filterIsInstance<LyricsItem.LyricLine>()
        assertEquals(3, lines.size)

        // Sin [Intro] explícito reserva una entrada instrumental significativa antes de la primera voz
        assertTrue(lines[0].startMs >= 2_400L)

        // El verso largo repetido (x2) debe recibir mucho más tiempo que el ad-lib "Ey"
        val shortDur = lines[0].endMs - lines[0].startMs
        val longDur = lines[1].endMs - lines[1].startMs
        assertTrue(longDur > shortDur * 3L)

        // El [Break] instrumental entre verso 1 y coro deja un respiro real entre lines[1].endMs y lines[2].startMs
        assertTrue(lines[2].startMs - lines[1].endMs >= 2_500L)
    }

    @Test
    fun interpolatedClockAdvancesOnlyWhilePlayingAndResetsOnTrackSwitch() {
        val playingProgress = PlaybackProgressState(
            progressMs = 10_000L,
            durationMs = 60_000L,
            trackId = "trk-a",
            isPlaying = true,
            isBuffering = false,
            updatedAtMonotonicMs = 1_000L,
        )

        // Avanza suavemente entre ticks
        assertEquals(
            10_240L,
            LyricsSyncClock.interpolatedPositionMs(
                progress = playingProgress,
                nowMonotonicMs = 1_240L,
                expectedTrackId = "trk-a",
            ),
        )

        // Acota extrapolación si no llegan ticks nuevos (evita derrapes)
        assertEquals(
            10_000L + LyricsSyncClock.DEFAULT_MAX_EXTRAPOLATION_MS,
            LyricsSyncClock.interpolatedPositionMs(
                progress = playingProgress,
                nowMonotonicMs = 5_000L,
                expectedTrackId = "trk-a",
            ),
        )

        // Congela en pausa o buffering
        assertEquals(
            10_000L,
            LyricsSyncClock.interpolatedPositionMs(
                progress = playingProgress.copy(isPlaying = false),
                nowMonotonicMs = 1_300L,
                expectedTrackId = "trk-a",
            ),
        )
        assertEquals(
            10_000L,
            LyricsSyncClock.interpolatedPositionMs(
                progress = playingProgress.copy(isBuffering = true),
                nowMonotonicMs = 1_300L,
                expectedTrackId = "trk-a",
            ),
        )

        // Ignora progreso residual de la pista anterior al cambiar de canción
        assertEquals(
            0L,
            LyricsSyncClock.interpolatedPositionMs(
                progress = playingProgress,
                nowMonotonicMs = 1_200L,
                expectedTrackId = "trk-b",
            ),
        )

        // Respeta el tope de durationMs
        assertEquals(
            60_000L,
            LyricsSyncClock.interpolatedPositionMs(
                progress = playingProgress.copy(progressMs = 59_850L),
                nowMonotonicMs = 1_350L,
                expectedTrackId = "trk-a",
            ),
        )
    }

    @Test
    fun parsesAllCatalogLyricsWithoutErrorsAndMaintainsMonotonicOrder() {
        val catalog = GeneratedCommunityCatalog.catalog
        val tracksWithLyrics = catalog.tracks.filter { !it.lyrics.isNullOrBlank() }
        assertTrue(tracksWithLyrics.isNotEmpty())

        tracksWithLyrics.forEach { track ->
            val timeline = LyricsTimelineParser.parse(
                rawLyrics = track.lyrics,
                durationMs = track.durationSec * 1_000L,
                fallbackDurationSec = track.durationSec,
            )
            assertTrue(timeline.totalLyricLines > 0, "Track ${track.id} debe generar líneas cantables")
            val lines = timeline.items.filterIsInstance<LyricsItem.LyricLine>()
            for (i in 1 until lines.size) {
                assertTrue(
                    lines[i].startMs >= lines[i - 1].startMs,
                    "Track ${track.id} debe mantener startMs monotónico en línea $i",
                )
            }
            assertTrue(
                lines.last().endMs <= track.durationSec * 1_000L,
                "Track ${track.id} no debe superar su duración total",
            )
        }
    }

    @Test
    fun communityMixesDiversifyCollageCoversAcrossPlaylists() {
        val uiModel = CatalogUiModel.from(GeneratedCommunityCatalog.catalog)
        val esenciales = uiModel.communityMixes.first { it.playlist.id == "pl-esenciales-imarixu" }
        val operacionTemazo = uiModel.communityMixes.first { it.playlist.id == "pl-operacion-temazo" }

        assertTrue(esenciales.collageCoverUrls.isNotEmpty())
        assertTrue(operacionTemazo.collageCoverUrls.isNotEmpty())
        assertNotEquals(
            esenciales.collageCoverUrls,
            operacionTemazo.collageCoverUrls,
            "Los mixes consecutivos no deben repetir exactamente el mismo trío de miniaturas",
        )
    }
}
