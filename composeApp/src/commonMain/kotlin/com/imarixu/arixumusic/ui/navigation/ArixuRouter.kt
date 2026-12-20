package com.imarixu.arixumusic.ui.navigation

import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.core.security.InputSanitizer

/**
 * Enrutador centralizado y seguro de ArixuMusic para Android y Web (PWA).
 *
 * - Normaliza rutas internas, hashes de navegador (`#/explorar`, `#/playlist/pl-operacion-temazo`)
 *   y extras de lanzamiento en Android.
 * - Rechaza secuencias peligrosas (`..`, esquemas `javascript:`/`data:`, HTML, consultas con tokens)
 *   y deriva limpiamente cualquier ruta desconocida o malformada a [ArixuOverlayRoute.NotFound] (404).
 * - Sanitiza el contexto opcional mostrado en 404 para no filtrar rutas sensibles ni trazas.
 */
object ArixuRouter {

    const val EXTRA_ANDROID_ROUTE: String = "arixumusic_route"
    private const val MAX_DISPLAY_CONTEXT_LENGTH: Int = 40
    private val SAFE_DISPLAY_CONTEXT_REGEX = Regex("^[A-Za-z0-9/_\\-\\.\\s]{1,40}$")

    /**
     * Resuelve una ruta textual externa o interna a un [ArixuNavigationTarget] seguro.
     * Devuelve `null` únicamente cuando [rawRoute] es vacío o raíz sin destino especial.
     */
    fun resolveRoute(rawRoute: String?): ArixuNavigationTarget? {
        val cleanedRaw = rawRoute?.trim() ?: return null
        if (cleanedRaw.isEmpty()) return null

        // Quita prefijos habituales de hash web (#, #/) y recorta query/fragmentos para no procesar tokens
        val withoutHash = cleanedRaw.removePrefix("#").trim()
        val pathOnly = withoutHash.substringBefore('?').substringBefore('#').trim()
        if (pathOnly.isEmpty() || pathOnly == "/") return null

        // Bloquea esquemas o intentos de traversal antes de segmentar -> cae en 404 sin detalle sensible
        val lower = pathOnly.lowercase()
        if (containsUnsafeRoutePattern(lower)) {
            return ArixuNavigationTarget.Overlay(
                ArixuOverlayRoute.NotFound(
                    requestedContext = null,
                    reason = NotFoundReason.ROUTE_NOT_FOUND,
                ),
            )
        }

        val normalized = pathOnly.trim('/')
        if (normalized.isEmpty()) return null

        val segments = normalized.split('/').filter { it.isNotBlank() }
        if (segments.isEmpty()) return null

        return when (segments[0].lowercase()) {
            "inicio", "home" -> if (segments.size == 1) {
                ArixuNavigationTarget.Tab(MainTab.HOME)
            } else {
                notFoundRoute(normalized)
            }

            "explorar", "explore", "buscar", "search" -> if (segments.size == 1) {
                ArixuNavigationTarget.Tab(MainTab.EXPLORE)
            } else {
                notFoundRoute(normalized)
            }

            "biblioteca", "library", "favoritos", "favorites" -> if (segments.size == 1) {
                ArixuNavigationTarget.Tab(MainTab.LIBRARY)
            } else {
                notFoundRoute(normalized)
            }

            "ajustes", "configuracion", "settings" -> if (segments.size == 1) {
                ArixuNavigationTarget.Overlay(ArixuOverlayRoute.Settings)
            } else {
                notFoundRoute(normalized)
            }

            "recientes", "recents", "historial" -> if (segments.size == 1) {
                ArixuNavigationTarget.Overlay(ArixuOverlayRoute.Recents)
            } else {
                notFoundRoute(normalized)
            }

            "acerca", "about", "imarixu", "comunidad" -> if (segments.size == 1) {
                ArixuNavigationTarget.Overlay(ArixuOverlayRoute.AboutImArixu)
            } else {
                notFoundRoute(normalized)
            }

            "info", "legal", "creditos" -> if (segments.size == 1) {
                ArixuNavigationTarget.Overlay(ArixuOverlayRoute.Info)
            } else {
                notFoundRoute(normalized)
            }

            "desarrollador", "developer", "dev" -> if (segments.size == 1) {
                ArixuNavigationTarget.Overlay(ArixuOverlayRoute.Developer)
            } else {
                notFoundRoute(normalized)
            }

            "mood", "animo", "checkin", "check-in" -> if (segments.size == 1) {
                ArixuNavigationTarget.OpenDailyMoodCheckIn
            } else {
                notFoundRoute(normalized)
            }

            "playlist", "lista" -> {
                val rawId = segments.getOrNull(1)
                val safeId = InputSanitizer.sanitizeIdentifier(rawId)
                if (segments.size == 2 && safeId != null) {
                    ArixuNavigationTarget.Overlay(ArixuOverlayRoute.PlaylistDetail(safeId))
                } else {
                    ArixuNavigationTarget.Overlay(
                        ArixuOverlayRoute.NotFound(
                            requestedContext = sanitizeDisplayContext(rawId),
                            reason = NotFoundReason.PLAYLIST_NOT_FOUND,
                        ),
                    )
                }
            }

            "track", "cancion", "temazo" -> {
                val rawId = segments.getOrNull(1)
                val safeId = InputSanitizer.sanitizeIdentifier(rawId)
                if (segments.size == 2 && safeId != null && !CatalogValidator.isBlockedTrackId(safeId)) {
                    ArixuNavigationTarget.PlayTrack(safeId)
                } else {
                    ArixuNavigationTarget.Overlay(
                        ArixuOverlayRoute.NotFound(
                            requestedContext = if (CatalogValidator.isBlockedTrackId(safeId)) {
                                null
                            } else {
                                sanitizeDisplayContext(rawId)
                            },
                            reason = NotFoundReason.TRACK_NOT_FOUND,
                        ),
                    )
                }
            }

            else -> notFoundRoute(normalized)
        }
    }

