package com.imarixu.arixumusic.domain.lyrics

import androidx.compose.runtime.Immutable
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Estrategia de sincronización temporal aplicada a la letra de una pista:
 * - [TIMED_LRC]: la letra contiene marcas de tiempo reales por línea (`[mm:ss.xx]` o `[mm:ss]`).
 * - [TIMED_BLOCKS]: la letra contiene marcas de tiempo reales por bloque/sección y distribuye
 *   por densidad silábica los versos internos dentro de cada ventana real.
 * - [ESTIMATED]: la letra es texto plano y se calcula una progresión estimada ponderada por
 *   densidad silábica/palabras, pausas de puntuación, intros/outros, breaks instrumentales y repeticiones.
 */
enum class LyricsSyncMode {
    TIMED_LRC,
    TIMED_BLOCKS,
    ESTIMATED,
}

/**
 * Estado relativo de una línea respecto al progreso actual de reproducción.
 */
enum class LyricLineState {
    PAST,
    ACTIVE,
    UPCOMING,
}

@Immutable
sealed interface LyricsItem {
    val id: Int

    @Immutable
    data class SectionTag(
        override val id: Int,
        val label: String,
    ) : LyricsItem

    @Immutable
    data class LyricLine(
        override val id: Int,
        val text: String,
        val startMs: Long,
        val endMs: Long,
        val lineOrder: Int,
    ) : LyricsItem

    @Immutable
    data class StanzaBreak(
        override val id: Int,
    ) : LyricsItem
}

/**
 * Línea temporal inmutable de letra preparada para seguimiento visual, búsqueda binaria O(log N)
 * y scroll automático anticipado. Totalmente desacoplada de Compose para verificación unitaria.
 */
