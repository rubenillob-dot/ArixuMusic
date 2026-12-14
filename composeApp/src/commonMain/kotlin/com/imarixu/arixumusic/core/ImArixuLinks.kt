package com.imarixu.arixumusic.core

import androidx.compose.runtime.Immutable

/**
 * Plataforma social o hub oficial soportado en la sección de comunidad de ImArixu.
 */
enum class SocialPlatform {
    TWITCH,
    KICK,
    YOUTUBE,
    INSTAGRAM,
    TIKTOK,
    DISCORD,
    WHATSAPP,
    SOLOTO,
    GITHUB,
}

/**
 * Elemento de red social o enlace oficial de ImArixu.
 */
@Immutable
data class SocialLinkItem(
    val id: String,
    val platform: String,
    val subtitle: String,
    val url: String,
    val accentHex: String,
    val platformType: SocialPlatform,
)

/**
 * Constantes centralizadas del canal de Twitch de ImArixu, código de creador `ARIXU`
 * y enlaces oficiales de comunidad y redes sociales.
 */
object ImArixuLinks {
    const val STREAMER_NAME: String = "Ariadna («Ari»)"
    const val STREAMER_HANDLE: String = "ImArixu"
    const val STREAMER_LOCATION: String = "Alicante, España"
    const val COMMUNITY_NAME: String = "Arixulitos"

    const val CREATOR_CODE: String = "ARIXU"
    const val EPIC_GAMES_STORE_URL: String =
        "https://www.fortnite.com/item-shop?creator-code=$CREATOR_CODE"

    const val TWITCH_URL: String = "https://www.twitch.tv/imarixu"
    const val KICK_URL: String = "https://kick.com/imarixu"
    const val YOUTUBE_URL: String = "https://www.youtube.com/@imarixu"
    const val INSTAGRAM_URL: String = "https://www.instagram.com/imarixu_"
    const val TIKTOK_URL: String = "https://www.tiktok.com/@imarixu_"
    const val DISCORD_URL: String = "https://discord.gg/Mnnwahbtd3"
    const val WHATSAPP_CHANNEL_URL: String = "https://www.whatsapp.com/channel/0029Vb3KBdF4inouPoFlVm1Z"
    const val SOLOTO_URL: String = "https://solo.to/imarixu"

    val OFFICIAL_SOCIAL_LINKS: List<SocialLinkItem> = listOf(
        SocialLinkItem(
            id = "twitch",
            platform = "Twitch",
            subtitle = "Directos · /imarixu",
            url = TWITCH_URL,
            accentHex = "#9146FF",
            platformType = SocialPlatform.TWITCH,
        ),
        SocialLinkItem(
            id = "kick",
            platform = "Kick",
            subtitle = "Streams · /imarixu",
            url = KICK_URL,
            accentHex = "#53FC18",
            platformType = SocialPlatform.KICK,
        ),
        SocialLinkItem(
            id = "youtube",
            platform = "YouTube",
            subtitle = "@imarixu",
            url = YOUTUBE_URL,
            accentHex = "#FF0033",
            platformType = SocialPlatform.YOUTUBE,
        ),
        SocialLinkItem(
            id = "instagram",
            platform = "Instagram",
            subtitle = "@imarixu_",
            url = INSTAGRAM_URL,
            accentHex = "#E1306C",
            platformType = SocialPlatform.INSTAGRAM,
        ),
        SocialLinkItem(
            id = "tiktok",
            platform = "TikTok",
            subtitle = "@imarixu_",
            url = TIKTOK_URL,
            accentHex = "#00D4E5",
            platformType = SocialPlatform.TIKTOK,
        ),
        SocialLinkItem(
            id = "discord",
            platform = "Discord",
            subtitle = "Comunidad Arixulitos",
            url = DISCORD_URL,
            accentHex = "#5865F2",
            platformType = SocialPlatform.DISCORD,
        ),
        SocialLinkItem(
            id = "whatsapp",
            platform = "WhatsApp",
            subtitle = "Canal oficial",
            url = WHATSAPP_CHANNEL_URL,
            accentHex = "#25D366",
            platformType = SocialPlatform.WHATSAPP,
        ),
        SocialLinkItem(
            id = "soloto",
            platform = "Solo.to",
            subtitle = "Hub de enlaces",
            url = SOLOTO_URL,
            accentHex = "#7C4DFF",
            platformType = SocialPlatform.SOLOTO,
        ),
    )
}
