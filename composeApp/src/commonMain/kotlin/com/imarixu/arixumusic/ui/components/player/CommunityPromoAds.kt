package com.imarixu.arixumusic.ui.components.player

import androidx.compose.runtime.Immutable
import arixumusic.composeapp.generated.resources.Res
import arixumusic.composeapp.generated.resources.ad_fortnite_code_arixu_1
import arixumusic.composeapp.generated.resources.ad_fortnite_code_arixu_2
import arixumusic.composeapp.generated.resources.ad_social_discord
import arixumusic.composeapp.generated.resources.ad_social_instagram
import arixumusic.composeapp.generated.resources.ad_social_kick
import arixumusic.composeapp.generated.resources.ad_social_soloto
import arixumusic.composeapp.generated.resources.ad_social_tiktok
import arixumusic.composeapp.generated.resources.ad_social_twitch
import arixumusic.composeapp.generated.resources.ad_social_whatsapp
import arixumusic.composeapp.generated.resources.ad_social_youtube
import arixumusic.composeapp.generated.resources.ad_twitch_prime_free
import com.imarixu.arixumusic.core.ImArixuLinks
import kotlin.random.Random
import org.jetbrains.compose.resources.DrawableResource

/**
 * Tarjeta visual tipo mini-anuncio de apoyo a la comunidad de ImArixu para mostrarse
 * dentro del reproductor / vista de letra con cierre rápido `X` sin interrumpir el audio.
 */
@Immutable
data class CommunityPromoAd(
    val id: String,
    val title: String,
    val badge: String,
    val drawable: DrawableResource,
    val targetUrl: String,
    val actionLabel: String,
    val accentHex: String,
    val copyCode: String? = null,
)

/**
 * Catálogo centralizado de las 11 tarjetas promocionales oficiales de la comunidad:
 * - Suscripción gratuita con Amazon Prime en Twitch (`/imarixu`).
 * - 2 variantes del código de creador `ARIXU` en Fortnite / Epic Games.
 * - 8 tarjetas dedicadas a cada red social y comunidad oficial de ImArixu.
 */
object CommunityPromoCatalog {

