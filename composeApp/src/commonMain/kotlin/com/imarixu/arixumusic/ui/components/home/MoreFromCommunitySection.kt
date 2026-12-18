package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.state.CommunityArtistUi
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val CreatorCardShape = RoundedCornerShape(14.dp)

/**
 * Sección editorial de creadores de la comunidad ("Voces del directo"):
 * - Cabecera con insignia cuadrada redondeada y etiqueta tipográfica con aire.
 * - Carrusel de fichas enmarcadas con borde fino de 1px y avatar circular nítido.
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                size = 42.dp,
                cornerRadius = 10.dp,
                modifier = Modifier.border(
                    width = 1.dp,
                    color = ArixuColors.BorderSubtle,
                    shape = RoundedCornerShape(10.dp),
                ),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = LocalAppStrings.current.homeCommunityAuthorsLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.3.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.TextMuted,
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = artists,
                key = { "artist-${it.name.lowercase()}" },
                contentType = { "circular_artist_card" },
            ) { artist ->
                EditorialArtistCard(
                    artist = artist,
                    onClick = { onSelectArtist(artist.name) },
                )
            }
        }
    }
}

@Composable
private fun EditorialArtistCard(
    artist: CommunityArtistUi,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(124.dp)
            .clip(CreatorCardShape)
            .clickable(onClick = onClick),
        shape = CreatorCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            CoverArtwork(
                title = artist.name,
                coverUrl = artist.coverUrl,
                accentColor = artist.accentColor,
                size = 76.dp,
                cornerRadius = 999.dp,
                modifier = Modifier.border(
                    width = 1.dp,
                    color = artist.accentColor.copy(alpha = 0.55f),
                    shape = CircleShape,
                ),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ArixuColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(artist.accentColor),
                    )
                    Text(
                        text = if (artist.trackCount == 1) "1 tema" else "${artist.trackCount} temas",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
