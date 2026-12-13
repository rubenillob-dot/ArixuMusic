package com.imarixu.arixumusic.core

import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import kotlinx.browser.window
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
actual fun openSafeWebExternalUrl(url: String) {
    val safeUrl = UrlSecurityValidator.sanitizeExternalLink(url) ?: return
    val opened = window.open(safeUrl, "_blank", "noopener,noreferrer")
    if (opened != null) {
        runCatching { opened.opener = null }
    }
}
