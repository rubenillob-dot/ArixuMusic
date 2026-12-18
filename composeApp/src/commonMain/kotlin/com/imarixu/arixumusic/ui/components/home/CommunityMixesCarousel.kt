package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.state.CommunityMixUi
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val EditorialMixCardShape = RoundedCornerShape(16.dp)
private val EditorialMixCardWidth = 236.dp

/**
 * Carrusel editorial "Mixes de la Comunidad":
 * - Rompe el formato cuadrado genérico con tarjetas numeradas (`01`, `02`, `03`...) con borde de 1px.
 * - Título único (sin duplicación interna/externa), collage asimétrico alternado por índice
 *   y aire tipográfico limpio para los créditos de la comunidad.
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "EDICIÓN COMUNITARIA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.AccentActive,
                )
                Text(
                    text = LocalAppStrings.current.homeCommunityMixesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = ArixuColors.TextPrimary,
                )
            }

            Text(
                text = "${mixes.size.toString().padStart(2, '0')} VOL.",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                color = ArixuColors.TextMuted,
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(
                items = mixes,
                key = { _, mix -> "mix-${mix.playlist.id}" },
                contentType = { _, _ -> "community_mix_card" },
            ) { index, mix ->
                EditorialCommunityMixCard(
                    issueNumber = index + 1,
                    mix = mix,
                    invertAsymmetry = index % 2 == 1,
                    onClick = { onOpenPlaylist(mix.playlist) },
                )
            }
        }
    }
}

@Composable
private fun EditorialCommunityMixCard(
    issueNumber: Int,
    mix: CommunityMixUi,
    invertAsymmetry: Boolean,
    onClick: () -> Unit,
) {
    val issueTag = issueNumber.toString().padStart(2, '0')
    val tracksLabel = if (mix.trackCount == 1) "1 PISTA" else "${mix.trackCount} PISTAS"
    val covers = mix.collageCoverUrls.ifEmpty { listOfNotNull(mix.playlist.coverUrl.takeIf(String::isNotBlank)) }

    Surface(
        modifier = Modifier
            .width(EditorialMixCardWidth)
            .clip(EditorialMixCardShape)
            .clickable(onClick = onClick),
        shape = EditorialMixCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cabecera editorial: numeración + punto de Era + contador de pistas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = issueTag,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.0.sp,
                        ),
                        color = ArixuColors.TextPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(mix.accentColor),
                    )
                    Text(
                        text = mix.eraName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ArixuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(108.dp),
                    )
                }

                Text(
                    text = tracksLabel,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = ArixuColors.TextSecondary,
                )
            }

            // Collage asimétrico alternado para evitar repetición monótona
            AsymmetricMixCollage(
                title = mix.playlist.title,
                covers = covers,
                accentColor = mix.accentColor,
                invertOrder = invertAsymmetry,
                issueTag = issueTag,
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = ArixuColors.BorderSubtle.copy(alpha = 0.7f),
            )

            // Bloque tipográfico limpio con título único (sin duplicación)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(mix.accentColor),
                    )
                    Text(
                        text = "MIX $issueTag",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                        color = ArixuColors.TextMuted,
                    )
                }

                Text(
                    text = mix.playlist.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 21.sp,
                    ),
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = mix.authorsSummary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 16.sp,
                    ),
                    color = ArixuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(32.dp),
                )
            }
        }
    }
}

@Composable
private fun AsymmetricMixCollage(
    title: String,
    covers: List<String>,
    accentColor: Color,
    invertOrder: Boolean,
    issueTag: String,
) {
    val primaryCover = covers.getOrNull(0)
    val secondaryCover = covers.getOrNull(1)
    val tertiaryCover = covers.getOrNull(2)

    val heroTile: @Composable () -> Unit = {
        CoverArtwork(
            title = title,
            coverUrl = primaryCover,
            accentColor = accentColor,
            size = 132.dp,
            cornerRadius = 12.dp,
        )
    }

    val sideStack: @Composable () -> Unit = {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (secondaryCover != null) {
                CoverArtwork(
                    title = title,
                    coverUrl = secondaryCover,
                    accentColor = accentColor,
                    size = 62.dp,
                    cornerRadius = 10.dp,
                )
            } else {
                EditorialAccentStamp(
                    label = "#$issueTag",
                    accentColor = accentColor,
                )
            }

            if (tertiaryCover != null) {
                CoverArtwork(
                    title = title,
                    coverUrl = tertiaryCover,
                    accentColor = accentColor,
                    size = 62.dp,
                    cornerRadius = 10.dp,
                )
            } else {
                EditorialAccentStamp(
                    label = "MIX",
                    accentColor = accentColor,
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (invertOrder) {
            sideStack()
            Spacer(modifier = Modifier.weight(1f))
            heroTile()
        } else {
            heroTile()
            Spacer(modifier = Modifier.weight(1f))
            sideStack()
        }
    }
}

@Composable
private fun EditorialAccentStamp(
    label: String,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.size(62.dp),
        shape = RoundedCornerShape(10.dp),
        color = ArixuColors.SurfaceElevated,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                ),
                color = ArixuColors.TextSecondary,
            )
        }
    }
}
