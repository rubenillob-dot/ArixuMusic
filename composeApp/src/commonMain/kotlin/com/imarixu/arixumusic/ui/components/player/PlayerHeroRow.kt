package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork

/**
 * Bloque principal de la canción en la zona inferior-media del reproductor panorámico:
 * - Izquierda: carátula cuadrada con esquinas redondeadas limpias y sombra sutil.
 * - Derecha: título grande en negrita + autores (`credits.lyricists`) y créditos discretos
 *   (`producersOrTools` / `featuredIn`).
 * - Opcionalmente muestra una ficha compacta y expandible con el `loreNote` del directo.
 */
@Composable
fun PlayerHeroRow(
    track: Track,
    accentColor: Color,
    isPlaying: Boolean,
    isWideLayout: Boolean,
    showLoreNote: Boolean,
    modifier: Modifier = Modifier,
) {
    val coverSize = if (isWideLayout) 136.dp else 94.dp
    val coverRadius = if (isWideLayout) 14.dp else 12.dp
    val titleSize = if (isWideLayout) 30.sp else 22.sp
    val titleLineHeight = if (isWideLayout) 36.sp else 27.sp

    val lyricistsText = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val secondaryMeta = remember(track.credits.featuredIn, track.credits.producersOrTools, track.style) {
        buildList {
            track.credits.featuredIn?.takeIf { it.isNotBlank() }?.let(::add)
            val tools = track.credits.producersOrTools
                .filter { it.isNotBlank() && !it.equals("Comunidad ImArixu", ignoreCase = true) }
            if (tools.isNotEmpty()) {
                add(tools.joinToString(", "))
            } else if (isEmpty() && track.style.isNotBlank()) {
                add(track.style)
            }
        }.joinToString(" · ")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            CoverArtwork(
                title = track.title,
                coverUrl = track.coverUrl,
                accentColor = accentColor,
                size = coverSize,
                cornerRadius = coverRadius,
                isPlayingIndicator = isPlaying,
                modifier = Modifier
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(coverRadius))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(coverRadius),
                    ),
            )

            Spacer(modifier = Modifier.width(if (isWideLayout) 20.dp else 14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = titleSize,
                        lineHeight = titleLineHeight,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = lyricistsText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = if (isWideLayout) 17.sp else 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (secondaryMeta.isNotBlank()) {
                    Text(
                        text = secondaryMeta,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (showLoreNote) {
            track.loreNote?.takeIf { it.isNotBlank() }?.let { lore ->
                CompactLoreBanner(
                    loreNote = lore,
                    accentColor = accentColor,
                )
            }
        }
    }
}

@Composable
private fun CompactLoreBanner(
    loreNote: String,
    accentColor: Color,
) {
    var expanded by remember(loreNote) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = ArixuIcons.Sparkles,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(15.dp),
            )
            Text(
                text = loreNote,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = if (expanded) 8 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
