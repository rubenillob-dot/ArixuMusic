package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Portada visual reutilizable acentuada por la Era actual.
 * Memoriza monograma, forma y degradado para evitar asignaciones en recomposiciones.
 */
@Composable
fun CoverArtwork(
    title: String,
    accentColor: Color,
    size: Dp,
    cornerRadius: Dp = 14.dp,
    isPlayingIndicator: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val gradientBrush = remember(accentColor) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.30f),
                ArixuColors.SurfaceElevated,
            ),
        )
    }
    val borderColor = remember(accentColor) { accentColor.copy(alpha = 0.45f) }
    val monogram = remember(title) {
        title
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "AM" }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush = gradientBrush)
            .border(width = 1.dp, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.62f)
                .clip(CircleShape)
                .background(ArixuColors.Background.copy(alpha = 0.32f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (size >= 96.dp) {
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = ArixuColors.TextPrimary,
                )
            } else {
                Icon(
                    imageVector = ArixuIcons.MusicNote,
                    contentDescription = null,
                    tint = ArixuColors.TextPrimary.copy(alpha = 0.92f),
                    modifier = Modifier.size(size * 0.36f),
                )
            }
        }

        if (isPlayingIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .border(1.5.dp, ArixuColors.Background, CircleShape),
            )
        }
    }
}

/** Formatea una duración en milisegundos como `m:ss`. */
fun formatTimeMs(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1_000L).toInt()
    return formatTimeSeconds(totalSeconds)
}

/** Formatea una duración en segundos como `m:ss`. */
fun formatTimeSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    val paddedSeconds = if (seconds < 10) "0$seconds" else seconds.toString()
    return "$minutes:$paddedSeconds"
}
