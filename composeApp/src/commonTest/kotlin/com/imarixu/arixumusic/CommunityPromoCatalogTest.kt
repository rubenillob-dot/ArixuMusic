package com.imarixu.arixumusic

import com.imarixu.arixumusic.core.ImArixuLinks
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.domain.lyrics.LyricsTimelineParser
import com.imarixu.arixumusic.ui.components.player.CommunityPromoCatalog
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CommunityPromoCatalogTest {

    @Test
    fun catalogContainsAllElevenOfficialPromoCardsWithUniqueIds() {
        val ads = CommunityPromoCatalog.ALL_ADS
        assertEquals(11, ads.size)
        assertEquals(ads.size, ads.map { it.id }.toSet().size)
        assertTrue(ads.all { it.title.isNotBlank() && it.badge.isNotBlank() && it.actionLabel.isNotBlank() })
    }

    @Test
    fun allPromoTargetUrlsPassStrictHttpsSecurityValidation() {
        for (ad in CommunityPromoCatalog.ALL_ADS) {
            assertTrue(
                UrlSecurityValidator.isSafeExternalLink(ad.targetUrl),
                "La URL promocional de '${ad.id}' debe ser HTTPS y pertenecer a la lista blanca: ${ad.targetUrl}",
            )
        }
    }

    @Test
    fun fortniteVariantsProvideOfficialCreatorCodeArixu() {
        val fortniteAds = CommunityPromoCatalog.ALL_ADS.filter { it.id.startsWith("fortnite_code_arixu") }
        assertEquals(2, fortniteAds.size)
        assertTrue(fortniteAds.all { it.copyCode == ImArixuLinks.CREATOR_CODE })
        assertEquals(
            "https://www.fortnite.com/item-shop?creator-code=ARIXU",
            ImArixuLinks.EPIC_GAMES_STORE_URL,
        )
        assertTrue(fortniteAds.all { it.targetUrl == ImArixuLinks.EPIC_GAMES_STORE_URL })
    }

    @Test
    fun includesPrimeCardAndAllEightOfficialSocialPlatforms() {
        val ids = CommunityPromoCatalog.ALL_ADS.map { it.id }.toSet()
        val expected = setOf(
            "twitch_prime_free",
            "fortnite_code_arixu_1",
            "fortnite_code_arixu_2",
            "social_twitch",
            "social_kick",
            "social_youtube",
            "social_instagram",
            "social_tiktok",
            "social_discord",
            "social_whatsapp",
            "social_soloto",
        )
        assertEquals(expected, ids)
    }

    @Test
    fun indexRotationWrapsSafelyWithinBounds() {
        val total = CommunityPromoCatalog.ALL_ADS.size
        assertEquals(0, CommunityPromoCatalog.nextIndex(total - 1))
        assertEquals(total - 1, CommunityPromoCatalog.previousIndex(0))

        val sampleTrackIds = listOf("track-001", "temazo-simba", "", "id-con-hash-negativo-999999999")
        for (trackId in sampleTrackIds) {
            val idx = CommunityPromoCatalog.initialIndexForTrack(trackId)
            assertTrue(idx in 0 until total, "Índice fuera de rango para '$trackId': $idx")
        }
    }

    @Test
    fun randomSelectionNeverRepeatsImmediatelyAndCoversVariety() {
        val total = CommunityPromoCatalog.ALL_ADS.size
        val seededRandom = Random(seed = 2026)
        var current = CommunityPromoCatalog.randomIndex(random = seededRandom)
        val seen = mutableSetOf(current)

        repeat(80) {
            val next = CommunityPromoCatalog.randomIndex(
                excludingIndex = current,
                random = seededRandom,
            )
            assertTrue(next in 0 until total, "Índice aleatorio fuera de rango: $next")
            assertNotEquals(current, next, "No debe repetir inmediatamente la misma tarjeta")
            seen += next
            current = next
        }

        assertTrue(seen.size >= 8, "La selección aleatoria debe repartirse entre las tarjetas del pack (vistas=${seen.size})")
    }

    @Test
    fun autoPromoDisplaysOnlyWhenTrackHasNoSingableLyricsAndWasNotDismissed() {
        assertFalse(LyricsTimelineParser.hasSingableLyrics(null))
        assertFalse(LyricsTimelineParser.hasSingableLyrics("   \n  "))
        assertFalse(LyricsTimelineParser.hasSingableLyrics("[Intro]\n[Instrumental]"))
        assertTrue(LyricsTimelineParser.hasSingableLyrics("[Intro]\nCódigo Arixu en la tienda"))

        // Sin letra y sin cerrar: muestra el anuncio automáticamente
        assertTrue(
            CommunityPromoCatalog.shouldShowAutoPromoInLyrics(
                hasSingableLyrics = false,
                dismissedForCurrentTrack = false,
            ),
        )
        // Sin letra pero cerrado con X para esta pista: muestra el estado editorial sin letra
        assertFalse(
            CommunityPromoCatalog.shouldShowAutoPromoInLyrics(
                hasSingableLyrics = false,
                dismissedForCurrentTrack = true,
            ),
        )
        // Con letra disponible: nunca muestra anuncio automático
        assertFalse(
            CommunityPromoCatalog.shouldShowAutoPromoInLyrics(
                hasSingableLyrics = true,
                dismissedForCurrentTrack = false,
            ),
        )
    }
}
