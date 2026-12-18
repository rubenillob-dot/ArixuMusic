package com.imarixu.arixumusic.domain.lyrics

import com.imarixu.arixumusic.data.repository.GeneratedCommunityCatalog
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
