package com.imarixu.arixumusic.ui.components.mood

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.mood.MoodEmotion
import com.imarixu.arixumusic.domain.mood.MoodRecommendation
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.components.formatTimeSeconds
import com.imarixu.arixumusic.ui.theme.contrastingInkOn

/**
 * Vista de resultado tras elegir una emoción:
 * - Tira compacta de cambio rápido entre emociones.
 * - Frase aleatoria en español con tono cercano a la comunidad de ImArixu.
 * - Tarjeta del temazo recomendado filtrado del catálogo real (con fallback seguro si aún carga).
 * - Acciones claras: **Escuchar temazo**, **Otra recomendación** y **Entrar a ArixuMusic**.
 */
@Composable
fun MoodRecommendationSection(
    emotions: List<MoodEmotion>,
    recommendation: MoodRecommendation,
    palette: MoodVisualPalette,
    brandPurple: Color,
    isCatalogLoading: Boolean,
    isRecommendedTrackPlaying: Boolean,
    onSwitchMood: (MoodEmotion) -> Unit,
    onPlayRecommendedTrack: (Track) -> Unit,
    onRequestAnotherRecommendation: () -> Unit,
    onEnterApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(22.dp)
    val glassSurface = Color(0xFF101018).copy(alpha = 0.84f)
    val borderBrush = remember(palette, brandPurple) {
        Brush.linearGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.72f),
                brandPurple.copy(alpha = 0.45f),
                palette.secondary.copy(alpha = 0.58f),
            ),
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Selector compacto superior para cambiar de emoción al vuelo sin perder fluidez
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            emotions.forEach { emotion ->
                val active = emotion == recommendation.mood
                val emoPalette = remember(emotion) { moodVisualPaletteFor(emotion) }
                val chipShape = RoundedCornerShape(999.dp)
                Surface(
                    modifier = Modifier
                        .clip(chipShape)
                        .clickable(role = Role.Button) { onSwitchMood(emotion) },
                    shape = chipShape,
                    color = if (active) {
                        emoPalette.primary.copy(alpha = 0.24f)
                    } else {
                        Color.White.copy(alpha = 0.06f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (active) emoPalette.primary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(emoPalette.primary),
                        )
                        Text(
                            text = emotion.shortLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) Color.White else Color.White.copy(alpha = 0.76f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Tarjeta de frase motivadora con toque cercano a ImArixu
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = glassSurface,
            border = BorderStroke(1.2.dp, borderBrush),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(palette.orbTop, palette.orbBottom),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        MoodOrbExpressionGlyph(
                            mood = recommendation.mood,
                            tint = Color(0xFF111322),
                            size = 24.dp,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MOOD DE HOY · ${recommendation.mood.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = recommendation.mood.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Text(
                    text = "“${recommendation.phrase}”",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontStyle = FontStyle.Italic,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White.copy(alpha = 0.96f),
                )
            }
        }

        // Tarjeta de canción recomendada del catálogo real (con fallback seguro si aún está cargando)
        val recommendedTrack = recommendation.track
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = Color(0xFF12121B).copy(alpha = 0.90f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
            if (recommendedTrack != null) {
                val authors = remember(recommendedTrack.credits.lyricists) {
                    recommendedTrack.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
                }
                val durationLabel = remember(recommendedTrack.durationSec) {
                    formatTimeSeconds(recommendedTrack.durationSec)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (recommendation.isFallbackTrack) {
                                "SUGERENCIA DEL CATÁLOGO"
                            } else {
                                "TEMAZO RECOMENDADO PARA TU MOOD"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White.copy(alpha = 0.66f),
                        )

                        recommendation.eraName?.let { eraLabel ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.primary.copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, palette.primary.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = eraLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CoverArtwork(
                            title = recommendedTrack.title,
                            coverUrl = recommendedTrack.coverUrl,
                            accentColor = palette.primary,
                            size = 66.dp,
                            cornerRadius = 14.dp,
                            isPlayingIndicator = isRecommendedTrackPlaying,
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = recommendedTrack.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$authors · $durationLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.74f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            recommendedTrack.loreNote?.takeIf(String::isNotBlank)?.let { lore ->
                                Text(
                                    text = lore,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.primary.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Acción principal: Escuchar temazo
                    val primaryCtaShape = RoundedCornerShape(14.dp)
                    val primaryCtaBg = Brush.horizontalGradient(
                        colors = listOf(
                            brandPurple,
                            palette.primary,
                            palette.secondary,
                        ),
                    )
                    val primaryInk = contrastingInkOn(palette.primary)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(primaryCtaShape)
                            .background(brush = primaryCtaBg)
                            .clickable(role = Role.Button) { onPlayRecommendedTrack(recommendedTrack) }
                            .padding(vertical = 13.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Play,
                                contentDescription = null,
                                tint = primaryInk,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (isRecommendedTrackPlaying) {
                                    "Seguir escuchando este temazo"
                                } else {
                                    "Escuchar temazo"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = primaryInk,
                            )
                        }
                    }
                }
            } else {
                // Fallback seguro si el catálogo aún está cargando o está vacío temporalmente
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (isCatalogLoading) {
                        CircularProgressIndicator(
                            color = palette.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = ArixuIcons.MusicNote,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = if (isCatalogLoading) {
                                "Preparando tu temazo de ArixuMusic..."
                            } else {
                                "Catálogo comunitario listo al entrar"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = if (isCatalogLoading) {
                                "En cuanto termine la sincronización verás aquí la canción recomendada."
                            } else {
                                "Entra en ArixuMusic para explorar todos los temazos del canal."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }
        }

        // Acciones secundarias claras: Otra recomendación / frase + Entrar a ArixuMusic
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val secondaryShape = RoundedCornerShape(14.dp)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(secondaryShape)
                    .clickable(role = Role.Button, onClick = onRequestAnotherRecommendation),
                shape = secondaryShape,
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ArixuIcons.Refresh,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Otra recomendación",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(secondaryShape)
                    .clickable(role = Role.Button, onClick = onEnterApp),
                shape = secondaryShape,
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Entrar a ArixuMusic",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = ArixuIcons.ChevronRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
