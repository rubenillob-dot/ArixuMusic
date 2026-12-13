package com.imarixu.arixumusic.core.security

/**
 * Helpers reutilizables de saneamiento de entradas, textos y mensajes de error.
 *
 * Protege la UI, las búsquedas, los identificadores y las cabeceras HTTP frente a:
 * - Inyección de caracteres de control, null bytes (`\u0000`) y BiDi overrides.
 * - Payloads XSS/HTML/script (`<script>`, etiquetas HTML, esquemas `javascript:`/`vbscript:`).
 * - Inyección CRLF en cabeceras HTTP (`ETag`, `Last-Modified`).
 * - Fuga de trazas técnicas o detalles internos en mensajes de error visibles al usuario.
 */
object InputSanitizer {

    const val MAX_ID_LENGTH: Int = 96
    const val MAX_SHORT_TEXT_LENGTH: Int = 160
    const val MAX_MEDIUM_TEXT_LENGTH: Int = 400
    const val MAX_LYRICS_LENGTH: Int = 20_000
    const val MAX_SEARCH_QUERY_LENGTH: Int = 120
    const val MAX_HEADER_VALUE_LENGTH: Int = 256

    private val SCRIPT_BLOCK_REGEX = Regex(
        pattern = "<\\s*(script|style|iframe|object|embed)(?:[\\s/][^<>]*)?>[\\s\\S]*?<\\s*/\\s*\\1\\s*>",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val UNCLOSED_DANGEROUS_TAG_REGEX = Regex(
        pattern = "<\\s*(script|style|iframe|object|embed)(?:[\\s/][^<>]*)?>[\\s\\S]*$",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val HTML_COMMENT_REGEX = Regex("<!--[\\s\\S]*?-->")
    private val HTML_TAG_REGEX = Regex("<\\s*/?\\s*[a-zA-Z][a-zA-Z0-9:-]*(?:[\\s/][^<>]*)?>")
    private val DANGEROUS_INLINE_SCHEME_REGEX = Regex(
        pattern = "(?:javascript|vbscript)\\s*:|data\\s*:\\s*text/html\\b[;:,]?",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val VALID_ID_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$")
    private val VALID_HEX_COLOR_REGEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
    private val MULTIPLE_SPACES_REGEX = Regex("[ \\t]{2,}")

    /**
     * Limpia texto visible eliminando caracteres de control, BiDi spoofing, etiquetas HTML/script
     * y esquemas peligrosos, respetando opcionalmente saltos de línea (por ejemplo, en letras).
     */
    fun sanitizeText(
        raw: String?,
        maxLength: Int = MAX_SHORT_TEXT_LENGTH,
        preserveNewlines: Boolean = false,
    ): String {
        if (raw.isNullOrEmpty() || maxLength <= 0) return ""
        val normalizedLineEndings = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        // 1. Eliminar caracteres de control, null bytes (\u0000) y BiDi ANTES de evaluar etiquetas/esquemas
        //    para evitar reconstrucción tipo `<scr\u0000ipt>` o `java\u0000script:`.
        val strippedControls = buildString(normalizedLineEndings.length) {
            for (ch in normalizedLineEndings) {
                if (!preserveNewlines && (ch == '\n' || ch == '\t')) {
                    append(' ')
                    continue
                }
                if (isForbiddenControlOrBidi(ch, allowNewline = preserveNewlines)) continue
                append(ch)
            }
        }

        // 2. Neutralizar comentarios, bloques peligrosos, etiquetas HTML y esquemas en bucle acotado
        //    para evitar reconstrucciones anidadas como `<scr<script></script>ipt>`.
        var sanitized = strippedControls
        repeat(5) {
            val next = sanitized
                .let { HTML_COMMENT_REGEX.replace(it, "") }
                .let { SCRIPT_BLOCK_REGEX.replace(it, "") }
                .let { HTML_TAG_REGEX.replace(it, "") }
                .let { DANGEROUS_INLINE_SCHEME_REGEX.replace(it, "") }
            if (next == sanitized) return@repeat
            sanitized = next
        }
        // Limpiar cualquier etiqueta peligrosa sin cierre que haya sobrevivido a los bloques pareados
        sanitized = UNCLOSED_DANGEROUS_TAG_REGEX.replace(sanitized, "")

        val bounded = if (sanitized.length > maxLength) sanitized.substring(0, maxLength) else sanitized

        return if (preserveNewlines) {
            bounded.trim()
        } else {
            MULTIPLE_SPACES_REGEX.replace(bounded.trim(), " ")
        }
    }

    /**
     * Sanea la consulta del buscador de Explorar: elimina caracteres de control,
     * convierte saltos/tabulaciones en espacios y acota la longitud máxima.
     */
    fun sanitizeSearchQuery(rawQuery: String): String {
        if (rawQuery.isEmpty()) return ""
        val cleaned = buildString(rawQuery.length.coerceAtMost(MAX_SEARCH_QUERY_LENGTH)) {
            for (ch in rawQuery) {
                if (ch == '\n' || ch == '\r' || ch == '\t') {
                    append(' ')
                } else {
                    if (isForbiddenControlOrBidi(ch, allowNewline = false)) continue
                    append(ch)
                }
                if (length >= MAX_SEARCH_QUERY_LENGTH) break
            }
        }
        return cleaned
    }

    /**
     * Valida y normaliza un identificador de dominio (`Track.id`, `Playlist.id`, `Era.id`).
     * Rechaza *path traversal* (`..`), separadores de ruta (`/`, `\`), espacios y caracteres especiales.
     */
    fun sanitizeIdentifier(rawId: String?): String? {
        val trimmed = rawId?.trim() ?: return null
        if (trimmed.isEmpty() || trimmed.length > MAX_ID_LENGTH) return null
        if (trimmed.contains("..") || trimmed.contains('/') || trimmed.contains('\\')) return null
        return if (VALID_ID_REGEX.matches(trimmed)) trimmed else null
    }

    /**
     * Valida una ruta relativa segura frente a *path traversal* (`..`, rutas absolutas o separadores inválidos).
     */
    fun sanitizeRelativePath(rawPath: String?): String? {
        val trimmed = rawPath?.trim() ?: return null
        if (trimmed.isEmpty() || trimmed.length > 512) return null
        if (trimmed.any { isForbiddenControlOrBidi(it, allowNewline = false) }) return null
        if (trimmed.startsWith("/") || trimmed.startsWith("\\") || trimmed.startsWith("~")) return null
        if (trimmed.contains('\\') || trimmed.contains(':')) return null
        val lower = trimmed.lowercase()
        if (lower.contains("%2e") || lower.contains("%2f") || lower.contains("%5c") || lower.contains("%00")) {
            return null
        }
        val segments = trimmed.split('/')
        if (segments.any { it.isEmpty() || it == "." || it == ".." }) return null
        return segments.joinToString("/")
    }

    /**
     * Valida un color hexadecimal (`#RRGGBB` o `#AARRGGBB`) devolviendo [fallback] si no cumple el patrón.
     */
    fun sanitizeHexColor(rawHex: String?, fallback: String = "#C084FC"): String {
        val candidate = rawHex?.trim() ?: return fallback
        return if (VALID_HEX_COLOR_REGEX.matches(candidate)) candidate.uppercase() else fallback
    }

    /**
     * Limpia cabeceras HTTP de revalidación (`ETag` / `Last-Modified`) para prevenir CRLF injection.
     */
    fun sanitizeHttpValidator(rawHeader: String?): String? {
        val trimmed = rawHeader?.trim() ?: return null
        if (trimmed.isEmpty() || trimmed.length > MAX_HEADER_VALUE_LENGTH) return null
        if (trimmed.any { it == '\r' || it == '\n' || it == '\u0000' || it.code < 0x20 || it.code == 0x7F }) {
            return null
        }
        return trimmed
    }

    /**
     * Convierte cualquier excepción interna en un mensaje seguro apto para mostrar al usuario,
     * evitando exponer stacktraces, nombres de clases, URLs de backend o detalles de sockets.
     */
    fun sanitizeUserErrorMessage(
        error: Throwable?,
        fallback: String = "No se pudo completar la operación. Comprueba tu conexión e inténtalo de nuevo.",
    ): String {
        if (error == null) return fallback
        if (error is SafeUserMessageException) {
            return sanitizeText(error.userMessage, maxLength = MAX_MEDIUM_TEXT_LENGTH)
                .ifBlank { fallback }
        }
        return fallback
    }

    private fun isForbiddenControlOrBidi(ch: Char, allowNewline: Boolean): Boolean {
        val code = ch.code
        if (code == 0) return true
        if (allowNewline && ch == '\n') return false
        if (code < 0x20 || code == 0x7F) return true
        // Caracteres de control Unicode C1 y BiDi override/isolate (prevención de spoofing visual)
        if (code in 0x0080..0x009F) return true
        if (code in 0x202A..0x202E || code in 0x2066..0x2069) return true
        return false
    }
}

/**
 * Excepción controlada cuyo [userMessage] ha sido redactado explícitamente para la UI
 * sin filtrar detalles técnicos sensibles.
 */
class SafeUserMessageException(
    val userMessage: String,
    cause: Throwable? = null,
) : IllegalStateException(userMessage, cause)