    /**
     * Devuelve una etiqueta contextual segura para mostrar en la vista 404,
     * o `null` si el texto parece contener patrones maliciosos, credenciales o rutas internas.
     */
    fun sanitizeDisplayContext(rawContext: String?): String? {
        val candidate = rawContext?.trim() ?: return null
        if (candidate.isEmpty()) return null
        val pathOnly = candidate.removePrefix("#").substringBefore('?').substringBefore('#').trim()
        val lower = pathOnly.lowercase()
        if (containsUnsafeRoutePattern(lower)) return null

        val cleaned = InputSanitizer.sanitizeText(
            raw = pathOnly.trim('/'),
            maxLength = MAX_DISPLAY_CONTEXT_LENGTH,
            preserveNewlines = false,
        )
        if (cleaned.isBlank() || !SAFE_DISPLAY_CONTEXT_REGEX.matches(cleaned)) return null
        return "/$cleaned"
    }

    private fun notFoundRoute(rawNormalizedPath: String): ArixuNavigationTarget.Overlay =
        ArixuNavigationTarget.Overlay(
            ArixuOverlayRoute.NotFound(
                requestedContext = sanitizeDisplayContext(rawNormalizedPath),
                reason = NotFoundReason.ROUTE_NOT_FOUND,
            ),
        )

    private fun containsUnsafeRoutePattern(lower: String): Boolean =
        lower.contains("..") ||
            lower.contains('\\') ||
            lower.contains("://") ||
            lower.contains("javascript:") ||
            lower.contains("data:") ||
            lower.contains("vbscript:") ||
            lower.contains("file:") ||
            lower.contains("%2e") ||
            lower.contains("%2f") ||
            lower.contains("%5c") ||
            lower.contains("%00") ||
            lower.contains('<') ||
            lower.contains('>') ||
            lower.contains("token") ||
            lower.contains("secret") ||
            lower.contains("password") ||
            lower.contains("apikey")
}
