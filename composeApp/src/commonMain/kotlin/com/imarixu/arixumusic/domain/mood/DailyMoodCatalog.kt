package com.imarixu.arixumusic.domain.mood

import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.Track
import kotlin.random.Random

/**
 * Banco curado de frases motivadoras en español con cercanía a la comunidad de ImArixu
 * y motor de recomendación sobre el catálogo real de ArixuMusic con fallback seguro.
 */
object DailyMoodCatalog {

    private val phrasesByMood: Map<MoodEmotion, List<String>> = mapOf(
        MoodEmotion.RELAXED to listOf(
            "Respira hondo, Arixulito: hoy no toca correr, toca disfrutar la partida a tu ritmo.",
            "Aunque fuera haya ruido, aquí tienes tu rincón tranquilo con música del chat de fondo.",
            "Bajar un par de marchas también es avanzar. Póntelo bajito y deja que el día fluya.",
            "Todo chill, sin presión: un café, unos cascos y un temazo comunitario para acompañar el rato.",
            "Cuidar tu calma hoy te da energía para los directos y retos de mañana. Quédate un momento aquí.",
            "Hay días que solo piden buena música y cero dramas. Has elegido el mood perfecto.",
        ),
        MoodEmotion.HYPE_STREAM to listOf(
            "Esa energía merece música a la altura: sube el volumen que hoy se remonta cualquier lobby.",
            "Cuando entras con este hype, hasta una ronda cuesta arriba se convierte en momentazo.",
            "Activa el modo directo, Arixulito: hoy toca romperla y pasarlo en grande desde el primer segundo.",
            "El chat estaría spameando fueguitos ahora mismo. Aprovecha esta chispa para comerte el día.",
            "Buen ritmo, ganas de guerra y un temazo de Operación Temazo o Batalla para mantener el nivel arriba.",
            "No hace falta esperar a que empiece el stream para llevar la vibra del directo contigo.",
        ),
        MoodEmotion.MELANCHOLIC to listOf(
            "Los días grises pesan, pero no los tienes que cargar solo: aquí siempre hay un hueco en el chat para ti.",
            "Aunque hoy cueste un poco más arrancar, sigues aquí y eso ya cuenta muchísimo. Paso a paso.",
            "Como el fénix: a veces toca parar y coger aire antes de volver a brillar. Date margen hoy.",
            "No pasa nada por no estar al cien por cien. Ponte un tema que abrace el momento y deja que pase la nube.",
            "Incluso cuando el día sale torcido, una buena canción de la comunidad te recuerda que aquí seguimos.",
            "Tómate hoy con cariño, Arixulito. Mañana habrá otra oportunidad y hoy basta con cuidar un poco de ti.",
        ),
        MoodEmotion.FOCUSED to listOf(
            "Cascos puestos, distracciones fuera: tienes la claridad justa para sacar adelante lo que te propongas.",
            "Flow limpio y cabeza fría. Un paso sólido detrás de otro siempre gana la partida larga.",
            "Hoy toca modo precisión: que el ritmo de fondo te marque el compás mientras tachas tus tareas.",
            "Cuando te concentras de verdad, las horas cunden el doble. Vamos a por una sesión redonda.",
            "Menos ruido y más foco: cada bloque que terminas hoy es tranquilidad ganada para esta noche.",
            "Arixulito en modo concentración total: ponte este ritmo y deja que fluya el trabajo o el estudio.",
        ),
        MoodEmotion.RANDOM_ARIXULITO to listOf(
            "Modo Arixulito activado: cero guion, cien por cien vibes del chat y lo que surja hoy.",
            "¿Qué toca hoy? Ni idea, pero con un temazo inesperado de la comunidad seguro que te saca una sonrisa.",
            "A veces el mejor plan del día es dejar que el caos bonito del directo elija la banda sonora.",
            "Si el día venía aburrido, acabas de pulsar el botón correcto para darle un giro curioso.",
            "Entre risas, barras improvisadas y lore del canal, nunca sabes qué joya te va a tocar ahora.",
            "Código de buen humor activado: prepárate para un tema random con sabor 100 % comunidad ImArixu.",
        ),
        MoodEmotion.FESTIVE to listOf(
            "Hoy el cuerpo pide celebración: dale al play y monta fiesta aunque sea un martes cualquiera.",
            "Hay días que brillan solos, y el tuyo hoy tiene banda sonora de aniversario en el canal.",
            "Comparte esa alegría, Arixulito: las buenas rachas se disfrutan mejor con un temazo bien alto.",
            "Subidón merecido: celebra los logros pequeños igual que los grandes, que todos suman.",
            "Que no falten las risas ni el ritmo: hoy se brinda con música hecha con cariño por la comunidad.",
            "Cuando el ánimo acompaña, todo suena mejor. ¡A exprimir este buen día de principio a fin!",
        ),
    )

