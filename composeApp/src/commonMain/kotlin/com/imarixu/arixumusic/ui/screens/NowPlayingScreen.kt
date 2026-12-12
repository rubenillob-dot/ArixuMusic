package com.imarixu.arixumusic.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.components.player.LyricsView
import com.imarixu.arixumusic.ui.components.player.PlayerControlBar
import com.imarixu.arixumusic.ui.components.player.PlayerProgressBar
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex
import kotlinx.coroutines.flow.StateFlow

/**
 * Pantalla completa del reproductor de ArixuMusic con alternancia fluida entre:
 * - **Modo reproductor normal:** carátula grande, créditos comunitarios y ficha de lore (`loreNote`).
 * - **Modo letra inmersiva (`LyricsView`):** cabecera compacta + letra en tipografía grande lista para cantar.
 *
 * Ambos modos comparten el dock inferior fijo (`PlayerProgressBar` + `PlayerControlBar` con botón `LYRICS`)
 * para que la reproducción y los controles se mantengan siempre accesibles y sin cortes.
 */
@Composable
fun NowPlayingScreen(
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    era: Era?,
    isFavorite: Boolean,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onDismissError: () -> Unit,
    initialLyricsMode: Boolean = false,
    showLoreNote: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val track = playbackMeta.currentTrack ?: return
    val accentColor = remember(era?.accentHex) { parseAccentHex(era?.accentHex) }
    var isLyricsMode by rememberSaveable { mutableStateOf(initialLyricsMode) }
    val isDark = ArixuColors.IsDark
    val bgBase = ArixuColors.Background

    val backgroundBrush = remember(accentColor, isLyricsMode, isDark, bgBase) {
        if (isLyricsMode) {
            val topBase = if (isDark) Color(0xFF28272B) else Color(0xFFF3F4F9)
            val bottomBase = if (isDark) Color(0xFF18181B) else Color(0xFFFFFFFF)
            val topTint = lerp(topBase, accentColor, if (isDark) 0.16f else 0.12f)
            val bottomTint = lerp(bottomBase, accentColor, if (isDark) 0.08f else 0.04f)
            Brush.verticalGradient(colors = listOf(topTint, bottomTint))
        } else {
            val topTint = lerp(bgBase, accentColor, if (isDark) 0.30f else 0.16f)
            Brush.verticalGradient(
                colors = listOf(
                    topTint,
                    bgBase,
                    bgBase,
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Cuerpo superior: alterna limpiamente entre reproductor normal y vista inmersiva de letras
            Crossfade(
                targetState = isLyricsMode,
                animationSpec = tween(durationMillis = 220),
                label = "NowPlayingModeCrossfade",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { lyricsOpen ->
                if (lyricsOpen) {
                    LyricsView(
                        track = track,
                        accentColor = accentColor,
                        isPlaying = playbackMeta.isPlaying,
                        onCollapse = onCollapse,
                    )
                } else {
                    NormalPlayerBody(
                        track = track,
                        era = era,
                        accentColor = accentColor,
                        isPlaying = playbackMeta.isPlaying,
                        showLoreNote = showLoreNote,
                        onCollapse = onCollapse,
                    )
                }
            }

            // Banner de error discreto si la pista actual tuvo algún fallo de red/decodificación
            playbackMeta.errorMessage?.let { errorMsg ->
                Spacer(modifier = Modifier.height(6.dp))
                PlayerErrorBanner(
                    message = errorMsg,
                    onDismiss = onDismissError,
                )
            }

            // Dock inferior fijo compartido por ambos modos: barra de progreso + controles + botón LYRICS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerProgressBar(
                    trackId = track.id,
                    fallbackDurationSec = track.durationSec,
                    progressStateFlow = progressStateFlow,
                    activeColor = ArixuColors.AccentActive,
                    onSeekTo = onSeekTo,
                )

                PlayerControlBar(
                    playbackMeta = playbackMeta,
                    isFavorite = isFavorite,
                    isLyricsVisible = isLyricsMode,
                    activeColor = ArixuColors.AccentActive,
                    onToggleFavorite = onToggleFavorite,
                    onToggleShuffle = onToggleShuffle,
                    onPrevious = onPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    onCycleRepeatMode = onCycleRepeatMode,
                    onToggleLyrics = { isLyricsMode = !isLyricsMode },
                )
            }
        }
    }
}

@Composable
private fun NormalPlayerBody(
    track: Track,
    era: Era?,
    accentColor: Color,
    isPlaying: Boolean,
    showLoreNote: Boolean,
    onCollapse: () -> Unit,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCollapse) {
                Icon(
                    imageVector = ArixuIcons.ChevronDown,
                    contentDescription = "Minimizar reproductor",
                    tint = ArixuColors.TextPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "REPRODUCIENDO",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArixuColors.TextSecondary,
                )
                Text(
                    text = era?.name ?: "ArixuMusic",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                )
            }

            // Espaciador simétrico para centrar el título de la Era
            Spacer(modifier = Modifier.size(48.dp))
        }

        CoverArtwork(
            title = track.title,
            coverUrl = track.coverUrl,
            accentColor = accentColor,
            size = 256.dp,
            cornerRadius = 18.dp,
            isPlayingIndicator = isPlaying,
        )

        TrackMetadataHeader(
            track = track,
            accentColor = accentColor,
        )

        if (showLoreNote) {
            track.loreNote?.takeIf { it.isNotBlank() }?.let { lore ->
                LoreNoteCard(
                    loreNote = lore,
                    featuredIn = track.credits.featuredIn,
                    accentColor = accentColor,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun PlayerErrorBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ArixuColors.Error.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, ArixuColors.Error.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = ArixuIcons.Close,
                    contentDescription = "Descartar error",
                    tint = ArixuColors.Error,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun TrackMetadataHeader(
    track: Track,
    accentColor: Color,
) {
    val lyricists = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val producers = remember(track.credits.producersOrTools) {
        track.credits.producersOrTools.joinToString(" · ")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineMedium,
            color = ArixuColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = lyricists,
            style = MaterialTheme.typography.bodyLarge,
            color = ArixuColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        if (producers.isNotBlank()) {
            Text(
                text = "Producción / herramientas: $producers",
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextMuted,
                textAlign = TextAlign.Center,
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = accentColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        ) {
            Text(
                text = "${track.style} · ${track.releaseDate}",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun LoreNoteCard(
    loreNote: String,
    featuredIn: String?,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ArixuColors.SurfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = ArixuIcons.Sparkles,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Lore & historia del directo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }

            Text(
                text = loreNote,
                style = MaterialTheme.typography.bodyLarge,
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
