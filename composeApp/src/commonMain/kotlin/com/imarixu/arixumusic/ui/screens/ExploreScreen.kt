package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.state.ExploreFilterState
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.contrastingInkOn

private val FilterChipShape = RoundedCornerShape(999.dp)
private val SearchFieldShape = RoundedCornerShape(10.dp)

/**
 * Pestaña Explorar en estética Spotify Dark: buscador limpio, chips ordenados por Era y estilo,
 * botón rápido para reproducir los resultados filtrados y lista limpia de pistas.
 */
@Composable
fun ExploreScreen(
    catalogUi: CatalogUiModel,
    filterState: ExploreFilterState,
    currentTrackId: String?,
    isPlaying: Boolean,
    libraryState: LibraryState,
    listState: LazyListState,
    onPlayTrackInContext: (tracks: List<Track>, startIndex: Int) -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tracks = catalogUi.catalog.tracks
    val styles = catalogUi.availableStyles
    val filteredTracks by remember(tracks, filterState) {
        derivedStateOf {
            CatalogSearchFilter.filterTracks(
                tracks = tracks,
                query = filterState.query,
                selectedEraId = filterState.selectedEraId,
                selectedStyle = filterState.selectedStyle,
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "explore-header", contentType = "screen_header") {
            Text(
                text = "Explorar",
                style = MaterialTheme.typography.headlineLarge,
                color = ArixuColors.TextPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 60.dp),
            )
        }

        item(key = "explore-search-bar", contentType = "search_bar") {
            OutlinedTextField(
                value = filterState.query,
                onValueChange = { filterState.updateQuery(it) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = SearchFieldShape,
                placeholder = {
                    Text(
                        text = "¿Qué temazo o autor buscas?",
                        color = ArixuColors.TextSecondary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = ArixuIcons.Search,
                        contentDescription = "Buscar",
                        tint = ArixuColors.TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = {
                    if (filterState.query.isNotEmpty()) {
                        IconButton(onClick = { filterState.query = "" }) {
                            Icon(
                                imageVector = ArixuIcons.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = ArixuColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ArixuColors.SurfaceHighlight,
                    unfocusedContainerColor = ArixuColors.SurfaceElevated,
                    focusedBorderColor = ArixuColors.AccentActive,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = ArixuColors.TextPrimary,
                    unfocusedTextColor = ArixuColors.TextPrimary,
                    cursorColor = ArixuColors.AccentActive,
                ),
            )
        }

        item(key = "explore-era-filters", contentType = "filter_row") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "era-all", contentType = "filter_chip") {
                    ArixuFilterChip(
                        label = "Todas las Eras",
                        selected = filterState.selectedEraId == null,
                        accentColor = ArixuColors.AccentActive,
                        onClick = { filterState.selectedEraId = null },
                    )
                }
                items(
                    items = catalogUi.catalog.eras,
                    key = { it.id },
                    contentType = { "filter_chip" },
                ) { era ->
                    val eraColor = catalogUi.accentForEra(era.id)
                    ArixuFilterChip(
                        label = era.name,
                        selected = filterState.selectedEraId == era.id,
                        accentColor = eraColor,
                        onClick = { filterState.toggleEra(era.id) },
                    )
                }
            }
        }

        if (styles.size > 1) {
            item(key = "explore-style-filters", contentType = "filter_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = styles,
                        key = { "style-$it" },
                        contentType = { "filter_chip" },
                    ) { style ->
                        ArixuFilterChip(
                            label = style,
                            selected = filterState.selectedStyle == style,
                            accentColor = ArixuColors.AccentActive,
                            onClick = { filterState.toggleStyle(style) },
                        )
                    }
                }
            }
        }

        item(key = "explore-results-count", contentType = "results_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${filteredTracks.size} temazo${if (filteredTracks.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.TextSecondary,
                    )
                    if (filterState.hasActiveFilters) {
                        Text(
                            text = "Limpiar",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArixuColors.AccentActive,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = filterState::clear)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                if (filteredTracks.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(FilterChipShape)
                            .clickable { onPlayTrackInContext(filteredTracks, 0) },
                        shape = FilterChipShape,
                        color = ArixuColors.AccentActive,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Play,
                                contentDescription = "Reproducir resultados",
                                tint = ArixuColors.OnAccentActive,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Reproducir",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ArixuColors.OnAccentActive,
                            )
                        }
                    }
                }
            }
        }

        if (filteredTracks.isEmpty()) {
            item(key = "explore-empty", contentType = "empty_state") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Sin temazos con esos filtros",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArixuColors.TextPrimary,
                        )
                        Text(
                            text = "Prueba otra palabra clave o limpia los filtros activos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextSecondary,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filteredTracks,
                key = { _, track -> "explore-${track.id}" },
                contentType = { _, _ -> "track_row" },
            ) { index, track ->
                val era = catalogUi.erasById[track.eraId]
                val accent = catalogUi.accentForEra(track.eraId)
                TrackRowCard(
                    track = track,
                    accentColor = accent,
                    isCurrentTrack = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isFavorite = track.id in libraryState.favoriteTrackIds,
                    eraLabel = era?.name,
                    onClick = { onPlayTrackInContext(filteredTracks, index) },
                    onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                )
            }
        }

        item(key = "explore-bottom-spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ArixuFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(FilterChipShape)
            .clickable(onClick = onClick),
        shape = FilterChipShape,
        color = if (selected) accentColor else ArixuColors.SurfaceElevated,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) contrastingInkOn(accentColor) else ArixuColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
