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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.catalog.CatalogSearchFilter
import com.imarixu.arixumusic.domain.library.LibraryState
import com.imarixu.arixumusic.domain.model.Catalog
import com.imarixu.arixumusic.domain.model.PlayerState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.TrackRowCard
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex

/**
 * Pestaña Explorar: buscador instantáneo (título, letra o letristas) y filtros por Era y estilo.
 */
@Composable
fun ExploreScreen(
    catalog: Catalog,
    query: String,
    selectedEraId: String?,
    selectedStyle: String?,
    playerState: PlayerState,
    libraryState: LibraryState,
    onQueryChange: (String) -> Unit,
    onSelectEra: (String?) -> Unit,
    onSelectStyle: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onPlayTrackInContext: (tracks: List<Track>, startIndex: Int) -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val erasById = remember(catalog.eras) { catalog.eras.associateBy { it.id } }
    val styles = remember(catalog.tracks) { CatalogSearchFilter.availableStyles(catalog.tracks) }
    val filteredTracks = remember(catalog.tracks, query, selectedEraId, selectedStyle) {
        CatalogSearchFilter.filterTracks(
            tracks = catalog.tracks,
            query = query,
            selectedEraId = selectedEraId,
            selectedStyle = selectedStyle,
        )
    }
    val hasActiveFilters = query.isNotBlank() || selectedEraId != null || selectedStyle != null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "explore-header") {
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

        item(key = "explore-search-bar") {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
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

        item(key = "explore-era-filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filtrar por Era",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArixuColors.TextSecondary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "era-all") {
                        ArixuFilterChip(
                            label = "Todas",
                            selected = selectedEraId == null,
                            accentColor = ArixuColors.AccentDefault,
                            onClick = { onSelectEra(null) },
                        )
                    }
                    items(items = catalog.eras, key = { it.id }) { era ->
                        val eraColor = parseAccentHex(era.accentHex)
                        ArixuFilterChip(
                            label = era.name,
                            selected = selectedEraId == era.id,
                            accentColor = eraColor,
                            onClick = {
                                onSelectEra(if (selectedEraId == era.id) null else era.id)
                            },
                        )
                    }
                }
            }
        }

        item(key = "explore-style-filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filtrar por estilo",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArixuColors.TextSecondary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "style-all") {
                        ArixuFilterChip(
                            label = "Todos",
                            selected = selectedStyle == null,
                            accentColor = ArixuColors.AccentCyan,
                            onClick = { onSelectStyle(null) },
                        )
                    }
                    items(items = styles, key = { it }) { style ->
                        ArixuFilterChip(
                            label = style,
                            selected = selectedStyle == style,
                            accentColor = ArixuColors.AccentCyan,
                            onClick = {
                                onSelectStyle(if (selectedStyle == style) null else style)
                            },
                        )
                    }
                }
            }
        }

        item(key = "explore-results-count") {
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
                if (hasActiveFilters) {
                    Text(
                        text = "Limpiar filtros",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.AccentDefault,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearFilters)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (filteredTracks.isEmpty()) {
            item(key = "explore-empty") {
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
            ) { index, track ->
                val era = erasById[track.eraId]
                val accent = parseAccentHex(era?.accentHex)
                TrackRowCard(
                    track = track,
                    accentColor = accent,
                    isCurrentTrack = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    isFavorite = track.id in libraryState.favoriteTrackIds,
                    eraLabel = era?.name,
                    onClick = { onPlayTrackInContext(filteredTracks, index) },
                    onToggleFavorite = { onToggleFavoriteTrack(track.id) },
                )
            }
        }

        item(key = "explore-bottom-spacer") {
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
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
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
