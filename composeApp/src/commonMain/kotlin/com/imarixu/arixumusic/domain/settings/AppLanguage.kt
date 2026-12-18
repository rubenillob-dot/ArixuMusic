package com.imarixu.arixumusic.domain.settings

import kotlinx.serialization.Serializable

/**
 * Agrupación visual de variantes lingüísticas dentro del menú de selección de idioma.
 */
enum class LanguageGroup {
    SPANISH,
    ENGLISH,
    OTHER,
}

/**
 * Idiomas y variantes regionales soportados en ArixuMusic:
 * - Español (2 variantes): España y Latinoamérica.
 * - Inglés (3 variantes): Estados Unidos, Reino Unido y Australia.
 * - Francés, Italiano, Valenciano y Portugués.
 */
@Serializable
enum class AppLanguage(
    val nativeName: String,
    val regionLabel: String,
    val languageTag: String,
    val group: LanguageGroup,
) {
    ES_ES(
        nativeName = "Español",
        regionLabel = "España",
        languageTag = "es-ES",
        group = LanguageGroup.SPANISH,
    ),
    ES_LATAM(
        nativeName = "Español",
        regionLabel = "Latinoamérica",
        languageTag = "es-419",
        group = LanguageGroup.SPANISH,
    ),
    EN_US(
        nativeName = "English",
        regionLabel = "United States",
        languageTag = "en-US",
        group = LanguageGroup.ENGLISH,
    ),
    EN_GB(
        nativeName = "English",
        regionLabel = "United Kingdom",
        languageTag = "en-GB",
        group = LanguageGroup.ENGLISH,
    ),
    EN_AU(
        nativeName = "English",
        regionLabel = "Australia",
        languageTag = "en-AU",
        group = LanguageGroup.ENGLISH,
    ),
    FR(
        nativeName = "Français",
        regionLabel = "France",
        languageTag = "fr-FR",
        group = LanguageGroup.OTHER,
    ),
    IT(
        nativeName = "Italiano",
        regionLabel = "Italia",
        languageTag = "it-IT",
        group = LanguageGroup.OTHER,
    ),
    CA_VAL(
        nativeName = "Valencià",
        regionLabel = "Comunitat Valenciana",
        languageTag = "ca-ES-valencia",
        group = LanguageGroup.OTHER,
    ),
    PT(
        nativeName = "Português",
        regionLabel = "Portugal",
        languageTag = "pt-PT",
        group = LanguageGroup.OTHER,
    );

    val displayNameWithRegion: String
        get() = when (group) {
            LanguageGroup.SPANISH,
            LanguageGroup.ENGLISH,
            -> "$nativeName ($regionLabel)"
            LanguageGroup.OTHER -> nativeName
        }

    companion object {
        val Default: AppLanguage = ES_ES

        fun byGroup(group: LanguageGroup): List<AppLanguage> =
            entries.filter { it.group == group }
    }
}
