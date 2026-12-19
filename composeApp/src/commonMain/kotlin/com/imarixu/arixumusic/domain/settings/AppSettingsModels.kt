package com.imarixu.arixumusic.domain.settings

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.domain.model.RepeatMode
import kotlinx.serialization.Serializable

/**
 * Preferencia de modo de brillo de la aplicación.
 */
@Serializable
enum class ThemeModeOption(val label: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    SYSTEM("Sistema"),
}

/**
 * Presets visuales (temas / vibes) seleccionables desde Configuración:
 * - [CLASSIC_PURPLE]: oscuro editorial (negro/grafito) con acento morado controlado.
 * - [PURE_BLACK]: negro puro AMOLED minimalista con bordes finos y acento platino.
 * - [EMERALD]: obsidiana profunda con acento verde esmeralda de alto contraste.
 * - [METEOR_SHOWER]: azul nocturno astral con destello celeste.
 * - [LIGHT_EDITORIAL]: modo claro clásico limpio con tarjetas blancas nítidas.
 */
@Serializable
enum class ThemePresetOption(
    val displayName: String,
    val shortName: String,
    val tagline: String,
    val isDarkPreset: Boolean,
) {
    CLASSIC_PURPLE(
        displayName = "Clásico · Arixu Morado",
        shortName = "Arixu Morado",
        tagline = "Grafito editorial y acento morado",
        isDarkPreset = true,
    ),
    PURE_BLACK(
        displayName = "Negro Puro",
        shortName = "Negro Puro",
        tagline = "AMOLED minimalista de alto contraste",
        isDarkPreset = true,
    ),
    EMERALD(
        displayName = "Esmeralda",
        shortName = "Esmeralda",
        tagline = "Obsidiana profunda con acento verde",
        isDarkPreset = true,
    ),
    METEOR_SHOWER(
        displayName = "Lluvia de Meteoros",
        shortName = "Meteoros",
        tagline = "Azul nocturno con destello celeste",
        isDarkPreset = true,
    ),
    LIGHT_EDITORIAL(
        displayName = "Claro Editorial",
        shortName = "Claro",
        tagline = "Papel limpio con tinta nítida",
        isDarkPreset = false,
    ),
    ;

    /** Devuelve una variante oscura segura para superficies cinematográficas (p. ej. Now Playing). */
    fun darkCounterpart(preferredDark: ThemePresetOption = CLASSIC_PURPLE): ThemePresetOption =
        if (isDarkPreset) {
            this
        } else if (preferredDark.isDarkPreset) {
            preferredDark
        } else {
            CLASSIC_PURPLE
        }
}

/**
 * Familias tipográficas configurables en toda la app (títulos, listas, reproductor y letras).
 */
@Serializable
enum class FontPresetOption(
    val displayName: String,
    val shortName: String,
    val tagline: String,
    val specimenTag: String,
) {
    EDITORIAL_SANS(
        displayName = "Editorial · Sans limpia",
        shortName = "Editorial",
        tagline = "Equilibrada y nítida para todo",
        specimenTag = "Plus Jakarta Sans",
    ),
    GEOMETRIC_MODERN(
        displayName = "Geométrica moderna",
        shortName = "Geométrica",
        tagline = "Trazos limpios y ritmo contemporáneo",
        specimenTag = "Outfit",
    ),
    DISPLAY_BOLD(
        displayName = "Display · Marcada",
        shortName = "Display",
        tagline = "Títulos con carácter y cuerpo legible",
        specimenTag = "Syne + Sans",
    ),
    COMPACT_TECH(
        displayName = "Compacta · Técnica",
        shortName = "Técnica",
        tagline = "Precisión monoespaciada y densa",
        specimenTag = "JetBrains Mono",
    ),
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
 * - Tema visual: [ThemeModeOption.DARK] con preset [ThemePresetOption.CLASSIC_PURPLE]
 * - Tipografía: [FontPresetOption.EDITORIAL_SANS]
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
    val themePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
    val lastDarkThemePreset: ThemePresetOption = ThemePresetOption.CLASSIC_PURPLE,
    val fontPreset: FontPresetOption = FontPresetOption.EDITORIAL_SANS,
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
