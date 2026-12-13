package com.imarixu.arixumusic.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * Almacenamiento local persistente y cifrado en reposo para Android.
 *
 * - Respaldado por `SharedPreferences` privado (`MODE_PRIVATE`, inicializado de forma perezosa)
 *   junto con cifrado autenticado **AES-256-GCM gestionado por Android Keystore** ([AndroidKeystoreCipher]).
 * - Migra de forma transparente registros antiguos sin cifrar al leerlos.
 * - Elimina automáticamente registros corruptos o manipulados sin tumbar la app.
 */
class AndroidKeyValueStorage internal constructor(
    context: Context,
    private val cipher: AndroidKeystoreCipher,
) : KeyValueStorage {

    constructor(context: Context) : this(
        context = context,
        cipher = AndroidKeystoreCipher(),
    )

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    override fun getString(key: String): String? {
        if (!StorageIntegrityEnvelope.isAllowedKey(key)) return null
        val stored = runCatching { prefs.getString(key, null) }.getOrNull() ?: return null
        return when (val result = cipher.decrypt(associatedKey = key, storedValue = stored)) {
            is AndroidKeystoreCipher.DecryptResult.Success -> {
                if (result.wasLegacyPlaintext) {
                    // Re-cifra automáticamente valores heredados de versiones anteriores
                    putString(key, result.plaintext)
                }
                result.plaintext
            }

            AndroidKeystoreCipher.DecryptResult.Corrupted -> {
                remove(key)
                null
            }
        }
    }

    override fun putString(key: String, value: String) {
        if (!StorageIntegrityEnvelope.isAllowedKey(key)) return
        if (value.length > StorageIntegrityEnvelope.MAX_VALUE_CHARS) return
        val encrypted = cipher.encrypt(associatedKey = key, plaintext = value) ?: return
        runCatching {
            prefs.edit().putString(key, encrypted).apply()
        }
    }

    override fun remove(key: String) {
        if (!StorageIntegrityEnvelope.isAllowedKey(key)) return
        runCatching {
            prefs.edit().remove(key).apply()
        }
    }

    override fun clearAll() {
        runCatching {
            prefs.edit().clear().apply()
        }
    }

    private companion object {
        const val PREFS_NAME = "arixumusic_local_storage"
    }
}