    /**
     * Afinidad preferente con IDs reales del catálogo comunitario de ArixuMusic,
     * complementada por reglas de Era, estilo y palabras clave para cubrir pistas futuras remotas.
     */
    private val preferredTrackIdsByMood: Map<MoodEmotion, List<String>> = mapOf(
        MoodEmotion.RELAXED to listOf(
            "trk-ot-la-vida-del-stream",
            "trk-ca-aqui-seguimos-ari-rubenillo",
            "trk-ot-arixu-cortar-papas",
            "trk-ot-como-el-fenix",
            "trk-ca-nuestra-arichu-sito",
        ),
        MoodEmotion.HYPE_STREAM to listOf(
            "trk-ot-arixu-en-la-casa",
            "trk-ot-booomm-silbido-chat",
            "trk-ot-codigo-arixu",
            "trk-ba-piyuyin-rip-living",
            "trk-ba-livingbenidorm-living-the-king",
            "trk-ba-rubencillo-game-over-hann",
            "trk-ba-hanncr-lobby",
        ),
        MoodEmotion.MELANCHOLIC to listOf(
            "trk-ot-como-el-fenix",
            "trk-ca-aqui-seguimos-ari-rubenillo",
            "trk-ot-perdonalo",
            "trk-ba-g4palau-aprendizaje",
            "trk-ca-nuestra-arichu-sito",
            "trk-ot-la-vida-del-stream",
        ),
        MoodEmotion.FOCUSED to listOf(
            "trk-ba-g4palau-aprendizaje",
            "trk-ba-javiert5-el-rapero",
            "trk-ba-ferdinangwsk-reventando-las-rimas-para-noopo",
            "trk-ba-noopo-arxu-no-hay-desvan",
            "trk-ot-codearixu-1x1",
            "trk-ot-ticket-dorado",
        ),
        MoodEmotion.RANDOM_ARIXULITO to listOf(
            "trk-ot-arixu-cortar-papas",
            "trk-ot-no-tengo-ideas",
            "trk-ot-xenodeformo-arixu",
            "trk-ot-que-vuelva-franco",
            "trk-ot-arixu-especial-2",
            "trk-ba-raquelurg-arxu-navidad-raquel-vs",
            "trk-ba-sleezzyy-ruben-hoy-te-toca-la-derrota",
            "trk-ba-ruben-arxu-descanse-en-paz",
        ),
        MoodEmotion.FESTIVE to listOf(
            "trk-ca-feliz-cumpleanos-ari-noopolad",
            "trk-ca-ey-arixu-livingbenidorm",
            "trk-ca-felicidades-ferdinang",
            "trk-ca-nuestra-arichu-sito",
            "trk-ca-aqui-seguimos-ari-rubenillo",
            "trk-ot-arixu-en-la-casa",
            "trk-ot-ticket-dorado",
        ),
    )

    fun phrasesFor(mood: MoodEmotion): List<String> =
        phrasesByMood[mood].orEmpty()

