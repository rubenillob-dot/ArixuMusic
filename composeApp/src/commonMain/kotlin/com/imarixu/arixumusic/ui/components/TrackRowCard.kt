package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val TrackCardShape = RoundedCornerShape(16.dp)
private val EraBadgeShape = RoundedCornerShape(6.dp)

/**
 * Tarjeta horizontal reutilizable para listar temazos de la comunidad.
 * Recibe primitivos y objetos `@Immutable` y memoriza textos derivados para maximizar skips.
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
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isCurrentTrack) {
        accentColor.copy(alpha = 0.14f)
    } else {
        ArixuColors.Surface
    }
    val borderColor = if (isCurrentTrack) {
        accentColor.copy(alpha = 0.55f)
    } else {
        ArixuColors.BorderSubtle.copy(alpha = 0.65f)
    }

    val subtitleText = remember(track.credits.lyricists, track.style) {
        val briefCredits = track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
        "$briefCredits · ${track.style}"
    }
    val formattedDuration = remember(track.durationSec) {
        formatTimeSeconds(track.durationSec)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackCardShape)
            .clickable(onClick = onClick),
        shape = TrackCardShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArtwork(
                title = track.title,
                coverUrl = track.coverUrl,
                accentColor = accentColor,
                size = 50.dp,
                cornerRadius = 12.dp,
                isPlayingIndicator = isCurrentTrack && isPlaying,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrentTrack) accentColor else ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (eraLabel != null || track.isFeatured) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (eraLabel != null) {
                            Surface(
                                shape = EraBadgeShape,
                                color = accentColor.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = eraLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = formattedDuration,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArixuColors.TextMuted,
                        )
                    }
                }
            }

            if (eraLabel == null && !track.isFeatured) {
                Text(
                    text = formattedDuration,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextMuted,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = if (isFavorite) ArixuIcons.HeartFilled else ArixuIcons.HeartOutline,
                    contentDescription = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                    tint = if (isFavorite) accentColor else ArixuColors.TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
