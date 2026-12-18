package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val TrackCardShape = RoundedCornerShape(10.dp)

/**
 * Fila editorial de tracklist para listar canciones comunitarias:
 * - Numeración tabulada opcional (`01`, `02`...) a la izquierda.
 * - Superficie limpia con borde fino de 1px al estar activa (`isCurrentTrack`).
 * - Portada cuadrada nítida, título, créditos y duración alineados con icono de favorito Arixu.
 */
@Composable
fun TrackRowCard(
    track: Track,
    accentColor: Color,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    eraLabel: String? = null,
    trackNumber: Int? = null,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isCurrentTrack) {
        ArixuColors.Surface
    } else {
        Color.Transparent
    }
    val borderStroke = if (isCurrentTrack) {
        BorderStroke(1.dp, accentColor.copy(alpha = 0.52f))
    } else {
        null
    }

    val subtitleText = remember(track.credits.lyricists, eraLabel) {
        val briefCredits = track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
        if (!eraLabel.isNullOrBlank()) "$briefCredits · $eraLabel" else briefCredits
    }
    val formattedDuration = remember(track.durationSec) {
        formatTimeSeconds(track.durationSec)
    }
    val formattedNumber = remember(trackNumber) {
        trackNumber?.toString()?.padStart(2, '0')
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackCardShape)
            .clickable(onClick = onClick),
        shape = TrackCardShape,
        color = containerColor,
        border = borderStroke,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (formattedNumber != null) {
                Box(
                    modifier = Modifier.width(26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = formattedNumber,
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 0.5.sp,
                        ),
                        fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrentTrack) ArixuColors.AccentActive else ArixuColors.TextMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            CoverArtwork(
                title = track.title,
                coverUrl = track.coverUrl,
                accentColor = accentColor,
                size = 46.dp,
                cornerRadius = 8.dp,
                isPlayingIndicator = isCurrentTrack && isPlaying,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrentTrack) ArixuColors.AccentActive else ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = formattedDuration,
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextMuted,
            )

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(38.dp),
            ) {
                ArixuFavoriteIcon(
                    isFavorite = isFavorite,
                    size = 26.dp,
                )
            }
        }
    }
}