@Immutable
data class LyricsTimeline(
    val items: List<LyricsItem>,
    val syncMode: LyricsSyncMode,
    val totalLyricLines: Int,
    val defaultOffsetMs: Long = 0L,
) {
    private val lyricItemIndices: IntArray = IntArray(totalLyricLines).also { indices ->
        var cursor = 0
        for (i in items.indices) {
            if (items[i] is LyricsItem.LyricLine && cursor < indices.size) {
                indices[cursor++] = i
            }
        }
    }

    val isEmpty: Boolean
        get() = totalLyricLines == 0

    /**
     * Devuelve el índice dentro de [items] correspondiente a la [LyricsItem.LyricLine] activa
     * para [positionMs], aplicando opcionalmente [lyricOffsetMs] (+ adelanta, - atrasa) y
     * [anticipationMs] (para antelación suave del scroll).
     *
     * Devuelve `-1` si no hay líneas o si la reproducción aún está antes del primer marcador
     * en modo [LyricsSyncMode.TIMED_LRC] / [LyricsSyncMode.TIMED_BLOCKS].
     */
    fun findActiveItemIndex(
        positionMs: Long,
        lyricOffsetMs: Long = defaultOffsetMs,
        anticipationMs: Long = 0L,
    ): Int {
        if (lyricItemIndices.isEmpty()) return -1
        val adjustedPos = LyricsSyncClock.applyOffsetAndAnticipation(
            positionMs = positionMs,
            lyricOffsetMs = lyricOffsetMs,
            anticipationMs = anticipationMs,
        )

        // Búsqueda binaria de la última LyricLine cuyo startMs <= adjustedPos
        var low = 0
        var high = lyricItemIndices.lastIndex
        var matchedPos = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val line = items[lyricItemIndices[mid]] as LyricsItem.LyricLine
            if (line.startMs <= adjustedPos) {
                matchedPos = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        if (matchedPos != -1) {
            return lyricItemIndices[matchedPos]
        }

        // En modo estimado, al abrir la letra al inicio destaca suavemente la primera línea cantable
        return if (syncMode == LyricsSyncMode.ESTIMATED) lyricItemIndices[0] else -1
    }

    /**
     * Progreso normalizado `0f..1f` dentro de la línea situada en [itemIndex].
     */
    fun lineProgress(
        itemIndex: Int,
        positionMs: Long,
        lyricOffsetMs: Long = defaultOffsetMs,
    ): Float {
        val line = items.getOrNull(itemIndex) as? LyricsItem.LyricLine ?: return 0f
        val duration = (line.endMs - line.startMs).coerceAtLeast(1L)
        val adjusted = LyricsSyncClock.applyOffsetAndAnticipation(positionMs, lyricOffsetMs)
        return ((adjusted - line.startMs).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Determina si la línea situada en [itemIndex] ya pasó, está activa o es futura.
     */
    fun stateForItem(itemIndex: Int, activeItemIndex: Int): LyricLineState = when {
        activeItemIndex < 0 -> LyricLineState.UPCOMING
        itemIndex < activeItemIndex -> LyricLineState.PAST
        itemIndex == activeItemIndex -> LyricLineState.ACTIVE
        else -> LyricLineState.UPCOMING
    }
}

/**
 * Parser y generador de línea temporal de letras compatible con:
 * 1. Formato LRC estándar y mejorado (`[mm:ss]`, `[mm:ss.xx]`, `[mm:ss.xxx]`, `[mm:ss:xx]`,
 *    múltiples marcas por línea, limpieza de etiquetas inline `<mm:ss.xx>` y `[offset:±ms]`).
 * 2. Marcas de tiempo por bloque/sección (ej. `[00:18.00] [Coro]` seguido de versos sin marca),
 *    distribuyendo los versos internos dentro de su ventana temporal exacta.
 * 3. Letras planas con etiquetas de sección (`[Intro]`, `(Coro)`, `VERSO 1`, `Round 1`, `[Doble Tempo]`,
 *    `[Break]`, etc.), ponderando cada línea por densidad silábica, pausas de puntuación, alargamientos
 *    vocales, multiplicadores de repetición (`x2`), cadencia por sección e intros/outros dinámicos.
 */
object LyricsTimelineParser {

    private val LrcTimestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val InlineWordTimestampRegex = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")
    private val LrcOffsetRegex = Regex("""^\[offset:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val LrcMetadataTagRegex = Regex("""^\[(ar|ti|al|by|length|re|ve):.*]$""", RegexOption.IGNORE_CASE)
    private val BareSectionHeaderRegex = Regex(
        """^(INTRO|OUTRO|FINAL|VERSO|VERSE|CORO|CHORUS|ESTRIBILLO|PRE[\s-]?CORO|PRE[\s-]?ESTRIBILLO|PUENTE|BRIDGE|HOOK|RAP|BREAK|INSTRUMENTAL|ROUND)(\s+\d+)?(\s*[–—-]\s*[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9\s]+)?(\s*\([^)]{1,24}\))?$""",
        RegexOption.IGNORE_CASE,
    )
    private val RepeatMarkerRegex = Regex("""(?:\(\s*[x×]\s*(\d)\s*\)|(?:\s+|^)[x×]\s*(\d))\s*$""", RegexOption.IGNORE_CASE)
    private val VowelClusterRegex = Regex("""[aeiouáéíóúüAEIOUÁÉÍÓÚÜyY]+""")
    private val StretchedLettersRegex = Regex("""([A-Za-zÁÉÍÓÚÜÑáéíóúüñ])\1{2,}""")
    private val WhitespaceRegex = Regex("""\s+""")
    private val EllipsisRegex = Regex("""(\.\.\.|…)""")
    private val InternalSentenceBreakRegex = Regex("""[.!?]\s+\S""")

    private val StageDirectionKeywords = listOf(
        "intro", "verso", "verse", "coro", "chorus", "estribillo", "pre-coro", "precoro",
        "pre-estribillo", "preestribillo", "puente", "bridge", "outro", "final", "break",
        "instrumental", "solo", "silencio", "beat", "ad-lib", "adlib", "compás", "compas",
        "acorde", "efecto", "respira", "voz de fondo", "hook", "rap", "doble tempo",
        "velocidad", "bps", "bpm",
    )

    /**
     * Indica si [rawLyrics] contiene al menos una línea cantable real (descartando texto vacío
     * o bloques compuestos únicamente por cabeceras/etiquetas sin letra).
     */
    fun hasSingableLyrics(rawLyrics: String?): Boolean {
        if (rawLyrics.isNullOrBlank()) return false
        return !parse(rawLyrics = rawLyrics, durationMs = 60_000L).isEmpty
    }

    fun parse(
        rawLyrics: String?,
        durationMs: Long,
        fallbackDurationSec: Int = 0,
        defaultOffsetMs: Long = 0L,
    ): LyricsTimeline {
        if (rawLyrics.isNullOrBlank()) {
            return LyricsTimeline(
                items = emptyList(),
                syncMode = LyricsSyncMode.ESTIMATED,
                totalLyricLines = 0,
                defaultOffsetMs = defaultOffsetMs,
            )
        }

        val normalizedLines = rawLyrics
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lines()

        val effectiveDurationMs = when {
            durationMs > 0L -> durationMs
            fallbackDurationSec > 0 -> fallbackDurationSec * 1_000L
            else -> 180_000L
        }

        val timedResult = tryParseTimedLyrics(
            lines = normalizedLines,
            effectiveDurationMs = effectiveDurationMs,
            defaultOffsetMs = defaultOffsetMs,
        )
        if (timedResult != null) {
            return timedResult
        }

        return parseEstimatedPlainLyrics(
            lines = normalizedLines,
            effectiveDurationMs = effectiveDurationMs,
            defaultOffsetMs = defaultOffsetMs,
        )
    }

    private fun parseTimestampMs(match: MatchResult, lrcHeaderOffsetMs: Long): Long? {
        val minutes = match.groupValues[1].toLongOrNull() ?: return null
        val seconds = match.groupValues[2].toLongOrNull() ?: return null
        val fractionRaw = match.groupValues.getOrNull(3).orEmpty()
        val millis = when (fractionRaw.length) {
            0 -> 0L
            1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
            else -> (fractionRaw.take(3).toLongOrNull() ?: 0L)
        }
        return ((minutes * 60_000L) + (seconds * 1_000L) + millis + lrcHeaderOffsetMs).coerceAtLeast(0L)
    }

    private data class TimedBlock(
        val startMs: Long,
        val sectionLabel: String?,
        val tokens: MutableList<RawPlainToken>,
    )

    private fun tryParseTimedLyrics(
        lines: List<String>,
        effectiveDurationMs: Long,
        defaultOffsetMs: Long,
    ): LyricsTimeline? {
        var lrcHeaderOffsetMs = 0L
        var timedLineCount = 0
        var untimedLyricLineCount = 0

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val offsetMatch = LrcOffsetRegex.matchEntire(trimmed)
            if (offsetMatch != null) {
                lrcHeaderOffsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }
            if (LrcMetadataTagRegex.matches(trimmed)) continue

            val matches = LrcTimestampRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                timedLineCount++
            } else if (extractSectionTag(trimmed) == null) {
                untimedLyricLineCount++
            }
        }

        if (timedLineCount == 0) return null

        // Si existen líneas cantables sin marca entre bloques marcados, usamos sincronización por bloques
        return if (untimedLyricLineCount > 0) {
            parseTimedBlockLyrics(
                lines = lines,
                lrcHeaderOffsetMs = lrcHeaderOffsetMs,
                effectiveDurationMs = effectiveDurationMs,
                defaultOffsetMs = defaultOffsetMs,
            )
        } else {
            parseStandardLrc(
                lines = lines,
                lrcHeaderOffsetMs = lrcHeaderOffsetMs,
                effectiveDurationMs = effectiveDurationMs,
                defaultOffsetMs = defaultOffsetMs,
            )
        }
    }

    private fun parseStandardLrc(
        lines: List<String>,
        lrcHeaderOffsetMs: Long,
        effectiveDurationMs: Long,
        defaultOffsetMs: Long,
    ): LyricsTimeline? {
        val timedEntries = mutableListOf<Pair<Long, String>>()

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            if (LrcOffsetRegex.matches(trimmed) || LrcMetadataTagRegex.matches(trimmed)) continue

            val matches = LrcTimestampRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) continue

            val cleanText = LrcTimestampRegex
                .replace(trimmed, "")
                .let { InlineWordTimestampRegex.replace(it, "") }
                .trim()
            if (cleanText.isEmpty()) continue

            for (match in matches) {
                val timeMs = parseTimestampMs(match, lrcHeaderOffsetMs) ?: continue
                timedEntries += timeMs to cleanText
            }
        }

        if (timedEntries.isEmpty()) return null

        val sorted = timedEntries.sortedBy { it.first }
        val items = mutableListOf<LyricsItem>()
        var nextId = 0

        sorted.forEachIndexed { index, (startMs, text) ->
            val nextStartMs = sorted.getOrNull(index + 1)?.first
            val endMs = when {
                nextStartMs != null && nextStartMs > startMs -> nextStartMs
                effectiveDurationMs > startMs -> effectiveDurationMs
                else -> startMs + 3_500L
            }
            items += LyricsItem.LyricLine(
                id = nextId++,
                text = text,
                startMs = startMs,
                endMs = endMs,
                lineOrder = index,
            )
        }

        return LyricsTimeline(
            items = items,
            syncMode = LyricsSyncMode.TIMED_LRC,
            totalLyricLines = sorted.size,
            defaultOffsetMs = defaultOffsetMs,
        )
    }

    private fun parseTimedBlockLyrics(
        lines: List<String>,
        lrcHeaderOffsetMs: Long,
        effectiveDurationMs: Long,
        defaultOffsetMs: Long,
    ): LyricsTimeline? {
        val blocks = mutableListOf<TimedBlock>()
        var currentBlock: TimedBlock? = null
        var currentSectionKind = SectionKind.VERSE
        var previousWasBreak = true

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                val block = currentBlock
                if (block != null && !previousWasBreak) {
                    block.tokens += RawPlainToken.Break
                    previousWasBreak = true
                }
                continue
            }
            if (LrcOffsetRegex.matches(trimmed) || LrcMetadataTagRegex.matches(trimmed)) continue

            val matches = LrcTimestampRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val cleanText = LrcTimestampRegex
                    .replace(trimmed, "")
                    .let { InlineWordTimestampRegex.replace(it, "") }
                    .trim()
                val firstTimestamp = parseTimestampMs(matches.first(), lrcHeaderOffsetMs) ?: continue

                val tagLabel = if (cleanText.isNotEmpty()) extractSectionTag(cleanText) else null
                if (tagLabel != null) {
                    currentSectionKind = classifySectionKind(tagLabel)
                    val block = TimedBlock(
                        startMs = firstTimestamp,
                        sectionLabel = tagLabel,
                        tokens = mutableListOf(),
                    )
                    blocks += block
                    currentBlock = block
                    previousWasBreak = true
                } else {
                    val block = TimedBlock(
                        startMs = firstTimestamp,
                        sectionLabel = null,
                        tokens = mutableListOf(),
                    )
                    if (cleanText.isNotEmpty()) {
                        block.tokens += RawPlainToken.Line(
                            text = cleanText,
                            weight = estimateLineWeight(cleanText, currentSectionKind),
                        )
                        previousWasBreak = false
                    } else {
                        previousWasBreak = true
                    }
                    blocks += block
                    currentBlock = block
                }
            } else {
                val tagLabel = extractSectionTag(trimmed)
                val targetBlock = currentBlock ?: TimedBlock(
                    startMs = 0L,
                    sectionLabel = null,
                    tokens = mutableListOf(),
                ).also {
                    blocks += it
                    currentBlock = it
                }
                if (tagLabel != null) {
                    currentSectionKind = classifySectionKind(tagLabel)
                    targetBlock.tokens += RawPlainToken.Tag(tagLabel, currentSectionKind)
                    previousWasBreak = false
                } else {
                    targetBlock.tokens += RawPlainToken.Line(
                        text = trimmed,
                        weight = estimateLineWeight(trimmed, currentSectionKind),
                    )
                    previousWasBreak = false
                }
            }
        }

        val sortedBlocks = blocks.sortedBy { it.startMs }
        val totalLines = sortedBlocks.sumOf { block -> block.tokens.count { it is RawPlainToken.Line } }
        if (totalLines == 0) return null

        val items = mutableListOf<LyricsItem>()
        var nextId = 0
        var lineOrder = 0

        sortedBlocks.forEachIndexed { blockIdx, block ->
            if (block.sectionLabel != null) {
                items += LyricsItem.SectionTag(id = nextId++, label = block.sectionLabel)
            }

            val nextBlockStart = sortedBlocks.getOrNull(blockIdx + 1)?.startMs
            val windowEndMs = when {
                nextBlockStart != null && nextBlockStart > block.startMs -> nextBlockStart
                effectiveDurationMs > block.startMs -> effectiveDurationMs
                else -> block.startMs + (block.tokens.count { it is RawPlainToken.Line }.coerceAtLeast(1) * 3_000L)
            }
            val windowDurationMs = (windowEndMs - block.startMs).coerceAtLeast(350L)

            val trimmedTokens = block.tokens.dropLastWhile { it is RawPlainToken.Break }
            val blockTotalWeight = trimmedTokens.fold(0f) { acc, token ->
                acc + when (token) {
                    is RawPlainToken.Line -> token.weight
                    is RawPlainToken.Tag -> if (token.kind == SectionKind.INSTRUMENTAL_PAUSE) 1.8f else 0.45f
                    RawPlainToken.Break -> 0.55f
                }
            }.coerceAtLeast(1f)

            var accumulated = 0f
            for (token in trimmedTokens) {
                when (token) {
                    is RawPlainToken.Tag -> {
                        items += LyricsItem.SectionTag(id = nextId++, label = token.label)
                        accumulated += if (token.kind == SectionKind.INSTRUMENTAL_PAUSE) 1.8f else 0.45f
                    }
                    RawPlainToken.Break -> {
                        items += LyricsItem.StanzaBreak(id = nextId++)
                        accumulated += 0.55f
                    }
                    is RawPlainToken.Line -> {
                        val startFrac = (accumulated / blockTotalWeight).coerceIn(0f, 1f)
                        accumulated += token.weight
                        val endFrac = (accumulated / blockTotalWeight).coerceIn(startFrac, 1f)
                        val startMs = block.startMs + (windowDurationMs * startFrac).roundToLong()
                        val endMs = (block.startMs + (windowDurationMs * endFrac).roundToLong())
                            .coerceAtLeast(startMs + 250L)
                        items += LyricsItem.LyricLine(
                            id = nextId++,
                            text = token.text,
                            startMs = startMs,
                            endMs = endMs,
                            lineOrder = lineOrder++,
                        )
                    }
                }
            }

            if (blockIdx < sortedBlocks.lastIndex && items.lastOrNull() !is LyricsItem.StanzaBreak) {
                items += LyricsItem.StanzaBreak(id = nextId++)
            }
        }

        return LyricsTimeline(
            items = items,
            syncMode = LyricsSyncMode.TIMED_BLOCKS,
            totalLyricLines = lineOrder,
            defaultOffsetMs = defaultOffsetMs,
        )
    }

    private enum class SectionKind {
        INTRO,
        VERSE,
        PRE_CHORUS,
        CHORUS,
        BRIDGE,
        RAP_FAST,
        OUTRO,
        INSTRUMENTAL_PAUSE,
        OTHER,
    }

    private sealed interface RawPlainToken {
        data class Tag(val label: String, val kind: SectionKind) : RawPlainToken
        data class Line(val text: String, val weight: Float) : RawPlainToken
        data object Break : RawPlainToken
    }

    private fun parseEstimatedPlainLyrics(
        lines: List<String>,
        effectiveDurationMs: Long,
        defaultOffsetMs: Long,
    ): LyricsTimeline {
        val tokens = mutableListOf<RawPlainToken>()
        var previousWasBreak = true
        var currentSectionKind = SectionKind.VERSE

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (!previousWasBreak) {
                    tokens += RawPlainToken.Break
                    previousWasBreak = true
                }
                continue
            }
            previousWasBreak = false

            val tagLabel = extractSectionTag(trimmed)
            if (tagLabel != null) {
                val kind = classifySectionKind(tagLabel)
                if (kind != SectionKind.INSTRUMENTAL_PAUSE) {
                    currentSectionKind = kind
                }
                tokens += RawPlainToken.Tag(label = tagLabel, kind = kind)
            } else {
                tokens += RawPlainToken.Line(
                    text = trimmed,
                    weight = estimateLineWeight(trimmed, currentSectionKind),
                )
            }
        }

        // Limpia saltos de estrofa al principio y al final
        while (tokens.firstOrNull() is RawPlainToken.Break) {
            tokens.removeAt(0)
        }
        while (tokens.lastOrNull() is RawPlainToken.Break) {
            tokens.removeAt(tokens.lastIndex)
        }

        val lyricCount = tokens.count { it is RawPlainToken.Line }
        if (lyricCount == 0) {
            return LyricsTimeline(
                items = emptyList(),
                syncMode = LyricsSyncMode.ESTIMATED,
                totalLyricLines = 0,
                defaultOffsetMs = defaultOffsetMs,
            )
        }

        val firstLyricTokenIndex = tokens.indexOfFirst { it is RawPlainToken.Line }
        val lastLyricTokenIndex = tokens.indexOfLast { it is RawPlainToken.Line }

        val startsWithIntroTag = tokens.take(firstLyricTokenIndex).any { token ->
            token is RawPlainToken.Tag && token.kind == SectionKind.INTRO
        }
        val hasTrailingOutroOrSilence = tokens.drop(lastLyricTokenIndex + 1).any { token ->
            token is RawPlainToken.Tag &&
                (token.kind == SectionKind.OUTRO || token.kind == SectionKind.INSTRUMENTAL_PAUSE)
        }

        // Reserva entrada y salida instrumentales realistas según estructura de la canción
        val leadInMs = when {
            effectiveDurationMs < 15_000L -> 0L
            startsWithIntroTag -> (effectiveDurationMs * 0.032f).roundToLong().coerceIn(1_400L, 4_200L)
            else -> (effectiveDurationMs * 0.062f).roundToLong().coerceIn(2_400L, 8_800L)
        }
        val tailOutMs = when {
            effectiveDurationMs < 15_000L -> 0L
            hasTrailingOutroOrSilence -> (effectiveDurationMs * 0.075f).roundToLong().coerceIn(2_800L, 11_000L)
            else -> (effectiveDurationMs * 0.045f).roundToLong().coerceIn(1_800L, 6_200L)
        }
        val singingWindowMs = (effectiveDurationMs - leadInMs - tailOutMs).coerceAtLeast(1_000L)

        // Detecta letras con doble espaciado entre casi cada verso para no inflar falsas pausas
        val breakCount = tokens.count { it is RawPlainToken.Break }
        val isDoubleSpacedLyrics = breakCount >= (lyricCount * 0.65f)
        val stanzaBreakWeight = if (isDoubleSpacedLyrics) 0.16f else 0.90f

        // Calcula pesos por token (solo dentro de la ventana cantable; tags vacíos como [Break] aportan pausa real)
        val tokenWeights = FloatArray(tokens.size)
        for (idx in tokens.indices) {
            if (idx < firstLyricTokenIndex || idx > lastLyricTokenIndex) {
                // Los tags iniciales/finales ya están reflejados en leadInMs y tailOutMs
                tokenWeights[idx] = 0f
                continue
            }
            val token = tokens[idx]
            tokenWeights[idx] = when (token) {
                is RawPlainToken.Line -> token.weight
                RawPlainToken.Break -> stanzaBreakWeight
                is RawPlainToken.Tag -> {
                    val nextNonBreak = ((idx + 1)..lastLyricTokenIndex)
                        .firstOrNull { tokens[it] !is RawPlainToken.Break }
                        ?.let { tokens[it] }
                    val isStandaloneInstrumental = token.kind == SectionKind.INSTRUMENTAL_PAUSE ||
                        (nextNonBreak is RawPlainToken.Tag)
                    when {
                        isStandaloneInstrumental -> 3.4f
                        token.kind == SectionKind.CHORUS || token.kind == SectionKind.BRIDGE -> 0.85f
                        else -> 0.65f
                    }
                }
            }
        }

        val totalWeight = tokenWeights.sum().coerceAtLeast(1f)

        val items = mutableListOf<LyricsItem>()
        var accumulatedWeight = 0f
        var lineOrder = 0
        var nextId = 0

        for (idx in tokens.indices) {
            val token = tokens[idx]
            val weight = tokenWeights[idx]
            when (token) {
                is RawPlainToken.Tag -> {
                    items += LyricsItem.SectionTag(id = nextId++, label = token.label)
                    accumulatedWeight += weight
                }

                RawPlainToken.Break -> {
                    items += LyricsItem.StanzaBreak(id = nextId++)
                    accumulatedWeight += weight
                }

                is RawPlainToken.Line -> {
                    val startFraction = (accumulatedWeight / totalWeight).coerceIn(0f, 1f)
                    accumulatedWeight += weight
                    val endFraction = (accumulatedWeight / totalWeight).coerceIn(startFraction, 1f)

                    val startMs = (leadInMs + (singingWindowMs * startFraction).roundToLong())
                        .coerceIn(0L, effectiveDurationMs)
                    val rawEndMs = (leadInMs + (singingWindowMs * endFraction).roundToLong())
                        .coerceAtMost(effectiveDurationMs)
                    val endMs = if (rawEndMs > startMs) rawEndMs else (startMs + 250L).coerceAtMost(effectiveDurationMs)

                    items += LyricsItem.LyricLine(
                        id = nextId++,
                        text = token.text,
                        startMs = startMs,
                        endMs = endMs,
                        lineOrder = lineOrder++,
                    )
                }
            }
        }

        return LyricsTimeline(
            items = items,
            syncMode = LyricsSyncMode.ESTIMATED,
            totalLyricLines = lyricCount,
            defaultOffsetMs = defaultOffsetMs,
        )
    }

    /**
     * Extrae la etiqueta normalizada en mayúsculas si [trimmedLine] es una marca de sección o indicación
     * instrumental/escénica (`[Coro]`, `(Intro)`, `[ESTRIBILLO — PEGADIZO]`, `VERSO 1`, `Round 2`, etc.).
     */
    private fun extractSectionTag(trimmedLine: String): String? {
        if (trimmedLine.startsWith("[") && trimmedLine.endsWith("]") && trimmedLine.length <= 54) {
            return trimmedLine.trim('[', ']').trim().takeIf { it.isNotEmpty() }?.uppercase()
        }

        if (trimmedLine.startsWith("(") && trimmedLine.endsWith(")")) {
            val inner = trimmedLine.trim('(', ')').trim()
            if (inner.isEmpty() || inner.contains("?")) return null
            val lower = inner.lowercase()
            val matchesStageCue = StageDirectionKeywords.any { keyword -> lower.contains(keyword) }
            if (matchesStageCue && inner.length <= 96) {
                return inner.uppercase()
            }
            if (inner.length <= 20 && !inner.contains(",") && !inner.contains(".")) {
                return inner.uppercase()
            }
            return null
        }

        if (trimmedLine.length <= 36 && BareSectionHeaderRegex.matches(trimmedLine)) {
            return trimmedLine.trim().uppercase()
        }

        return null
    }

    private fun classifySectionKind(labelUpper: String): SectionKind = when {
        labelUpper.contains("BREAK") ||
            labelUpper.contains("INSTRUMENTAL") ||
            labelUpper.contains("SILENCIO") ||
            labelUpper.contains("SOLO") ||
            labelUpper.contains("BEAT") ||
            labelUpper.contains("ACORDE") ||
            labelUpper.contains("EFECTO") ||
            labelUpper.contains("COMPÁS") ||
            labelUpper.contains("COMPAS") ||
            labelUpper.contains("RESPIRA") -> SectionKind.INSTRUMENTAL_PAUSE

        labelUpper.contains("DOBLE TEMPO") ||
            labelUpper.contains("VELOCIDAD") ||
            labelUpper.contains("FAST FLOW") ||
            labelUpper.contains("BPS 180") ||
            labelUpper == "RAP" -> SectionKind.RAP_FAST

        labelUpper.contains("INTRO") -> SectionKind.INTRO
        labelUpper.contains("OUTRO") || labelUpper.contains("FINAL") && !labelUpper.contains("CORO") && !labelUpper.contains("ESTRIBILLO") && !labelUpper.contains("VERSE") -> SectionKind.OUTRO
        labelUpper.contains("PRE-CORO") || labelUpper.contains("PRECORO") || labelUpper.contains("PRE-ESTRIBILLO") || labelUpper.contains("PREESTRIBILLO") -> SectionKind.PRE_CHORUS
        labelUpper.contains("CORO") || labelUpper.contains("CHORUS") || labelUpper.contains("ESTRIBILLO") || labelUpper.contains("HOOK") -> SectionKind.CHORUS
        labelUpper.contains("PUENTE") || labelUpper.contains("BRIDGE") -> SectionKind.BRIDGE
        labelUpper.contains("VERSO") || labelUpper.contains("VERSE") || labelUpper.contains("ROUND") -> SectionKind.VERSE
        else -> SectionKind.OTHER
    }

    /**
     * Pondera la duración estimada de un verso según densidad fonética/silábica, palabras,
     * pausas de puntuación, alargamientos vocálicos, repeticiones explícitas (`x2`) y cadencia de sección.
     * Sin recorte artificial a 72 caracteres para no descuadrar barras largas o párrafos de rap.
     */
    private fun estimateLineWeight(text: String, sectionKind: SectionKind): Float {
        val repeatMatch = RepeatMarkerRegex.find(text)
        val repeatMultiplier = repeatMatch?.let { match ->
            (match.groupValues[1].ifEmpty { match.groupValues[2] }.toIntOrNull() ?: 1).coerceIn(1, 4)
        } ?: 1
        val cleaned = if (repeatMatch != null) {
            text.removeRange(repeatMatch.range).trim()
        } else {
            text
        }

        val words = cleaned.split(WhitespaceRegex).filter { it.isNotBlank() }
        if (words.isEmpty()) return 1.0f

        var syllables = 0f
        for (word in words) {
            val clusters = VowelClusterRegex.findAll(word).count()
            syllables += max(1, clusters).toFloat()
        }

        // Alargamientos expresivos ("Perdóoooonalo", "abraaaaaaaza", "bieeen") suelen sostener nota
        val stretchUnits = StretchedLettersRegex.findAll(cleaned).sumOf { match ->
            (match.value.length - 2).coerceAtMost(5)
        } * 0.45f

        // Pausas respiratorias / fraseo en puntuación interna y puntos suspensivos
        val ellipsisCount = EllipsisRegex.findAll(cleaned).count()
        val innerPauses = cleaned.count { it == ',' || it == ';' || it == ':' || it == '/' }
        val internalSentenceBreaks = InternalSentenceBreakRegex.findAll(cleaned).count()
        val punctuationUnits = (ellipsisCount * 1.35f) + (innerPauses * 0.55f) + (internalSentenceBreaks * 1.15f)

        val sectionTempoFactor = when (sectionKind) {
            SectionKind.RAP_FAST -> 0.74f
            SectionKind.CHORUS -> 1.08f
            SectionKind.BRIDGE -> 1.08f
            SectionKind.INTRO, SectionKind.OUTRO -> 1.05f
            SectionKind.PRE_CHORUS -> 1.03f
            SectionKind.VERSE, SectionKind.INSTRUMENTAL_PAUSE, SectionKind.OTHER -> 1.0f
        }

        // Base de cadencia por verso + densidad silábica real, escalada en unidades comparables a breaks
        val rawUnits = (1.6f + syllables + stretchUnits + punctuationUnits) * sectionTempoFactor * repeatMultiplier
        return (rawUnits / 7.5f).coerceAtLeast(0.45f)
    }
}
