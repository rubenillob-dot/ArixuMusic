package com.imarixu.arixumusic.data.local

import com.imarixu.arixumusic.domain.settings.AppSettingsState
import kotlinx.serialization.json.Json

/**
 * Persistencia local multiplataforma de [AppSettingsState] (`SharedPreferences` en Android
 * y `localStorage` en Web/PWA).
 */
class LocalAppSettings(
    private val storage: KeyValueStorage,
    private val json: Json = LocalCatalogCache.DefaultJson,
) {
    fun load(): AppSettingsState? {
        val raw = storage.getString(KEY_APP_SETTINGS) ?: return null
        return runCatching {
            json.decodeFromString(AppSettingsState.serializer(), raw)
        }.getOrNull()
    }

    fun save(settings: AppSettingsState) {
        runCatching {
            val encoded = json.encodeToString(AppSettingsState.serializer(), settings)
            storage.putString(KEY_APP_SETTINGS, encoded)
        }
    }

    fun clear() {
        storage.remove(KEY_APP_SETTINGS)
    }

    companion object {
        private const val KEY_APP_SETTINGS = "arixumusic.app_settings_v1"
    }
}
