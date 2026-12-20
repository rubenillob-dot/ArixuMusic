package com.imarixu.arixumusic.ui.navigation

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.ui.state.ConnectionErrorState

/**
 * Pestañas principales de la navegación inferior persistente de ArixuMusic.
 */
enum class MainTab(val label: String) {
    HOME("Inicio"),
    EXPLORE("Explorar"),
    LIBRARY("Biblioteca"),
}

/**
 * Motivo semántico de una pantalla Error 404 para adaptar los textos de ayuda
 * sin exponer detalles técnicos ni rutas internas sensibles.
 */
enum class NotFoundReason {
    ROUTE_NOT_FOUND,
    PLAYLIST_NOT_FOUND,
    TRACK_NOT_FOUND,
    RESOURCE_NOT_FOUND,
}

/**
 * Destinos secundarios gestionados en la pila de navegación de [ArixuMusicApp].
 * Permiten navegar con historial real sin desmontar ni interrumpir la reproducción activa.
 */
@Immutable
sealed interface ArixuOverlayRoute {
    data class PlaylistDetail(val playlistId: String) : ArixuOverlayRoute
    data object Settings : ArixuOverlayRoute
    data object Recents : ArixuOverlayRoute
    data object AboutImArixu : ArixuOverlayRoute
    data object Info : ArixuOverlayRoute
    data object Developer : ArixuOverlayRoute
    data class NotFound(
        val requestedContext: String? = null,
        val reason: NotFoundReason = NotFoundReason.ROUTE_NOT_FOUND,
    ) : ArixuOverlayRoute

    data class ConnectionError(
        val errorState: ConnectionErrorState,
    ) : ArixuOverlayRoute
}

/**
 * Resultado seguro devuelto por [ArixuRouter.resolveRoute] al interpretar rutas internas,
 * hashes web (`#/ruta`) o extras/enlaces en Android.
 */
@Immutable
sealed interface ArixuNavigationTarget {
    data class Tab(val tab: MainTab) : ArixuNavigationTarget
    data class Overlay(val route: ArixuOverlayRoute) : ArixuNavigationTarget
    data class PlayTrack(val trackId: String) : ArixuNavigationTarget
    data object OpenDailyMoodCheckIn : ArixuNavigationTarget
}
