package com.imarixu.arixumusic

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
}