    /**
     * Devuelve la lista de canciones candidatas para una emoción a partir del catálogo real disponible.
     * Si no hay coincidencias directas (por ejemplo en un catálogo remoto distinto), devuelve vacío
     * para que [recommendForMood] aplique el fallback seguro al catálogo completo.
     */
    fun matchingTracksForMood(
        mood: MoodEmotion,
        availableTracks: List<Track>,
    ): List<Track> {
        if (availableTracks.isEmpty()) return emptyList()

        val tracksById = availableTracks.associateBy { it.id }
        val curatedMatches = preferredTrackIdsByMood[mood]
            .orEmpty()
            .mapNotNull { id -> tracksById[id] }

        val dynamicMatches = availableTracks.filter { track ->
            matchesByMetadata(mood, track)
        }

        return (curatedMatches + dynamicMatches).distinctBy { it.id }
    }

    /**
     * Genera una recomendación completa (frase aleatoria + canción real del catálogo o fallback seguro),
     * evitando repetir la frase o pista anterior cuando existen varias opciones.
     */
    fun recommendForMood(
        mood: MoodEmotion,
        availableTracks: List<Track>,
        erasById: Map<String, Era> = emptyMap(),
        excludeTrackId: String? = null,
        excludePhrase: String? = null,
        random: Random = Random.Default,
    ): MoodRecommendation {
        val phrases = phrasesFor(mood)
        val phrasePool = phrases.filter { it != excludePhrase }.ifEmpty { phrases }
        val chosenPhrase = if (phrasePool.isNotEmpty()) {
            phrasePool[random.nextInt(phrasePool.size)]
        } else {
            "Un buen temazo de la comunidad de ImArixu siempre mejora el momento."
        }

        val matchedTracks = matchingTracksForMood(mood, availableTracks)
        val isFallback = matchedTracks.isEmpty() && availableTracks.isNotEmpty()
        val basePool = if (matchedTracks.isNotEmpty()) matchedTracks else availableTracks
        val trackPool = basePool.filter { it.id != excludeTrackId }.ifEmpty { basePool }
        val chosenTrack = if (trackPool.isNotEmpty()) {
            trackPool[random.nextInt(trackPool.size)]
        } else {
            null
        }

        val eraName = chosenTrack?.let { erasById[it.eraId]?.name }
        return MoodRecommendation(
            mood = mood,
            phrase = chosenPhrase,
            track = chosenTrack,
            eraName = eraName,
            isFallbackTrack = isFallback,
        )
    }

    private fun matchesByMetadata(mood: MoodEmotion, track: Track): Boolean {
        val haystack = buildString {
            append(track.title.lowercase())
            append(' ')
            append(track.style.lowercase())
            append(' ')
            append(track.eraId.lowercase())
            append(' ')
            append(track.loreNote.orEmpty().lowercase())
        }
        return when (mood) {
            MoodEmotion.RELAXED ->
                haystack.contains("stream") ||
                    haystack.contains("chill") ||
                    haystack.contains("homenaje") ||
                    haystack.contains("seguimos")

            MoodEmotion.HYPE_STREAM ->
                track.isFeatured ||
                    haystack.contains("batalla") ||
                    haystack.contains("rap") ||
                    haystack.contains("casa") ||
                    haystack.contains("booomm")

            MoodEmotion.MELANCHOLIC ->
                haystack.contains("fenix") ||
                    haystack.contains("seguimos") ||
                    haystack.contains("perdonalo") ||
                    haystack.contains("aprendizaje") ||
                    haystack.contains("era-cumpleanos-arixu")

            MoodEmotion.FOCUSED ->
                haystack.contains("batalla") ||
                    haystack.contains("rap") ||
                    haystack.contains("1x1") ||
                    haystack.contains("aprendizaje")

            MoodEmotion.RANDOM_ARIXULITO ->
                haystack.contains("operacion-temazo") ||
                    haystack.contains("ideas") ||
                    haystack.contains("papas") ||
                    haystack.contains("xeno")

            MoodEmotion.FESTIVE ->
                haystack.contains("cumple") ||
                    haystack.contains("feliz") ||
                    haystack.contains("felicidades") ||
                    haystack.contains("primaveras") ||
                    haystack.contains("dorado") ||
                    haystack.contains("navidad") ||
                    haystack.contains("navide") ||
                    haystack.contains("villancico")
        }
    }
}
