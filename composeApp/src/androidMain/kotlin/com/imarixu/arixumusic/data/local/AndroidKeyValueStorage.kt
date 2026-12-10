package com.imarixu.arixumusic.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * Almacenamiento local persistente en Android respaldado por `SharedPreferences`
 * inicializado de forma perezosa (`lazy`) para no ejecutar lectura de disco en `Activity.onCreate()`.
 */
class AndroidKeyValueStorage(
    context: Context,
) : KeyValueStorage {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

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
