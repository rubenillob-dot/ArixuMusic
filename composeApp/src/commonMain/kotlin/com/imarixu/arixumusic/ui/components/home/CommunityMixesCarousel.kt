package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.state.CommunityMixUi
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val MixCardShape = RoundedCornerShape(12.dp)
private val MixCardWidth = 164.dp
private val MixCardHeight = 180.dp

/**
 * Carrusel horizontal "Mixes de la Comunidad" estilo Spotify Daily Mixes:
 * tarjeta cuadrada con degradado basado en `Era.accentHex`, icono pequeño arriba a la izquierda,
 * título grande superpuesto, composición visual de portadas en la parte inferior y créditos debajo.
 */
@Composable
fun CommunityMixesCarousel(
    mixes: List<CommunityMixUi>,
    onOpenPlaylist: (Playlist) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (mixes.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Mixes de la Comunidad",
            style = MaterialTheme.typography.titleLarge,
            color = ArixuColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(
                items = mixes,
                key = { "mix-${it.playlist.id}" },
                contentType = { "community_mix_card" },
            ) { mix ->
                CommunityMixCard(
                    mix = mix,
                    onClick = { onOpenPlaylist(mix.playlist) },
                )
            }
        }
    }
}

@Composable
private fun CommunityMixCard(
    mix: CommunityMixUi,
    onClick: () -> Unit,
) {
    // Mezcla opaca sobre base morada oscura (#1A1130) para garantizar contraste > 4.5:1 con texto blanco
    // tanto en modo oscuro como en modo claro e incluso sobre Eras luminosas como el cian (#00E5FF)
    val cardBrush = remember(mix.accentColor) {
        val baseDark = Color(0xFF1A1130)
        Brush.verticalGradient(
            colors = listOf(
                lerp(baseDark, mix.accentColor, 0.42f),
                lerp(baseDark, mix.accentColor, 0.24f),
                Color(0xFF1D1336),
            ),
        )
    }

    Column(
        modifier = Modifier
            .width(MixCardWidth)
            .clip(MixCardShape)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(MixCardWidth)
                .height(MixCardHeight)
                .clip(MixCardShape)
                .background(brush = cardBrush),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
            ) {
                // Esquina superior izquierda: icono discreto + etiqueta MIX
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ArixuIcons.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = "MIX · ${mix.trackCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Título grande superpuesto estilo Daily Mix
                Text(
                    text = mix.playlist.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        lineHeight = 20.sp,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Respiro mínimo garantizado entre el título y la fila inferior de miniaturas
                Spacer(modifier = Modifier.height(14.dp))
                Spacer(modifier = Modifier.weight(1f))

                // Composición visual de portadas en la parte inferior
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val covers = mix.collageCoverUrls
                    if (covers.isNotEmpty()) {
                        covers.take(3).forEachIndexed { idx, url ->
                            val thumbSize = if (idx == 0) 44.dp else 38.dp
                            CoverArtwork(
                                title = mix.playlist.title,
                                coverUrl = url,
                                accentColor = mix.accentColor,
                                size = thumbSize,
                                cornerRadius = 6.dp,
                                modifier = Modifier.border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(6.dp),
                                ),
                            )
                        }
                    } else {
                        CoverArtwork(
                            title = mix.playlist.title,
                            coverUrl = mix.playlist.coverUrl,
                            accentColor = mix.accentColor,
                            size = 44.dp,
                            cornerRadius = 6.dp,
                        )
                    }
                }
            }

            // Franja inferior de acento estilo Daily Mix de Spotify
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(mix.accentColor),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = mix.playlist.title,
                style = MaterialTheme.typography.titleSmall,
                color = ArixuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = mix.authorsSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
    }
}
