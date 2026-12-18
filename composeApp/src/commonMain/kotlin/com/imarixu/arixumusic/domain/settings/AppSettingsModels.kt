package com.imarixu.arixumusic.domain.settings

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.domain.model.RepeatMode
import kotlinx.serialization.Serializable

/**
 * Preferencia de tema visual de la aplicación.
 */
@Serializable
enum class ThemeModeOption(val label: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    SYSTEM("Sistema"),
}

/**
 * Preferencia de carga de medios y ahorro de datos.
 */
@Serializable
enum class StreamingQualityOption(val label: String) {
    NORMAL("Normal"),
    DATA_SAVER("Ahorro de datos"),
}

/**
 * Estado inmutable y serializable de toda la configuración y privacidad local de ArixuMusic.
 *
 * Ajustes predeterminados activos de serie:
 * - Tema visual: [ThemeModeOption.DARK]
 * - Reproducción continua (`autoplayNext`): `true`
 * - Repetición predeterminada (`defaultRepeatMode`): [RepeatMode.OFF]
 * - Mostrar letras y notas de lore por defecto (`showLyricsAndLoreByDefault`): `true`
 * - Calidad/carga (`streamingQuality`): [StreamingQualityOption.NORMAL] (sin ahorro forzado)
 * - Confirmar antes de limpiar historial/datos (`confirmBeforeClearingData`): `true`
 * - Privacidad local: guardar recientes (`saveRecentHistory = true`) y favoritos locales (`persistFavoritesLocally = true`)
 */
@Immutable
@Serializable
data class AppSettingsState(
    val themeMode: ThemeModeOption = ThemeModeOption.DARK,
    val appLanguage: AppLanguage = AppLanguage.Default,
    val autoplayNext: Boolean = true,
    val defaultRepeatMode: RepeatMode = RepeatMode.OFF,
    val showLyricsAndLoreByDefault: Boolean = true,
    val lyricOffsetMs: Long = 0L,
    val streamingQuality: StreamingQualityOption = StreamingQualityOption.NORMAL,
    val confirmBeforeClearingData: Boolean = true,
    val saveRecentHistory: Boolean = true,
    val persistFavoritesLocally: Boolean = true,
) {
    val dataSaverMode: Boolean
        get() = streamingQuality == StreamingQualityOption.DATA_SAVER

    companion object {
        const val MIN_LYRIC_OFFSET_MS: Long = -5_000L
        const val MAX_LYRIC_OFFSET_MS: Long = 5_000L
        const val LYRIC_OFFSET_STEP_MS: Long = 250L

        val Default: AppSettingsState = AppSettingsState()

        fun clampLyricOffsetMs(offsetMs: Long): Long =
            offsetMs.coerceIn(MIN_LYRIC_OFFSET_MS, MAX_LYRIC_OFFSET_MS)
    }
}
