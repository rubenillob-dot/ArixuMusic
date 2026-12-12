package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.state.CommunityArtistUi
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Sección "Más de [Era / Comunidad]" inspirada en Spotify ("MÁS COMO..."):
 * - Cabecera con avatar circular pequeño a la izquierda, etiqueta en mayúsculas sutiles arriba y nombre grande debajo.
 * - Carrusel horizontal de tarjetas con imagen CIRCULAR y nombre centrado debajo para navegar por autores.
 */
@Composable
fun MoreFromCommunitySection(
    headerTitle: String,
    headerCoverUrl: String?,
    headerAccentColor: Color,
    artists: List<CommunityArtistUi>,
    onSelectArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (artists.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CoverArtwork(
                title = headerTitle,
                coverUrl = headerCoverUrl,
                accentColor = headerAccentColor,
                size = 46.dp,
                cornerRadius = 999.dp,
                modifier = Modifier.border(
                    width = 1.5.dp,
                    color = headerAccentColor.copy(alpha = 0.65f),
                    shape = CircleShape,
                ),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "MÁS DE LA COMUNIDAD",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArixuColors.TextSecondary,
                )
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(
                items = artists,
                key = { "artist-${it.name.lowercase()}" },
                contentType = { "circular_artist_card" },
            ) { artist ->
                CircularArtistCard(
                    artist = artist,
                    onClick = { onSelectArtist(artist.name) },
                )
            }
        }
    }
}

@Composable
private fun CircularArtistCard(
    artist: CommunityArtistUi,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(114.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CoverArtwork(
            title = artist.name,
            coverUrl = artist.coverUrl,
            accentColor = artist.accentColor,
            size = 106.dp,
            cornerRadius = 999.dp,
            modifier = Modifier.border(
                width = 1.5.dp,
                color = artist.accentColor.copy(alpha = 0.45f),
                shape = CircleShape,
            ),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = ArixuColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (artist.trackCount == 1) "1 temazo" else "${artist.trackCount} temazos",
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
