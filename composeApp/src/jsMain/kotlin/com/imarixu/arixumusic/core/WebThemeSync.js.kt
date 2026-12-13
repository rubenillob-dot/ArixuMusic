package com.imarixu.arixumusic.core

@Suppress("UNUSED_PARAMETER")
private fun applyJsDocumentTheme(bgHex: String, colorScheme: String) {
    js(
        """
        (function() {
            if (typeof document === 'undefined') return;
            try {
                document.documentElement.style.backgroundColor = bgHex;
                document.documentElement.style.colorScheme = colorScheme;
                if (document.body) {
                    document.body.style.backgroundColor = bgHex;
                }
                var meta = document.querySelector('meta[name="theme-color"]');
                if (meta) {
                    meta.setAttribute('content', bgHex);
                }
            } catch (e) {}
        })();
        """
    )
}

internal actual fun syncWebDocumentTheme(isDark: Boolean) {
    val bgHex = if (isDark) "#121212" else "#F4F5F9"
    val colorScheme = if (isDark) "dark" else "light"
    applyJsDocumentTheme(bgHex = bgHex, colorScheme = colorScheme)
}
