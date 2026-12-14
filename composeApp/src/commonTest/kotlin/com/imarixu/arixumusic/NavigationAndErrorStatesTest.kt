package com.imarixu.arixumusic

import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.model.TrackCredits
import com.imarixu.arixumusic.ui.components.ThemeToggleIconKind
import com.imarixu.arixumusic.ui.components.resolveFloatingTopActionsVisibility
import com.imarixu.arixumusic.ui.components.resolveThemeTogglePresentation
import com.imarixu.arixumusic.ui.navigation.ArixuNavigationTarget
import com.imarixu.arixumusic.ui.navigation.ArixuOverlayRoute
import com.imarixu.arixumusic.ui.navigation.ArixuRouter
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.navigation.NotFoundReason
import com.imarixu.arixumusic.ui.state.ConnectionErrorKind
import com.imarixu.arixumusic.ui.state.ConnectionErrorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationAndErrorStatesTest {

    @Test
    fun routerResolvesKnownTabsOverlaysPlaylistsAndTracks() {
        assertNull(ArixuRouter.resolveRoute(null))
        assertNull(ArixuRouter.resolveRoute(""))
        assertNull(ArixuRouter.resolveRoute("#/"))

        assertEquals(ArixuNavigationTarget.Tab(MainTab.HOME), ArixuRouter.resolveRoute("#/inicio"))
        assertEquals(ArixuNavigationTarget.Tab(MainTab.EXPLORE), ArixuRouter.resolveRoute("/explorar"))
        assertEquals(ArixuNavigationTarget.Tab(MainTab.LIBRARY), ArixuRouter.resolveRoute("biblioteca"))
        assertEquals(ArixuNavigationTarget.Overlay(ArixuOverlayRoute.Settings), ArixuRouter.resolveRoute("#/ajustes"))
        assertEquals(ArixuNavigationTarget.Overlay(ArixuOverlayRoute.Recents), ArixuRouter.resolveRoute("#/recientes"))
        assertEquals(ArixuNavigationTarget.Overlay(ArixuOverlayRoute.AboutImArixu), ArixuRouter.resolveRoute("#/acerca"))
        assertEquals(ArixuNavigationTarget.Overlay(ArixuOverlayRoute.Info), ArixuRouter.resolveRoute("#/info"))

        assertEquals(
            ArixuNavigationTarget.Overlay(ArixuOverlayRoute.PlaylistDetail("pl-operacion-temazo")),
            ArixuRouter.resolveRoute("#/playlist/pl-operacion-temazo"),
        )
        assertEquals(
            ArixuNavigationTarget.PlayTrack("trk-ot-arixu-en-la-casa"),
            ArixuRouter.resolveRoute("#/track/trk-ot-arixu-en-la-casa"),
        )
    }

    @Test
    fun routerRoutesUnknownOrMalformedDestinationsToSafe404() {
        val unknown = assertIs<ArixuNavigationTarget.Overlay>(ArixuRouter.resolveRoute("#/ruta-inexistente"))
        val notFound = assertIs<ArixuOverlayRoute.NotFound>(unknown.route)
        assertEquals(NotFoundReason.ROUTE_NOT_FOUND, notFound.reason)
        assertEquals("/ruta-inexistente", notFound.requestedContext)

        // Malicious or traversal paths must fall into 404 WITHOUT exposing raw payload context
        val maliciousRoutes = listOf(
            "#/../../etc/passwd",
            "#/javascript:alert(1)",
            "#/<script>alert(1)</script>",
            "#/admin/secret?token=abc123",
            "#/playlist/..%2fsecret",
        )
        maliciousRoutes.forEach { bad ->
            val resolved = assertIs<ArixuNavigationTarget.Overlay>(ArixuRouter.resolveRoute(bad))
            val nf = assertIs<ArixuOverlayRoute.NotFound>(resolved.route)
            assertNull(nf.requestedContext, "Malicious route context must be redacted for: $bad")
        }
    }

    @Test
    fun connectionErrorStateClassifiesAndRedactsTechnicalErrors() {
        val offline = ConnectionErrorState.fromSafeMessage("No se pudo descargar el catálogo. Comprueba tu conexión a internet.")
        assertEquals(ConnectionErrorKind.NO_CONNECTION, offline.kind)
        assertTrue(offline.title.isNotBlank())

        val timeout = ConnectionErrorState.fromSafeMessage("Se agotó el tiempo de espera del servidor.")
        assertEquals(ConnectionErrorKind.TIMEOUT, timeout.kind)

        val technicalLeak = ConnectionErrorState.fromSafeMessage(
            "java.net.SocketTimeoutException: https://internal.host/secret/catalogo.json",
        )
        assertEquals(ConnectionErrorState.DEFAULT_SAFE_MESSAGE, technicalLeak.message)
        assertFalse(technicalLeak.message.contains("SocketTimeoutException"))
        assertFalse(technicalLeak.message.contains("https://"))
    }

    @Test
    fun floatingTopActionsShowThemeToggleOnlyOnMainHomeAndSettingsOnAllViews() {
        val notReady = resolveFloatingTopActionsVisibility(
            isCatalogReady = false,
            selectedTab = MainTab.HOME,
            activeOverlay = null,
        )
        assertFalse(notReady.showSettingsButton)
        assertFalse(notReady.showThemeToggle)

        val homeMain = resolveFloatingTopActionsVisibility(
            isCatalogReady = true,
            selectedTab = MainTab.HOME,
            activeOverlay = null,
        )
        assertTrue(homeMain.showSettingsButton)
        assertTrue(homeMain.showThemeToggle)

        val secondaryTabs = listOf(MainTab.EXPLORE, MainTab.LIBRARY)
        secondaryTabs.forEach { tab ->
            val vis = resolveFloatingTopActionsVisibility(
                isCatalogReady = true,
                selectedTab = tab,
                activeOverlay = null,
            )
            assertTrue(vis.showSettingsButton, "Settings button must remain visible on tab $tab")
            assertFalse(vis.showThemeToggle, "Theme toggle must be hidden on tab $tab")
        }

        val overlayRoutes = listOf(
            ArixuOverlayRoute.PlaylistDetail("pl-operacion-temazo"),
            ArixuOverlayRoute.Settings,
            ArixuOverlayRoute.Recents,
            ArixuOverlayRoute.AboutImArixu,
            ArixuOverlayRoute.Info,
            ArixuOverlayRoute.Developer,
            ArixuOverlayRoute.NotFound(),
            ArixuOverlayRoute.ConnectionError(ConnectionErrorState.fromSafeMessage(null)),
        )
        overlayRoutes.forEach { overlay ->
            val vis = resolveFloatingTopActionsVisibility(
                isCatalogReady = true,
                selectedTab = MainTab.HOME,
                activeOverlay = overlay,
            )
            assertTrue(vis.showSettingsButton, "Settings button must remain visible on overlay $overlay")
            assertFalse(vis.showThemeToggle, "Theme toggle must be hidden on overlay $overlay")
        }
    }

    @Test
    fun themeTogglePresentationMatchesCurrentThemeAndSwitchAction() {
        val darkPresentation = resolveThemeTogglePresentation(isDarkTheme = true)
        assertEquals(ThemeToggleIconKind.MOON, darkPresentation.iconKind)
        assertTrue(darkPresentation.tooltipText.contains("oscuro", ignoreCase = true))
        assertTrue(darkPresentation.tooltipText.contains("claro", ignoreCase = true))
        assertTrue(darkPresentation.contentDescription.contains("claro", ignoreCase = true))

        val lightPresentation = resolveThemeTogglePresentation(isDarkTheme = false)
        assertEquals(ThemeToggleIconKind.SUN, lightPresentation.iconKind)
        assertTrue(lightPresentation.tooltipText.contains("claro", ignoreCase = true))
        assertTrue(lightPresentation.tooltipText.contains("oscuro", ignoreCase = true))
        assertTrue(lightPresentation.contentDescription.contains("oscuro", ignoreCase = true))
    }

    @Test
    fun removedTrackIsBlockedInRouterAndCatalogValidator() {
        val directRoute = ArixuRouter.resolveRoute("#/track/trk-ot-el-brillo-de-la-calle")
        val overlay = assertIs<ArixuNavigationTarget.Overlay>(directRoute)
        val notFound = assertIs<ArixuOverlayRoute.NotFound>(overlay.route)
        assertEquals(NotFoundReason.TRACK_NOT_FOUND, notFound.reason)
        assertNull(notFound.requestedContext)

        val staleCatalog = Catalog(
            version = 3,
            updatedAt = "2026-12-12T18:16:30Z",
            featuredPlaylistId = "pl-operacion-temazo",
            eras = listOf(
                Era(
                    id = "era-operacion-temazo",
                    name = "Operación Temazo",
                    description = "Era de prueba",
                    accentHex = "#FF4D8D",
                ),
            ),
            playlists = listOf(
                Playlist(
                    id = "pl-operacion-temazo",
                    title = "Operación Temazo",
                    subtitle = "Test",
                    coverUrl = "https://example.test/cover.webp",
                    eraId = "era-operacion-temazo",
                    trackIds = listOf("trk-ot-el-brillo-de-la-calle", "trk-ot-codigo-arixu"),
                ),
            ),
            tracks = listOf(
                Track(
                    id = "trk-ot-el-brillo-de-la-calle",
                    title = "El brillo de la Calle",
                    credits = TrackCredits(
                        lyricists = listOf("rubencillo04"),
                        producersOrTools = listOf("Comunidad ImArixu"),
                    ),
                    style = "Operación Temazo",
                    eraId = "era-operacion-temazo",
                    durationSec = 168,
                    audioUrl = "https://example.test/audio/ot-el-brillo-de-la-calle.mp3",
                    coverUrl = "https://example.test/covers/ot-el-brillo-de-la-calle.webp",
                    releaseDate = "2026-12-11",
                ),
                Track(
                    id = "trk-ot-codigo-arixu",
                    title = "Código Arixu",
                    credits = TrackCredits(
                        lyricists = listOf("Comunidad"),
                        producersOrTools = listOf("Comunidad ImArixu"),
                    ),
                    style = "Operación Temazo",
                    eraId = "era-operacion-temazo",
                    durationSec = 120,
                    audioUrl = "https://example.test/audio/ot-codigo-arixu.mp3",
                    coverUrl = "https://example.test/covers/ot-codigo-arixu.webp",
                    releaseDate = "2026-12-11",
                ),
            ),
        )

        val sanitized = CatalogValidator.validateAndSanitize(staleCatalog)
        assertEquals(listOf("trk-ot-codigo-arixu"), sanitized.tracks.map { it.id })
        assertEquals(listOf("trk-ot-codigo-arixu"), sanitized.playlists.single().trackIds)
    }
}
