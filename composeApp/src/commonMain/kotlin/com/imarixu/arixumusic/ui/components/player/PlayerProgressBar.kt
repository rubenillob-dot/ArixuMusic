package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.ui.components.formatTimeSeconds
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow

/**
 * Barra de progreso interactiva con tiempos (transcurrido a la izquierda y duración total a la derecha).
 * Aísla la colección de [progressStateFlow] para evitar recomponer el resto del reproductor o `LyricsView`.
 */
@Composable
fun PlayerProgressBar(
    trackId: String,
    fallbackDurationSec: Int,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    activeColor: Color = ArixuColors.AccentActive,
    onSeekTo: (Long) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val progress by progressStateFlow.collectAsState()
    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    var scrubbingFraction by remember(trackId) { mutableStateOf(0f) }

    val effectiveDurationMs = if (progress.durationMs > 0L) {
        progress.durationMs
    } else {
        fallbackDurationSec.coerceAtLeast(0) * 1_000L
    }
    val displayedFraction = if (isScrubbing) {
        scrubbingFraction
    } else if (effectiveDurationMs > 0L) {
        (progress.progressMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedProgressMs = if (isScrubbing) {
        (scrubbingFraction * effectiveDurationMs).toLong()
    } else {
        progress.progressMs
    }

    val elapsedSec = (displayedProgressMs / 1_000L).toInt()
    val totalSec = (effectiveDurationMs / 1_000L).toInt()
    val elapsedText = remember(elapsedSec) { formatTimeSeconds(elapsedSec) }
    val totalText = remember(totalSec) { formatTimeSeconds(totalSec) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = elapsedText,
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextSecondary,
            )
            Text(
                text = totalText,
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextSecondary,
            )
        }

        Slider(
            value = displayedFraction.coerceIn(0f, 1f),
            onValueChange = { fraction ->
                isScrubbing = true
                scrubbingFraction = fraction
            },
            onValueChangeFinished = {
                val targetMs = (scrubbingFraction * effectiveDurationMs).toLong()
                isScrubbing = false
                onSeekTo(targetMs)
            },
            modifier = if (compact) Modifier.fillMaxWidth().height(30.dp) else Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = ArixuColors.TextPrimary.copy(alpha = 0.22f),
            ),
        )
    }
}
