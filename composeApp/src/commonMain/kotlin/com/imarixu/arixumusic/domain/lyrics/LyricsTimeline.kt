package com.imarixu.arixumusic.domain.lyrics

import androidx.compose.runtime.Immutable
import kotlin.math.roundToLong

/**
 * Estrategia de sincronización temporal aplicada a la letra de una pista:
 * - [TIMED_LRC]: la letra contiene marcas de tiempo reales (`[mm:ss.xx]` o `[mm:ss]`).
 * - [ESTIMATED]: la letra es texto plano y se calcula una progresión estimada segura
 *   ponderada por longitud de verso y pausas entre estrofas.
 */
enum class LyricsSyncMode {
    TIMED_LRC,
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
 * Línea temporal inmutable de letra preparada para seguimiento visual y scroll automático.
 * Totalmente desacoplada de Compose para facilitar su verificación unitaria multiplataforma.
 */
@Immutable
data class LyricsTimeline(
    val items: List<LyricsItem>,
    val syncMode: LyricsSyncMode,
    val totalLyricLines: Int,
) {
    val isEmpty: Boolean
        get() = totalLyricLines == 0

    /**
     * Devuelve el índice dentro de [items] correspondiente a la [LyricsItem.LyricLine] activa
     * para [positionMs], o `-1` si no hay líneas o la reproducción aún está antes del primer
     * marcador LRC en modo [LyricsSyncMode.TIMED_LRC].
     */
    fun findActiveItemIndex(positionMs: Long): Int {
        if (totalLyricLines == 0) return -1
        val safePos = positionMs.coerceAtLeast(0L)

        var firstLyricIndex = -1
        var lastStartedIndex = -1
        for (idx in items.indices) {
            val item = items[idx]
            if (item is LyricsItem.LyricLine) {
                if (firstLyricIndex == -1) {
                    firstLyricIndex = idx
                }
                if (item.startMs <= safePos) {
                    lastStartedIndex = idx
                } else {
                    break
                }
            }
        }

        if (lastStartedIndex != -1) return lastStartedIndex
        // En modo estimado, al abrir la letra en 0:00 destaca suavemente la primera línea para guiar la lectura
        return if (syncMode == LyricsSyncMode.ESTIMATED) firstLyricIndex else -1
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
 * 1. Formato LRC con marcas `[mm:ss]`, `[mm:ss.xx]`, `[mm:ss.xxx]`, múltiples marcas por línea
 *    y etiqueta opcional `[offset:±ms]`.
 * 2. Letras planas con etiquetas de sección (`[Intro]`, `(Coro)`, etc.) y separación de estrofas,
 *    generando una progresión temporal estimada, monotónica y segura aunque falte `durationMs`.
 */
object LyricsTimelineParser {

    private val LrcTimestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val LrcOffsetRegex = Regex("""^\[offset:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val LrcMetadataTagRegex = Regex("""^\[(ar|ti|al|by|length|re|ve):.*]$""", RegexOption.IGNORE_CASE)

    fun parse(
        rawLyrics: String?,
        durationMs: Long,
        fallbackDurationSec: Int = 0,
    ): LyricsTimeline {
        if (rawLyrics.isNullOrBlank()) {
            return LyricsTimeline(
                items = emptyList(),
                syncMode = LyricsSyncMode.ESTIMATED,
                totalLyricLines = 0,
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

        val lrcResult = tryParseLrc(normalizedLines, effectiveDurationMs)
        if (lrcResult != null) {
            return lrcResult
        }

        return parseEstimatedPlainLyrics(normalizedLines, effectiveDurationMs)
    }

    private fun tryParseLrc(
        lines: List<String>,
        effectiveDurationMs: Long,
    ): LyricsTimeline? {
        var offsetMs = 0L
        val timedEntries = mutableListOf<Pair<Long, String>>()

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            val offsetMatch = LrcOffsetRegex.matchEntire(trimmed)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }
            if (LrcMetadataTagRegex.matches(trimmed)) {
                continue
            }

            val matches = LrcTimestampRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) continue

            val cleanText = LrcTimestampRegex.replace(trimmed, "").trim()
            if (cleanText.isEmpty()) continue

            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: continue
                val seconds = match.groupValues[2].toLongOrNull() ?: continue
                val fractionRaw = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fractionRaw.length) {
                    0 -> 0L
                    1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                    else -> (fractionRaw.take(3).toLongOrNull() ?: 0L)
                }
                val rawTimeMs = (minutes * 60_000L) + (seconds * 1_000L) + millis + offsetMs
                timedEntries += rawTimeMs.coerceAtLeast(0L) to cleanText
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
        )
    }

    private sealed interface RawPlainToken {
        data class Tag(val label: String) : RawPlainToken
        data class Line(val text: String, val weight: Float) : RawPlainToken
        data object Break : RawPlainToken
    }

    private fun parseEstimatedPlainLyrics(
        lines: List<String>,
        effectiveDurationMs: Long,
    ): LyricsTimeline {
        val tokens = mutableListOf<RawPlainToken>()
        var previousWasBreak = true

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

            val isBracketTag = (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length <= 36) ||
                (trimmed.startsWith("(") && trimmed.endsWith(")") && trimmed.length <= 28 && !trimmed.contains("?"))

            if (isBracketTag) {
                val label = trimmed.trim('[', ']', '(', ')').trim().uppercase()
                if (label.isNotEmpty()) {
                    tokens += RawPlainToken.Tag(label)
                }
            } else {
                val charWeight = trimmed.length.coerceIn(8, 72) / 40f
                tokens += RawPlainToken.Line(
                    text = trimmed,
                    weight = 1.0f + charWeight,
                )
            }
        }

        val lyricCount = tokens.count { it is RawPlainToken.Line }
        if (lyricCount == 0) {
            return LyricsTimeline(
                items = emptyList(),
                syncMode = LyricsSyncMode.ESTIMATED,
                totalLyricLines = 0,
            )
        }

        // Reserva una pequeña entrada/salida proporcional para que la estimación respire con la música
        val leadInMs = if (effectiveDurationMs >= 18_000L) {
            minOf((effectiveDurationMs * 0.045f).roundToLong(), 5_000L)
        } else {
            0L
        }
        val tailOutMs = if (effectiveDurationMs >= 18_000L) {
            minOf((effectiveDurationMs * 0.045f).roundToLong(), 5_000L)
        } else {
            0L
        }
        val singingWindowMs = (effectiveDurationMs - leadInMs - tailOutMs).coerceAtLeast(1_000L)

        val totalWeight = tokens.fold(0f) { acc, token ->
            acc + when (token) {
                is RawPlainToken.Line -> token.weight
                is RawPlainToken.Tag -> 0.42f
                RawPlainToken.Break -> 0.52f
            }
        }.coerceAtLeast(1f)

        val items = mutableListOf<LyricsItem>()
        var accumulatedWeight = 0f
        var lineOrder = 0
        var nextId = 0

        for (token in tokens) {
            when (token) {
                is RawPlainToken.Tag -> {
                    items += LyricsItem.SectionTag(id = nextId++, label = token.label)
                    accumulatedWeight += 0.42f
                }

                RawPlainToken.Break -> {
                    items += LyricsItem.StanzaBreak(id = nextId++)
                    accumulatedWeight += 0.52f
                }

                is RawPlainToken.Line -> {
                    val startFraction = (accumulatedWeight / totalWeight).coerceIn(0f, 1f)
                    accumulatedWeight += token.weight
                    val endFraction = (accumulatedWeight / totalWeight).coerceIn(startFraction, 1f)

                    val startMs = leadInMs + (singingWindowMs * startFraction).roundToLong()
                    val endMs = (leadInMs + (singingWindowMs * endFraction).roundToLong())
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

        return LyricsTimeline(
            items = items,
            syncMode = LyricsSyncMode.ESTIMATED,
            totalLyricLines = lyricCount,
        )
    }
}
