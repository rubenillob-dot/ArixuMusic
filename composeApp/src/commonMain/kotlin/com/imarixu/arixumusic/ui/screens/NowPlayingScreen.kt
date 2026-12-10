package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlayerState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.components.formatTimeMs
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex

/**
 * Pantalla expandida del reproductor con controles completos, barra interactiva de progreso,
 * ficha de lore/meme del directo (`loreNote`) y letra (`lyrics`).
 */
@Composable
fun NowPlayingScreen(
    playerState: PlayerState,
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
    modifier: Modifier = Modifier,
) {
    val track = playerState.currentTrack ?: return
    val accentColor = parseAccentHex(era?.accentHex)
    val scrollState = rememberScrollState()

    var isScrubbing by remember(track.id) { mutableStateOf(false) }
    var scrubbingFraction by remember(track.id) { mutableStateOf(0f) }

    val displayedFraction = if (isScrubbing) scrubbingFraction else playerState.progressFraction
    val displayedProgressMs = if (isScrubbing) {
        (scrubbingFraction * playerState.durationMs).toLong()
    } else {
        playerState.progressMs
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.26f),
                        ArixuColors.Background,
                        ArixuColors.Background,
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Cabecera con botón de colapsar, Era y favorito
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
                        color = ArixuColors.TextMuted,
                    )
                    Text(
                        text = era?.name ?: "ArixuMusic",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) ArixuIcons.HeartFilled else ArixuIcons.HeartOutline,
                        contentDescription = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                        tint = if (isFavorite) accentColor else ArixuColors.TextSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Portada principal
            CoverArtwork(
                title = track.title,
                accentColor = accentColor,
                size = 240.dp,
                cornerRadius = 28.dp,
                isPlayingIndicator = playerState.isPlaying,
            )

            // Título, créditos y metadatos
            TrackMetadataHeader(
                track = track,
                accentColor = accentColor,
            )

            // Banner de error no intrusivo si ocurre algún fallo de audio
            playerState.errorMessage?.let { errorMsg ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ArixuColors.Error.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ArixuColors.Error.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissError,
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

            // Progreso y scrubbing
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = displayedFraction.coerceIn(0f, 1f),
                    onValueChange = { fraction ->
                        isScrubbing = true
                        scrubbingFraction = fraction
                    },
                    onValueChangeFinished = {
                        val targetMs = (scrubbingFraction * playerState.durationMs).toLong()
                        isScrubbing = false
                        onSeekTo(targetMs)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = ArixuColors.SurfaceHighlight,
                    ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatTimeMs(displayedProgressMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextSecondary,
                    )
                    Text(
                        text = formatTimeMs(playerState.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }

            // Controles de reproducción completos
            TransportControlsRow(
                playerState = playerState,
                accentColor = accentColor,
                onToggleShuffle = onToggleShuffle,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onCycleRepeatMode = onCycleRepeatMode,
            )

            // Ficha con historia / meme del directo (loreNote)
            track.loreNote?.takeIf { it.isNotBlank() }?.let { lore ->
                LoreNoteCard(
                    loreNote = lore,
                    featuredIn = track.credits.featuredIn,
                    accentColor = accentColor,
                )
            }

            // Tarjeta de letra (lyrics)
            LyricsCard(
                lyrics = track.lyrics,
                accentColor = accentColor,
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TrackMetadataHeader(
    track: Track,
    accentColor: Color,
) {
    val lyricists = track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    val producers = track.credits.producersOrTools.joinToString(" · ")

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
            text = "Letra: $lyricists",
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
private fun TransportControlsRow(
    playerState: PlayerState,
    accentColor: Color,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
) {
    val shuffleActive = playerState.shuffleState.isEnabled
    val repeatIcon = if (playerState.repeatMode == RepeatMode.ONE) {
        ArixuIcons.RepeatOne
    } else {
        ArixuIcons.Repeat
    }
    val repeatActive = playerState.repeatMode != RepeatMode.OFF

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = ArixuIcons.Shuffle,
                    contentDescription = "Aleatorio",
                    tint = if (shuffleActive) accentColor else ArixuColors.TextMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
            ActiveDot(visible = shuffleActive, color = accentColor)
        }

        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = ArixuIcons.SkipPrevious,
                contentDescription = "Anterior",
                tint = ArixuColors.TextPrimary,
                modifier = Modifier.size(32.dp),
            )
        }

        Surface(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .clickable(onClick = onTogglePlayPause),
            shape = CircleShape,
            color = accentColor,
            shadowElevation = 8.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (playerState.isBuffering) {
                    CircularProgressIndicator(
                        color = ArixuColors.Background,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(26.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (playerState.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                        contentDescription = if (playerState.isPlaying) "Pausar" else "Reproducir",
                        tint = ArixuColors.Background,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }

        IconButton(
            onClick = onNext,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = ArixuIcons.SkipNext,
                contentDescription = "Siguiente",
                tint = ArixuColors.TextPrimary,
                modifier = Modifier.size(32.dp),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onCycleRepeatMode) {
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = "Modo repetición: ${playerState.repeatMode.name}",
                    tint = if (repeatActive) accentColor else ArixuColors.TextMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
            ActiveDot(visible = repeatActive, color = accentColor)
        }
    }
}

@Composable
private fun ActiveDot(
    visible: Boolean,
    color: Color,
) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(if (visible) color else Color.Transparent),
    )
}

@Composable
private fun LoreNoteCard(
    loreNote: String,
    featuredIn: String?,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f)),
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

@Composable
private fun LyricsCard(
    lyrics: String?,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Letra",
                style = MaterialTheme.typography.titleMedium,
                color = accentColor,
            )

            if (lyrics.isNullOrBlank()) {
                Text(
                    text = "Pista instrumental o sin letra registrada en el catálogo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextMuted,
                )
            } else {
                Text(
                    text = lyrics,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ArixuColors.TextPrimary,
                )
            }
        }
    }
}
