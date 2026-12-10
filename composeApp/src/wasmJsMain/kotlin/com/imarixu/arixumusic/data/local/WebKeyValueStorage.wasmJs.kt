package com.imarixu.arixumusic.data.local

import kotlinx.browser.window

/**
 * Almacenamiento local persistente en WebAssembly (`wasmJs`) respaldado por `window.localStorage`.
 */
class WebKeyValueStorage : KeyValueStorage {
    override fun getString(key: String): String? =
        runCatching { window.localStorage.getItem(key) }.getOrNull()

    override fun putString(key: String, value: String) {
        runCatching { window.localStorage.setItem(key, value) }
    }

    override fun remove(key: String) {
        runCatching { window.localStorage.removeItem(key) }
    }
}

internal actual fun createWebKeyValueStorage(): KeyValueStorage = WebKeyValueStorage()
