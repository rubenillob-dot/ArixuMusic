package com.imarixu.arixumusic.core

import androidx.compose.runtime.Immutable

/**
 * Perfil oficial del desarrollador de ArixuMusic en una plataforma externa.
 */
@Immutable
data class DeveloperSocialLink(
    val id: String,
    val platform: String,
    val handle: String,
    val subtitle: String,
    val url: String,
    val actionLabel: String,
    val accentHex: String,
    val platformType: SocialPlatform,
)

/**
 * Enlaces, créditos e identificadores públicos centralizados de ArixuMusic
 * y de su desarrollador técnico.
 */
object AppLinks {
    const val APP_NAME: String = "ArixuMusic"
    const val COMMUNITY_NAME: String = "ImArixu"
    const val DEVELOPER_NAME: String = "Rubén"
    const val DEVELOPER_ROLE: String = "Desarrollador y creador técnico"
    const val DEVELOPER_HANDLE: String = "@rubenillob-dot"
    const val DEVELOPER_GITHUB_HANDLE: String = "@rubenillob-dot"
    const val DEVELOPER_GITHUB_URL: String = "https://github.com/rubenillob-dot"
    const val DEVELOPER_INSTAGRAM_HANDLE: String = "@rubencillo.04"
    const val DEVELOPER_INSTAGRAM_URL: String = "https://www.instagram.com/rubencillo.04"

    val DEVELOPER_SOCIAL_LINKS: List<DeveloperSocialLink> = listOf(
        DeveloperSocialLink(
            id = "developer-github",
            platform = "GitHub",
            handle = DEVELOPER_GITHUB_HANDLE,
            subtitle = "Código fuente, proyectos y reporte de mejoras",
            url = DEVELOPER_GITHUB_URL,
            actionLabel = "Abrir GitHub",
            accentHex = "#8B5CF6",
            platformType = SocialPlatform.GITHUB,
        ),
        DeveloperSocialLink(
            id = "developer-instagram",
            platform = "Instagram",
            handle = DEVELOPER_INSTAGRAM_HANDLE,
            subtitle = "Perfil personal y contacto directo",
            url = DEVELOPER_INSTAGRAM_URL,
            actionLabel = "Abrir Instagram",
            accentHex = "#E1306C",
            platformType = SocialPlatform.INSTAGRAM,
        ),
    )
}
