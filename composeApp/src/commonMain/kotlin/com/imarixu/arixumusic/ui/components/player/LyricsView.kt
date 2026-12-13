package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.theme.ArixuColors

@Immutable
private sealed interface LyricsDisplayItem {
    data class SectionTag(val label: String) : LyricsDisplayItem
    data class LyricLine(val text: String) : LyricsDisplayItem
    data object StanzaBreak : LyricsDisplayItem
}

private fun parseLyricsItems(rawLyrics: String?): List<LyricsDisplayItem> {
    if (rawLyrics.isNullOrBlank()) return emptyList()
    val lines = rawLyrics
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .lines()

    val result = mutableListOf<LyricsDisplayItem>()
    var previousWasBreak = true

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) {
            if (!previousWasBreak) {
                result += LyricsDisplayItem.StanzaBreak
                previousWasBreak = true
            }
            continue
        }
        previousWasBreak = false

        val isBracketTag = (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length <= 36) ||
            (trimmed.startsWith("(") && trimmed.endsWith(")") && trimmed.length <= 28 &&
                !trimmed.contains("?"))
        if (isBracketTag) {
            result += LyricsDisplayItem.SectionTag(
                label = trimmed.trim('[', ']', '(', ')').uppercase(),
            )
        } else {
            result += LyricsDisplayItem.LyricLine(trimmed)
        }
    }
    return result
}

/**
 * Vista inmersiva de letras inspirada en reproductores modernos en modo oscuro:
 * - Cabecera compacta arriba a la izquierda con miniatura de portada, título en negrita y autores.
 * - Cuerpo central desplazable (`LazyColumn`) con líneas grandes de alto contraste listas para cantar.
 * - Estado vacío elegante si la pista no tiene letra, mostrando `loreNote` si está disponible.
 */
@Composable
fun LyricsView(
    track: Track,
    accentColor: Color,
    isPlaying: Boolean,
    onCollapse: () -> Unit,
    onOpenPromoAd: (() -> Unit)? = null,
    showLoreNote: Boolean = true,
    headerModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val lyricists = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val parsedItems = remember(track.id, track.lyrics) {
        parseLyricsItems(track.lyrics)
    }
    val listState = rememberLazyListState()

    // Al cambiar de canción, devuelve el scroll al inicio de la letra sin interrumpir la reproducción
    LaunchedEffect(track.id) {
        listState.scrollToItem(0)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Cabecera compacta arriba a la izquierda: portada + título + autores
        Row(
            modifier = headerModifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArtwork(
                title = track.title,
                coverUrl = track.coverUrl,
                accentColor = accentColor,
                size = 48.dp,
                cornerRadius = 8.dp,
                isPlayingIndicator = isPlaying,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    ),
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lyricists,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onOpenPromoAd != null) {
                Surface(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Mostrar tarjeta promocional de la comunidad",
                            onClick = onOpenPromoAd,
                        ),
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.58f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Sparkles,
                            contentDescription = "Ver mini-anuncio de ImArixu",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Comunidad",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }

            IconButton(onClick = onCollapse) {
                Icon(
                    imageVector = ArixuIcons.ChevronDown,
                    contentDescription = "Minimizar reproductor",
                    tint = ArixuColors.TextPrimary.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Cuerpo central con la letra desplazable o estado vacío limpio
        if (parsedItems.isEmpty()) {
            EmptyLyricsState(
                loreNote = if (showLoreNote) track.loreNote else null,
                featuredIn = track.credits.featuredIn,
                accentColor = accentColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp, start = 4.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(
                    items = parsedItems,
                    key = { index, _ -> "${track.id}-lyric-$index" },
                ) { _, item ->
                    when (item) {
                        is LyricsDisplayItem.SectionTag -> {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                ),
                                color = accentColor.copy(alpha = 0.92f),
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }

                        is LyricsDisplayItem.LyricLine -> {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 22.sp,
                                    lineHeight = 31.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                ),
                                color = ArixuColors.TextPrimary.copy(alpha = 0.95f),
                            )
                        }

                        LyricsDisplayItem.StanzaBreak -> {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                if (showLoreNote) {
                    track.loreNote?.takeIf { it.isNotBlank() }?.let { lore ->
                        item(key = "${track.id}-lyrics-lore-footer") {
                            Spacer(modifier = Modifier.height(10.dp))
                            DiscreetLoreNote(
                                loreNote = lore,
                                featuredIn = track.credits.featuredIn,
                                accentColor = accentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLyricsState(
    loreNote: String?,
    featuredIn: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = ArixuIcons.MusicNote,
                contentDescription = null,
                tint = ArixuColors.TextMuted,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = "Aún no se ha añadido la letra para este temazo",
                style = MaterialTheme.typography.titleLarge,
                color = ArixuColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Cuando la comunidad la registre en el catálogo, aparecerá aquí lista para cantar.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            loreNote?.takeIf { it.isNotBlank() }?.let { lore ->
                Spacer(modifier = Modifier.height(4.dp))
                DiscreetLoreNote(
                    loreNote = lore,
                    featuredIn = featuredIn,
                    accentColor = accentColor,
                )
            }
        }
    }
}

@Composable
private fun DiscreetLoreNote(
    loreNote: String,
    featuredIn: String?,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ArixuColors.SurfaceElevated.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = ArixuIcons.Sparkles,
                    contentDescription = null,
                    tint = ArixuColors.AccentActive,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "LORE DEL DIRECTO",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArixuColors.AccentActive,
                )
            }
            Text(
                text = loreNote,
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextPrimary,
            )
            if (!featuredIn.isNullOrBlank()) {
                Text(
                    text = "Apareció en: $featuredIn",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextSecondary,
                )
            }
        }
    }
}
