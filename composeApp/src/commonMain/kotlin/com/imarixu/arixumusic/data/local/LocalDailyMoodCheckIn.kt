package com.imarixu.arixumusic.data.local

import com.imarixu.arixumusic.core.security.CatalogValidator
import com.imarixu.arixumusic.domain.mood.DailyMoodCheckInRecord
import kotlinx.serialization.json.Json

/**
 * Persistencia local segura del check-in diario de estado de ánimo:
 * - Android: `SharedPreferences` privado cifrado con AES-256-GCM en Android Keystore.
 * - Web (JS / WasmJs): `window.localStorage` restringido al namespace `arixumusic.`
 *   con verificación de integridad ([StorageIntegrityEnvelope]).
 * - Sin llamadas de red: compara localmente la fecha ISO `YYYY-MM-DD`.
 */
class LocalDailyMoodCheckIn(
    private val storage: KeyValueStorage,
    private val json: Json = CatalogValidator.SafeLocalJson,
) {
    fun load(): DailyMoodCheckInRecord? {
        val raw = storage.getString(KEY_DAILY_MOOD_CHECKIN) ?: return null
        val decoded = runCatching {
            json.decodeFromString(DailyMoodCheckInRecord.serializer(), raw)
        }.getOrNull()
        if (decoded == null || !ISO_DATE_REGEX.matches(decoded.dateIso)) {
            storage.remove(KEY_DAILY_MOOD_CHECKIN)
            return null
        }
        return decoded
    }

    fun save(record: DailyMoodCheckInRecord) {
        if (!ISO_DATE_REGEX.matches(record.dateIso)) return
        runCatching {
            val encoded = json.encodeToString(DailyMoodCheckInRecord.serializer(), record)
            storage.putString(KEY_DAILY_MOOD_CHECKIN, encoded)
        }
    }

    fun clear() {
        storage.remove(KEY_DAILY_MOOD_CHECKIN)
    }

    companion object {
        const val KEY_DAILY_MOOD_CHECKIN: String = "arixumusic.daily_mood_checkin_v1"
        private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    }
}
