package com.imarixu.arixumusic.data.local

import kotlinx.browser.window

/**
 * Almacenamiento local persistente en WebAssembly (`wasmJs`) respaldado por `window.localStorage`.
 *
 * Medidas de protección en Web:
 * - Minimización estricta: únicamente guarda preferencias de UI, IDs no sensibles y caché del catálogo.
 * - Restricción al namespace `arixumusic.` y envoltorio de integridad ([StorageIntegrityEnvelope]).
 * - Descarta automáticamente registros manipulados/corruptos y limpia todas las claves propias en [clearAll].
 */
class WebKeyValueStorage : KeyValueStorage {
    override fun getString(key: String): String? {
        if (!StorageIntegrityEnvelope.isAllowedKey(key)) return null
        val stored = runCatching { window.localStorage.getItem(key) }.getOrNull() ?: return null
        return when (val result = StorageIntegrityEnvelope.unwrap(key, stored)) {
            is StorageIntegrityEnvelope.UnwrapResult.Valid -> {
                if (result.isLegacyPlaintext) {
                    putString(key, result.value)
                }
                result.value
            }

            StorageIntegrityEnvelope.UnwrapResult.Corrupted -> {
                remove(key)
                null
            }
        }
    }

    override fun putString(key: String, value: String) {
        val wrapped = StorageIntegrityEnvelope.wrap(key, value) ?: return
        runCatching { window.localStorage.setItem(key, wrapped) }
    }

    override fun remove(key: String) {
        if (!StorageIntegrityEnvelope.isAllowedKey(key)) return
        runCatching { window.localStorage.removeItem(key) }
    }

    override fun clearAll() {
        runCatching {
            val storage = window.localStorage
            val keysToRemove = mutableListOf<String>()
            for (index in 0 until storage.length) {
                val key = storage.key(index)
                if (key != null && key.startsWith(StorageIntegrityEnvelope.KEY_PREFIX)) {
                    keysToRemove += key
                }
            }
            keysToRemove.forEach { storage.removeItem(it) }
        }
    }
}

internal actual fun createWebKeyValueStorage(): KeyValueStorage = WebKeyValueStorage()
