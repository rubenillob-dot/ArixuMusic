package com.imarixu.arixumusic.domain.lyrics

import com.imarixu.arixumusic.domain.model.PlaybackProgressState

/**
 * Utilidades puras y deterministas para interpolar la posición real de reproducción entre ticks
 * del reproductor (Android Media3 / Web HTML5 Audio) y aplicar ajuste fino de offset y antelación.
 */
object LyricsSyncClock {

    /**
     * Tope máximo de extrapolación cuando no llegan ticks nuevos (evita derrapes si la pestaña
     * o el motor de audio se detienen inesperadamente sin emitir pausa).
     */
    const val DEFAULT_MAX_EXTRAPOLATION_MS: Long = 650L

    /**
     * Antelación suave del auto-scroll respecto a la entrada de la siguiente línea mientras suena,
     * para que el verso llegue centrado al foco justo cuando empieza a cantarse.
     */
    const val DEFAULT_SCROLL_ANTICIPATION_MS: Long = 260L

    /**
     * Calcula la posición interpolada en milisegundos para la pista [expectedTrackId]:
     * - Si [progress] corresponde a otra pista anterior durante una transición, devuelve `0L`.
     * - Si está reproduciendo sin buffering (`isPlaying && !isBuffering`) y tiene una marca
     *   monotónica válida (`updatedAtMonotonicMs > 0`), suma el tiempo transcurrido acotado por
     *   [maxExtrapolationMs].
     * - Si está en pausa o haciendo buffering, congela exactamente en `progress.progressMs`.
     * - Respeta siempre el rango `[0L, effectiveDurationMs]`.
     */
    fun interpolatedPositionMs(
        progress: PlaybackProgressState,
        nowMonotonicMs: Long,
        expectedTrackId: String? = null,
        fallbackDurationMs: Long = 0L,
        maxExtrapolationMs: Long = DEFAULT_MAX_EXTRAPOLATION_MS,
    ): Long {
        if (expectedTrackId != null && progress.trackId != null && progress.trackId != expectedTrackId) {
            return 0L
        }

        val effectiveDurationMs = when {
            progress.durationMs > 0L -> progress.durationMs
            fallbackDurationMs > 0L -> fallbackDurationMs
            else -> 0L
        }

        val basePosMs = progress.progressMs.coerceAtLeast(0L)
        val deltaMs = if (progress.isPlaying && !progress.isBuffering && progress.updatedAtMonotonicMs > 0L) {
            (nowMonotonicMs - progress.updatedAtMonotonicMs)
                .coerceIn(0L, maxExtrapolationMs.coerceAtLeast(0L))
        } else {
            0L
        }

        val interpolated = basePosMs + deltaMs
        return if (effectiveDurationMs > 0L) {
            interpolated.coerceIn(0L, effectiveDurationMs)
        } else {
            interpolated.coerceAtLeast(0L)
        }
    }

    /**
     * Aplica el ajuste fino configurable [lyricOffsetMs] y una antelación opcional [anticipationMs]:
     * - `lyricOffsetMs > 0`: adelanta la letra (útil si el resaltado llega tarde respecto al audio).
     * - `lyricOffsetMs < 0`: atrasa la letra (útil si el resaltado se adelanta al audio).
     */
    fun applyOffsetAndAnticipation(
        positionMs: Long,
        lyricOffsetMs: Long = 0L,
        anticipationMs: Long = 0L,
    ): Long = (positionMs + lyricOffsetMs + anticipationMs).coerceAtLeast(0L)

    /**
     * Calcula la posición de audio a la que debe saltar el reproductor al pulsar un verso que inicia
     * en [lineStartMs], compensando [lyricOffsetMs] para que ese verso quede activo de inmediato.
     */
    fun seekPositionForLine(
        lineStartMs: Long,
        lyricOffsetMs: Long = 0L,
        durationMs: Long = 0L,
    ): Long {
        val raw = (lineStartMs - lyricOffsetMs).coerceAtLeast(0L)
        return if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
    }

    /**
     * Formatea el offset en segundos compactos con signo explícito (ej. `+0.50 s`, `-0.25 s`, `0.0 s`).
     */
    fun formatOffsetLabel(offsetMs: Long): String {
        if (offsetMs == 0L) return "0.0s"
        val sign = if (offsetMs > 0L) "+" else "-"
        val absMs = kotlin.math.abs(offsetMs)
        val wholeSeconds = absMs / 1_000L
        val hundredths = (absMs % 1_000L) / 10L
        return if (hundredths % 10L == 0L) {
            "$sign$wholeSeconds.${hundredths / 10L}s"
        } else {
            val padded = hundredths.toString().padStart(2, '0')
            "$sign$wholeSeconds.${padded}s"
        }
    }
}
