package com.imarixu.arixumusic.ui.state

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.core.security.InputSanitizer

/**
 * Categoría semántica de error de red o carga remota para mostrar iconos y mensajes claros.
 */
enum class ConnectionErrorKind {
    NO_CONNECTION,
    TIMEOUT,
    CATALOG_LOAD,
    RESOURCE_LOAD,
}

/**
 * Estado inmutable y sanitizado para mostrar vistas o banners de error de conexión/carga
 * sin exponer stacktraces, rutas sensibles ni códigos internos crudos.
 */
@Immutable
data class ConnectionErrorState(
    val kind: ConnectionErrorKind = ConnectionErrorKind.CATALOG_LOAD,
    val title: String = "No pudimos conectar ahora mismo",
    val message: String = DEFAULT_SAFE_MESSAGE,
    val helperTip: String? = "Comprueba tu Wi-Fi o datos móviles e inténtalo de nuevo en unos segundos.",
    val isRetrying: Boolean = false,
    val hasOfflineCatalogOption: Boolean = false,
    val hasLocalLibraryContent: Boolean = false,
) {
    companion object {
        const val DEFAULT_SAFE_MESSAGE: String =
            "No se ha podido cargar el contenido en este momento. Comprueba tu conexión e inténtalo de nuevo."

        /**
         * Construye un [ConnectionErrorState] seguro a partir de un mensaje de repositorio o red,
         * garantizando saneamiento y clasificación amable en español.
         */
        fun fromSafeMessage(
            rawMessage: String?,
            isRetrying: Boolean = false,
            hasOfflineCatalogOption: Boolean = true,
            hasLocalLibraryContent: Boolean = false,
            fallbackKind: ConnectionErrorKind = ConnectionErrorKind.CATALOG_LOAD,
        ): ConnectionErrorState {
            val cleaned = InputSanitizer.sanitizeText(
                raw = rawMessage,
                maxLength = InputSanitizer.MAX_MEDIUM_TEXT_LENGTH,
                preserveNewlines = false,
            )
            // Si el mensaje contiene indicios de detalles técnicos crudos, sustitúyelo por un mensaje seguro
            val safeMessage = if (cleaned.isBlank() || looksTechnical(cleaned)) {
                DEFAULT_SAFE_MESSAGE
            } else {
                cleaned
            }

            val lower = safeMessage.lowercase()
            val kind = when {
                lower.contains("tiempo") || lower.contains("timeout") || lower.contains("tardó") ->
                    ConnectionErrorKind.TIMEOUT
                lower.contains("sin conexión") || lower.contains("conexión") || lower.contains("internet") ->
                    ConnectionErrorKind.NO_CONNECTION
                lower.contains("catálogo") || lower.contains("descarga") || lower.contains("servidor") ->
                    ConnectionErrorKind.CATALOG_LOAD
                else -> fallbackKind
            }

            val title = when (kind) {
                ConnectionErrorKind.NO_CONNECTION -> "Parece que no hay conexión"
                ConnectionErrorKind.TIMEOUT -> "La conexión tardó demasiado"
                ConnectionErrorKind.CATALOG_LOAD -> "No pudimos cargar el catálogo"
                ConnectionErrorKind.RESOURCE_LOAD -> "No se pudo cargar este contenido"
            }

            val helperTip = when (kind) {
                ConnectionErrorKind.NO_CONNECTION ->
                    "Revisa tu Wi-Fi o datos móviles. Mientras tanto puedes abrir el catálogo local integrado."
                ConnectionErrorKind.TIMEOUT ->
                    "El servidor remoto está tardando más de lo habitual. Puedes reintentar o usar la copia local."
                ConnectionErrorKind.CATALOG_LOAD ->
                    "No te preocupes: puedes reintentar la sincronización o seguir escuchando con el catálogo local."
                ConnectionErrorKind.RESOURCE_LOAD ->
                    "El recurso remoto no respondió a tiempo. Puedes reintentar o volver al inicio."
            }

            return ConnectionErrorState(
                kind = kind,
                title = title,
                message = safeMessage,
                helperTip = helperTip,
                isRetrying = isRetrying,
                hasOfflineCatalogOption = hasOfflineCatalogOption,
                hasLocalLibraryContent = hasLocalLibraryContent,
            )
        }

        private fun looksTechnical(text: String): Boolean {
            val lower = text.lowercase()
            return lower.contains("exception") ||
                lower.contains("stacktrace") ||
                lower.contains("http://") ||
                lower.contains("https://") ||
                lower.contains("java.") ||
                lower.contains("kotlin.") ||
                lower.contains("io.ktor") ||
                lower.contains("socket") ||
                lower.contains("ssl")
        }
    }
}
