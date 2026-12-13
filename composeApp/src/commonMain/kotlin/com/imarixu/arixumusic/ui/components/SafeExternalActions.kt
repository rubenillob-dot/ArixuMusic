package com.imarixu.arixumusic.ui.components

import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.AnnotatedString
import com.imarixu.arixumusic.core.security.InputSanitizer
import com.imarixu.arixumusic.core.security.UrlSecurityValidator

/**
 * Abre una URL externa únicamente si supera la validación estricta de [UrlSecurityValidator]
 * (`https://` + lista blanca de dominios oficiales), evitando *open redirects*, `javascript:`,
 * `file:`, `intent:` o excepciones no controladas que puedan cerrar la app.
 */
fun openSafeExternalUrl(
    uriHandler: UriHandler,
    rawUrl: String?,
): Boolean {
    val safeUrl = UrlSecurityValidator.sanitizeExternalLink(rawUrl) ?: return false
    return runCatching {
        uriHandler.openUri(safeUrl)
        true
    }.getOrDefault(false)
}

/**
 * Copia texto saneado al portapapeles eliminando caracteres de control o secuencias peligrosas,
 * sin propagar excepciones de plataforma.
 */
@Suppress("DEPRECATION")
fun copySafeTextToClipboard(
    clipboardManager: ClipboardManager,
    rawText: String?,
    maxLength: Int = InputSanitizer.MAX_MEDIUM_TEXT_LENGTH,
): Boolean {
    val safeText = InputSanitizer.sanitizeText(rawText, maxLength = maxLength)
    if (safeText.isBlank()) return false
    return runCatching {
        clipboardManager.setText(AnnotatedString(safeText))
        true
    }.getOrDefault(false)
}
