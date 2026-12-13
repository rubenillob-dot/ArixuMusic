package com.imarixu.arixumusic.core

import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import kotlinx.browser.window

actual fun openSafeWebExternalUrl(url: String) {
    val safeUrl = UrlSecurityValidator.sanitizeExternalLink(url) ?: return
    val opened = window.open(safeUrl, "_blank", "noopener,noreferrer")
    if (opened != null) {
        runCatching { opened.opener = null }
    }
}
