package com.imarixu.arixumusic.data.local

import android.content.Context

/**
 * Almacenamiento local persistente en Android respaldado por `SharedPreferences`.
 */
class AndroidKeyValueStorage(
    context: Context,
) : KeyValueStorage {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    private companion object {
        const val PREFS_NAME = "arixumusic_local_storage"
    }
}
