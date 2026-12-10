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
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.state.ExploreFilterState
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val FilterChipShape = RoundedCornerShape(999.dp)
private val SearchFieldShape = RoundedCornerShape(14.dp)

/**
 * Pestaña Explorar optimizada: lee [filterState] localmente mediante `derivedStateOf`
 * para que escribir en el buscador no dispare recomposiciones en `ArixuMusicApp`,
 * `MiniPlayerBar` ni `BottomNavBar`.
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "explore-header", contentType = "screen_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Explorar",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ArixuColors.TextPrimary,
                )
                Text(
                    text = "Busca por título, letra o letristas de la comunidad",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
            }
        }

        item(key = "explore-search-bar", contentType = "search_bar") {
            OutlinedTextField(
                value = filterState.query,
                onValueChange = { filterState.query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = SearchFieldShape,
                placeholder = {
                    Text(
                        text = "Buscar temazos, versos o créditos...",
                        color = ArixuColors.TextMuted,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = ArixuIcons.Search,
                        contentDescription = "Buscar",
                        tint = ArixuColors.TextSecondary,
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
                    focusedContainerColor = ArixuColors.SurfaceElevated,
                    unfocusedContainerColor = ArixuColors.Surface,
                    focusedBorderColor = ArixuColors.AccentDefault,
                    unfocusedBorderColor = ArixuColors.BorderSubtle,
                    focusedTextColor = ArixuColors.TextPrimary,
                    unfocusedTextColor = ArixuColors.TextPrimary,
                    cursorColor = ArixuColors.AccentDefault,
                ),
            )
        }

        item(key = "explore-era-filters", contentType = "filter_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filtrar por Era",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArixuColors.TextSecondary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "era-all", contentType = "filter_chip") {
                        ArixuFilterChip(
                            label = "Todas",
                            selected = filterState.selectedEraId == null,
                            accentColor = ArixuColors.AccentDefault,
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
        }

        item(key = "explore-style-filters", contentType = "filter_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filtrar por estilo",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArixuColors.TextSecondary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "style-all", contentType = "filter_chip") {
                        ArixuFilterChip(
                            label = "Todos",
                            selected = filterState.selectedStyle == null,
                            accentColor = ArixuColors.AccentCyan,
                            onClick = { filterState.selectedStyle = null },
                        )
                    }
                    items(
                        items = styles,
                        key = { it },
                        contentType = { "filter_chip" },
                    ) { style ->
                        ArixuFilterChip(
                            label = style,
                            selected = filterState.selectedStyle == style,
                            accentColor = ArixuColors.AccentCyan,
                            onClick = { filterState.toggleStyle(style) },
                        )
                    }
                }
            }
        }

        item(key = "explore-results-count", contentType = "results_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${filteredTracks.size} resultado${if (filteredTracks.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArixuColors.TextMuted,
                )
                if (filterState.hasActiveFilters) {
                    Text(
                        text = "Limpiar filtros",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.AccentDefault,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = filterState::clear)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (filteredTracks.isEmpty()) {
            item(key = "explore-empty", contentType = "empty_state") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = ArixuColors.Surface,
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
                            text = "Prueba con otra palabra clave, letra o cambia la Era seleccionada.",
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
        color = if (selected) accentColor.copy(alpha = 0.22f) else ArixuColors.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else ArixuColors.BorderSubtle,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accentColor else ArixuColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
