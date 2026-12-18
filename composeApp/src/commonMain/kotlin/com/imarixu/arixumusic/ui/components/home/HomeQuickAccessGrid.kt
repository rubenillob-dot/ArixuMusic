package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Playlist
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuFavoritesArtworkBox
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val QuickTileShape = RoundedCornerShape(12.dp)
private val QuickTileHeight = 64.dp

@Immutable
private sealed interface QuickAccessItem {
    val id: String
    val title: String
    val subtitle: String
    val tag: String
    val dotColor: Color?

    data class Favorites(
        override val id: String = "quick-favorites",
        override val title: String = "Tus Favoritos",
        override val subtitle: String,
        override val tag: String = "CRATE",
        override val dotColor: Color? = null,
    ) : QuickAccessItem

    data class PlaylistTile(
        val playlist: Playlist,
        val accentColor: Color,
        override val id: String = "quick-pl-${playlist.id}",
        override val title: String = playlist.title,
        override val subtitle: String,
        override val tag: String = "LISTA",
        override val dotColor: Color? = accentColor,
    ) : QuickAccessItem

    data class TrackTile(
        val track: Track,
        val accentColor: Color,
        override val id: String = "quick-trk-${track.id}",
        override val title: String = track.title,
        override val subtitle: String,
        override val tag: String = "PISTA",
        override val dotColor: Color? = accentColor,
    ) : QuickAccessItem
}

/**
 * Índice rápido de 2 columnas con estética editorial de borde fino (1px) y superficies sobrias:
 * miniatura enmarcada con respiro interior, micro-etiqueta de tipo y acento controlado por Era.
 */
@Composable
fun HomeQuickAccessGrid(
    catalogUi: CatalogUiModel,
    favoriteCount: Int,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayTrack: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = remember(catalogUi, favoriteCount) {
        buildList<QuickAccessItem> {
            add(
                QuickAccessItem.Favorites(
                    subtitle = if (favoriteCount == 1) "1 temazo" else "$favoriteCount temazos",
                ),
            )

            val orderedPlaylists = buildList {
                catalogUi.featuredPlaylist?.let(::add)
                catalogUi.catalog.playlists.forEach { pl ->
                    if (none { it.id == pl.id }) add(pl)
                }
            }
            orderedPlaylists.take(4).forEach { playlist ->
                val trackCount = catalogUi.tracksForPlaylist(playlist.id).size
                add(
                    QuickAccessItem.PlaylistTile(
                        playlist = playlist,
                        accentColor = catalogUi.accentForEra(playlist.eraId),
                        subtitle = "$trackCount temazos",
                    ),
                )
            }

            val remaining = 6 - size
            if (remaining > 0) {
                catalogUi.latestTracks.take(remaining).forEach { track ->
                    val author = track.credits.lyricists.firstOrNull().orEmpty().ifBlank { "Comunidad" }
                    add(
                        QuickAccessItem.TrackTile(
                            track = track,
                            accentColor = catalogUi.accentForEra(track.eraId),
                            subtitle = author,
                        ),
                    )
                }
            }
        }.take(6)
    }

    val rows = remember(items) { items.chunked(2) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { item ->
                    QuickAccessTile(
                        item = item,
                        onClick = {
                            when (item) {
                                is QuickAccessItem.Favorites -> onOpenFavorites()
                                is QuickAccessItem.PlaylistTile -> onOpenPlaylist(item.playlist)
                                is QuickAccessItem.TrackTile -> onPlayTrack(item.track)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    item: QuickAccessItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resolvedDotColor = item.dotColor ?: ArixuColors.AccentActive

    Surface(
        modifier = modifier
            .height(QuickTileHeight)
            .clip(QuickTileShape)
            .clickable(onClick = onClick),
        shape = QuickTileShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (item) {
                is QuickAccessItem.Favorites -> {
                    ArixuFavoritesArtworkBox(
                        size = 50.dp,
                        cornerRadius = 8.dp,
                        contentDescription = "Tus Favoritos",
                    )
                }

                is QuickAccessItem.PlaylistTile -> {
                    CoverArtwork(
                        title = item.playlist.title,
                        coverUrl = item.playlist.coverUrl,
                        accentColor = item.accentColor,
                        size = 50.dp,
                        cornerRadius = 8.dp,
                    )
                }

                is QuickAccessItem.TrackTile -> {
                    CoverArtwork(
                        title = item.track.title,
                        coverUrl = item.track.coverUrl,
                        accentColor = item.accentColor,
                        size = 50.dp,
                        cornerRadius = 8.dp,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(resolvedDotColor),
                    )
                    Text(
                        text = item.tag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                        ),
                        color = ArixuColors.TextMuted,
                        maxLines = 1,
                    )
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
