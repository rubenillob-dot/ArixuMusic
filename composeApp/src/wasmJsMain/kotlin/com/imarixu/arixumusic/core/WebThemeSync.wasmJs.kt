@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.imarixu.arixumusic.core

private fun applyWasmDocumentTheme(bgHex: String, colorScheme: String): Unit = js(
    """
    {
        if (typeof document !== 'undefined') {
            try {
                document.documentElement.style.backgroundColor = bgHex;
                document.documentElement.style.colorScheme = colorScheme;
                if (document.body) {
                    document.body.style.backgroundColor = bgHex;
                }
                const meta = document.querySelector('meta[name="theme-color"]');
                if (meta) {
                    meta.setAttribute('content', bgHex);
                }
            } catch (e) {}
        }
    }
    """
)

internal actual fun syncWebDocumentTheme(isDark: Boolean) {
    val bgHex = if (isDark) "#180E2E" else "#F5F1FC"
    val colorScheme = if (isDark) "dark" else "light"
    applyWasmDocumentTheme(bgHex = bgHex, colorScheme = colorScheme)
}
