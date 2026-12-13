package com.imarixu.arixumusic.core.security

/**
 * Validador centralizado de URLs para red remota, recursos multimedia y enlaces externos.
 *
 * Reglas de seguridad aplicadas:
 * - Exige `https://` por defecto para todas las URLs remotas (`catalogo.json`, `audioUrl`,
 *   `coverUrl` y enlaces externos).
 * - Rechaza esquemas peligrosos (`javascript:`, `data:`, `vbscript:`, `file:`, `content:`, `intent:`, etc.).
 * - Bloquea credenciales embebidas (`user:pass@host`), caracteres de control/CRLF y *path traversal* (`..`).
 * - Aplica una lista blanca de dominios oficiales en [isSafeExternalLink] para prevenir *open redirects*.
 * - Permite `http://` únicamente bajo `allowLocalDevHttp = true` y restringido a hosts locales
 *   (`localhost`, `127.0.0.1`, `10.0.2.2`).
 */
object UrlSecurityValidator {

    const val MAX_URL_LENGTH: Int = 2048

    private val LOCAL_DEV_HOSTS: Set<String> = setOf(
        "localhost",
        "127.0.0.1",
        "10.0.2.2",
    )

    private val ALLOWED_EXTERNAL_DOMAINS: Set<String> = setOf(
        "twitch.tv",
        "kick.com",
        "youtube.com",
        "youtu.be",
        "instagram.com",
        "tiktok.com",
        "discord.gg",
        "discord.com",
        "whatsapp.com",
        "solo.to",
        "epicgames.com",
        "github.com",
    )

    private val HOST_CHARS_REGEX = Regex("^[a-z0-9.-]+$")

    /**
     * Valida y devuelve una URL segura para el catálogo remoto (`catalogo.json`).
     */
    fun sanitizeCatalogUrl(
        rawUrl: String?,
        allowLocalDevHttp: Boolean = false,
    ): String? = sanitizeNetworkUrl(rawUrl, allowLocalDevHttp = allowLocalDevHttp)

    /**
     * Valida y devuelve una URL segura para audio o portadas (`audioUrl`, `coverUrl`).
     */
    fun sanitizeMediaUrl(
        rawUrl: String?,
        allowLocalDevHttp: Boolean = false,
    ): String? = sanitizeNetworkUrl(rawUrl, allowLocalDevHttp = allowLocalDevHttp)

    /**
     * Valida una URL de enlace externo antes de abrirla con `UriHandler.openUri(...)`.
     * Exige `https://` y pertenencia a la lista blanca de dominios seguros de la app/comunidad.
     */
    fun sanitizeExternalLink(rawUrl: String?): String? {
        val parsed = parseAndValidateUrl(rawUrl, allowLocalDevHttp = false) ?: return null
        if (parsed.scheme != "https") return null
        if (!isAllowedExternalHost(parsed.host)) return null
        return parsed.normalizedUrl
    }

    fun isValidCatalogUrl(rawUrl: String?, allowLocalDevHttp: Boolean = false): Boolean =
        sanitizeCatalogUrl(rawUrl, allowLocalDevHttp = allowLocalDevHttp) != null

    fun isValidMediaUrl(rawUrl: String?, allowLocalDevHttp: Boolean = false): Boolean =
        sanitizeMediaUrl(rawUrl, allowLocalDevHttp = allowLocalDevHttp) != null

    fun isSafeExternalLink(rawUrl: String?): Boolean =
        sanitizeExternalLink(rawUrl) != null

    private fun sanitizeNetworkUrl(
        rawUrl: String?,
        allowLocalDevHttp: Boolean,
    ): String? {
        val parsed = parseAndValidateUrl(rawUrl, allowLocalDevHttp = allowLocalDevHttp) ?: return null
        return parsed.normalizedUrl
    }

    private data class ParsedSafeUrl(
        val scheme: String,
        val host: String,
        val normalizedUrl: String,
    )

    private fun parseAndValidateUrl(
        rawUrl: String?,
        allowLocalDevHttp: Boolean,
    ): ParsedSafeUrl? {
        val trimmed = rawUrl?.trim() ?: return null
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null

        // Bloquear caracteres de control, espacios sin codificar, backslashes y ángulos (XSS/CRLF)
        for (ch in trimmed) {
            val code = ch.code
            if (code <= 0x20 || code == 0x7F || ch == '\\' || ch == '<' || ch == '>' || ch == '"' || ch == '\'') {
                return null
            }
        }

        val schemeSepIndex = trimmed.indexOf("://")
        if (schemeSepIndex <= 0) return null

        val scheme = trimmed.substring(0, schemeSepIndex).lowercase()
        if (scheme != "https" && !(allowLocalDevHttp && scheme == "http")) {
            return null
        }

        val afterScheme = trimmed.substring(schemeSepIndex + 3)
        if (afterScheme.isEmpty()) return null

        val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#')).let { idx ->
            if (idx < 0) afterScheme.length else idx
        }
        val authority = afterScheme.substring(0, authorityEnd)
        if (authority.isEmpty() || authority.contains('@')) {
            // Rechazar credenciales embebidas (user:pass@host) o autoridad vacía
            return null
        }

        val (hostRaw, portRaw) = splitHostAndPort(authority) ?: return null
        val host = hostRaw.lowercase()
        if (host.isEmpty() || host.length > 253 || !HOST_CHARS_REGEX.matches(host)) return null
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return null

        if (portRaw != null) {
            val port = portRaw.toIntOrNull() ?: return null
            if (port !in 1..65535) return null
        }

        if (scheme == "http" && host !in LOCAL_DEV_HOSTS) {
            return null
        }

        // En HTTPS exigir al menos un punto en el host (salvo localhost explícito)
        if (scheme == "https" && !host.contains('.')) {
            return null
        }

        // Proteger la ruta frente a path traversal (`..` o codificado `%2e%2e`)
        val pathAndRest = afterScheme.substring(authorityEnd)
        val pathOnly = pathAndRest.substringBefore('?').substringBefore('#')
        if (hasPathTraversal(pathOnly)) {
            return null
        }

        return ParsedSafeUrl(
            scheme = scheme,
            host = host,
            normalizedUrl = "$scheme://$afterScheme",
        )
    }

    private fun splitHostAndPort(authority: String): Pair<String, String?>? {
        val colonCount = authority.count { it == ':' }
        return when (colonCount) {
            0 -> authority to null
            1 -> {
                val idx = authority.indexOf(':')
                val host = authority.substring(0, idx)
                val port = authority.substring(idx + 1)
                if (host.isEmpty() || port.isEmpty()) null else host to port
            }
            else -> null // Bloquea sintaxis ambigua / IPv6 literal no esperado
        }
    }

    private fun hasPathTraversal(path: String): Boolean {
        if (path.isEmpty()) return false
        val lower = path.lowercase()
        if (lower.contains("%2e%2e") || lower.contains("%2e.") || lower.contains(".%2e") ||
            lower.contains("%5c") || lower.contains("%00")
        ) {
            return true
        }
        val segments = path.split('/')
        return segments.any { it == ".." }
    }

    private fun isAllowedExternalHost(host: String): Boolean =
        ALLOWED_EXTERNAL_DOMAINS.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
}
