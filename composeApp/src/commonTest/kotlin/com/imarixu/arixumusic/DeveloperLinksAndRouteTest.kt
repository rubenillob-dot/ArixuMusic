package com.imarixu.arixumusic

import com.imarixu.arixumusic.core.AppLinks
import com.imarixu.arixumusic.core.SocialPlatform
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.ui.navigation.ArixuNavigationTarget
import com.imarixu.arixumusic.ui.navigation.ArixuOverlayRoute
import com.imarixu.arixumusic.ui.navigation.ArixuRouter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DeveloperLinksAndRouteTest {

    @Test
    fun developerLinksContainVerifiedGithubAndInstagramProfiles() {
        assertEquals("Rubén", AppLinks.DEVELOPER_NAME)
        assertEquals("@rubenillob-dot", AppLinks.DEVELOPER_GITHUB_HANDLE)
        assertEquals("https://github.com/rubenillob-dot", AppLinks.DEVELOPER_GITHUB_URL)
        assertEquals("@rubencillo.04", AppLinks.DEVELOPER_INSTAGRAM_HANDLE)
        assertEquals("https://www.instagram.com/rubencillo.04", AppLinks.DEVELOPER_INSTAGRAM_URL)

        val links = AppLinks.DEVELOPER_SOCIAL_LINKS
        assertEquals(2, links.size)
        assertEquals(
            setOf(SocialPlatform.GITHUB, SocialPlatform.INSTAGRAM),
            links.map { it.platformType }.toSet(),
        )

        for (link in links) {
            assertTrue(
                UrlSecurityValidator.isSafeExternalLink(link.url),
                "El enlace del desarrollador '${link.platform}' debe superar UrlSecurityValidator: ${link.url}",
            )
            assertTrue(link.handle.startsWith("@"))
            assertTrue(link.actionLabel.isNotBlank())
        }
    }

    @Test
    fun routerResolvesDeveloperAliasesSafely() {
        val validAliases = listOf("#/desarrollador", "/developer", "dev", "DESARROLLADOR")
        for (raw in validAliases) {
            val resolved = ArixuRouter.resolveRoute(raw)
            val overlay = assertIs<ArixuNavigationTarget.Overlay>(resolved)
            assertEquals(ArixuOverlayRoute.Developer, overlay.route)
        }

        val unknownNested = ArixuRouter.resolveRoute("#/developer/extra")
        val nestedOverlay = assertIs<ArixuNavigationTarget.Overlay>(unknownNested)
        assertIs<ArixuOverlayRoute.NotFound>(nestedOverlay.route)
    }
}
