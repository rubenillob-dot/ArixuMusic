package com.imarixu.arixumusic.data.local

import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.domain.settings.AppSettingsState
import kotlinx.serialization.json.Json

/**
 * Persistencia local multiplataforma de [AppSettingsState] (cifrada con Android Keystore en Android
 * y protegida por integridad en Web/PWA).
 */
class LocalAppSettings(
    private val storage: KeyValueStorage,
    private val json: Json = CatalogValidator.SafeLocalJson,
) {
    fun load(): AppSettingsState? {
        val raw = storage.getString(KEY_APP_SETTINGS) ?: return null
        val decoded = runCatching {
            json.decodeFromString(AppSettingsState.serializer(), raw)
        }.getOrNull()
        if (decoded == null) {
            storage.remove(KEY_APP_SETTINGS)
        }
        return decoded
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