    val ALL_ADS: List<CommunityPromoAd> = listOf(
        CommunityPromoAd(
            id = "twitch_prime_free",
            title = "Suscríbete gratis con Amazon Prime en Twitch /imarixu",
            badge = "TWITCH · PRIME",
            drawable = Res.drawable.ad_twitch_prime_free,
            targetUrl = ImArixuLinks.TWITCH_URL,
            actionLabel = "Ir a Twitch",
            accentHex = "#9146FF",
        ),
        CommunityPromoAd(
            id = "fortnite_code_arixu_1",
            title = "Usa el código ARIXU en la tienda de Fortnite",
            badge = "CÓDIGO ARIXU",
            drawable = Res.drawable.ad_fortnite_code_arixu_1,
            targetUrl = ImArixuLinks.EPIC_GAMES_STORE_URL,
            actionLabel = "Abrir tienda",
            accentHex = "#EC4899",
            copyCode = ImArixuLinks.CREATOR_CODE,
        ),
        CommunityPromoAd(
            id = "fortnite_code_arixu_2",
            title = "Apoya a la comunidad Arixulitos con el código ARIXU",
            badge = "ARIXULITOS · ARIXU",
            drawable = Res.drawable.ad_fortnite_code_arixu_2,
            targetUrl = ImArixuLinks.EPIC_GAMES_STORE_URL,
            actionLabel = "Abrir tienda",
            accentHex = "#A855F7",
            copyCode = ImArixuLinks.CREATOR_CODE,
        ),
        CommunityPromoAd(
            id = "social_twitch",
            title = "Vive el directo en Twitch /imarixu",
            badge = "TWITCH",
            drawable = Res.drawable.ad_social_twitch,
            targetUrl = ImArixuLinks.TWITCH_URL,
            actionLabel = "Abrir Twitch",
            accentHex = "#9146FF",
        ),
        CommunityPromoAd(
            id = "social_kick",
            title = "Sigue los streams de ImArixu en Kick",
            badge = "KICK",
            drawable = Res.drawable.ad_social_kick,
            targetUrl = ImArixuLinks.KICK_URL,
            actionLabel = "Abrir Kick",
            accentHex = "#53FC18",
        ),
        CommunityPromoAd(
            id = "social_youtube",
            title = "Suscríbete a @imarixu en YouTube",
            badge = "YOUTUBE",
            drawable = Res.drawable.ad_social_youtube,
            targetUrl = ImArixuLinks.YOUTUBE_URL,
            actionLabel = "Abrir YouTube",
            accentHex = "#FF0033",
        ),
        CommunityPromoAd(
            id = "social_instagram",
            title = "Sigue a @imarixu_ en Instagram",
            badge = "INSTAGRAM",
            drawable = Res.drawable.ad_social_instagram,
            targetUrl = ImArixuLinks.INSTAGRAM_URL,
            actionLabel = "Abrir Instagram",
            accentHex = "#E1306C",
        ),
        CommunityPromoAd(
            id = "social_tiktok",
            title = "Clips rápidos y tendencias de @imarixu_ en TikTok",
            badge = "TIKTOK",
            drawable = Res.drawable.ad_social_tiktok,
            targetUrl = ImArixuLinks.TIKTOK_URL,
            actionLabel = "Abrir TikTok",
            accentHex = "#00D4E5",
        ),
        CommunityPromoAd(
            id = "social_discord",
            title = "Únete al Discord de la comunidad Arixulitos",
            badge = "DISCORD",
            drawable = Res.drawable.ad_social_discord,
            targetUrl = ImArixuLinks.DISCORD_URL,
            actionLabel = "Unirse a Discord",
            accentHex = "#5865F2",
        ),
        CommunityPromoAd(
            id = "social_whatsapp",
            title = "Canal oficial de WhatsApp de ImArixu",
            badge = "WHATSAPP",
            drawable = Res.drawable.ad_social_whatsapp,
            targetUrl = ImArixuLinks.WHATSAPP_CHANNEL_URL,
            actionLabel = "Abrir canal",
            accentHex = "#25D366",
        ),
        CommunityPromoAd(
            id = "social_soloto",
            title = "Todas las redes oficiales de ImArixu en Solo.to",
            badge = "SOLO.TO",
            drawable = Res.drawable.ad_social_soloto,
            targetUrl = ImArixuLinks.SOLOTO_URL,
            actionLabel = "Abrir Solo.to",
            accentHex = "#38BDF8",
        ),
    )

    /**
     * Selecciona una tarjeta al azar evitando repetir inmediatamente la anterior ([excludingIndex]).
     */
    fun randomIndex(
        excludingIndex: Int? = null,
        random: Random = Random.Default,
    ): Int {
        val total = ALL_ADS.size
        if (total <= 1) return 0
        if (excludingIndex != null && excludingIndex in 0 until total) {
            val pick = random.nextInt(total - 1)
            return if (pick >= excludingIndex) pick + 1 else pick
        }
        return random.nextInt(total)
    }

    /**
     * Selecciona de forma determinista y segura la tarjeta inicial asociada a una pista.
     */
    fun initialIndexForTrack(trackId: String): Int {
        if (ALL_ADS.isEmpty()) return 0
        val positiveHash = trackId.hashCode() and Int.MAX_VALUE
        return positiveHash % ALL_ADS.size
    }

    fun nextIndex(currentIndex: Int): Int {
        if (ALL_ADS.isEmpty()) return 0
        return (currentIndex + 1).mod(ALL_ADS.size)
    }

    fun previousIndex(currentIndex: Int): Int {
        if (ALL_ADS.isEmpty()) return 0
        return (currentIndex - 1).mod(ALL_ADS.size)
    }

    fun adAt(index: Int): CommunityPromoAd {
        val safeIndex = index.mod(ALL_ADS.size)
        return ALL_ADS[safeIndex]
    }

    /**
     * Determina si debe mostrarse automáticamente el mini-anuncio comunitario dentro de la vista
     * de letras: únicamente cuando la pista no tiene letra cantable y el usuario no lo ha cerrado
     * con `X` para esa pista.
     */
    fun shouldShowAutoPromoInLyrics(
        hasSingableLyrics: Boolean,
        dismissedForCurrentTrack: Boolean,
    ): Boolean = !hasSingableLyrics && !dismissedForCurrentTrack
}
