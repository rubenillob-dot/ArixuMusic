package com.imarixu.arixumusic.domain.mood

import androidx.compose.runtime.Immutable
import com.imarixu.arixumusic.domain.model.Track
import kotlinx.serialization.Serializable

/**
 * Emociones del check-in diario de ArixuMusic, cada una con identidad cromática propia
 * (esfera, halo ambiental y onda inferior) y afinidad musical dentro del catálogo real.
 */
@Immutable
@Serializable
enum class MoodEmotion(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val primaryHex: String,
    val secondaryHex: String,
    val haloHex: String,
) {
    RELAXED(
        id = "relaxed",
        label = "Relajado",
        shortLabel = "Relajado",
        subtitle = "Modo chill, manta y buen rollo sin prisas",
        primaryHex = "#38BDF8",
        secondaryHex = "#F472B6",
        haloHex = "#60A5FA",
    ),
    HYPE_STREAM(
        id = "hype_stream",
        label = "Hype / Directo",
        shortLabel = "Hype",
        subtitle = "Chat encendido, energía alta y volumen arriba",
        primaryHex = "#FF4D8D",
        secondaryHex = "#FB923C",
        haloHex = "#F43F5E",
    ),
    MELANCHOLIC(
        id = "melancholic",
        label = "Bajón / Melancólico",
        shortLabel = "Bajón",
        subtitle = "Un respiro suave para remontar el día acompañado",
        primaryHex = "#6366F1",
        secondaryHex = "#38BDF8",
        haloHex = "#818CF8",
    ),
    FOCUSED(
        id = "focused",
        label = "Enfocado",
        shortLabel = "Enfocado",
        subtitle = "Cabeza despejada, flow constante y modo estudio",
        primaryHex = "#10B981",
        secondaryHex = "#2DD4BF",
        haloHex = "#34D399",
    ),
    RANDOM_ARIXULITO(
        id = "random_arixulito",
        label = "Random / Arixulito",
        shortLabel = "Arixulito",
        subtitle = "Caos bonito, memes y sorpresas del directo",
        primaryHex = "#C084FC",
        secondaryHex = "#E879F9",
        haloHex = "#A855F7",
    ),
    FESTIVE(
        id = "festive",
        label = "Festivo",
        shortLabel = "Festivo",
        subtitle = "A celebrar el día como si hubiera fiesta en el canal",
        primaryHex = "#F59E0B",
        secondaryHex = "#FB7185",
        haloHex = "#FBBF24",
    ),
    ;

    companion object {
        fun fromId(id: String?): MoodEmotion? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

/**
 * Resultado persistido del check-in emocional del día en curso.
 */
@Serializable
enum class DailyMoodStatus {
    COMPLETED,
    DISMISSED,
}

/**
 * Registro diario minimalista guardado localmente (solo fecha `YYYY-MM-DD`, estado y mood opcional).
 */
@Immutable
@Serializable
data class DailyMoodCheckInRecord(
    val dateIso: String,
    val status: DailyMoodStatus,
    val selectedMoodId: String? = null,
    val recommendedTrackId: String? = null,
) {
    val selectedMood: MoodEmotion?
        get() = MoodEmotion.fromId(selectedMoodId)
}

/**
 * Recomendación generada al elegir una emoción: frase motivadora en español y temazo real del catálogo.
 */
@Immutable
data class MoodRecommendation(
    val mood: MoodEmotion,
    val phrase: String,
    val track: Track?,
    val eraName: String?,
    val isFallbackTrack: Boolean = false,
)

/**
 * Estado observable del gestor diario de estado de ánimo.
 */
@Immutable
data class DailyMoodUiState(
    val isHydrated: Boolean = false,
    val todayIso: String = "",
    val todayRecord: DailyMoodCheckInRecord? = null,
    val isVisible: Boolean = false,
    val isManualOpen: Boolean = false,
) {
    val isCompletedToday: Boolean
        get() = todayRecord?.status == DailyMoodStatus.COMPLETED

    val isDismissedToday: Boolean
        get() = todayRecord?.status == DailyMoodStatus.DISMISSED
}
