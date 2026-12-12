package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val PlayButtonShape = RoundedCornerShape(14.dp)
private val LyricsPillShape = RoundedCornerShape(8.dp)

/**
 * Fila inferior unificada de controles del reproductor (adaptada a tema oscuro y claro):
 * Favorito (corazón) · Aleatorio · Anterior · Play/Pause · Siguiente · Repetir · Botón `LYRICS`.
 */
@Composable
fun PlayerControlBar(
    playbackMeta: PlaybackMetaState,
    isFavorite: Boolean,
    isLyricsVisible: Boolean,
    activeColor: Color = ArixuColors.AccentActive,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shuffleActive = playbackMeta.shuffleEnabled
    val repeatIcon = if (playbackMeta.repeatMode == RepeatMode.ONE) {
        ArixuIcons.RepeatOne
    } else {
        ArixuIcons.Repeat
    }
    val repeatActive = playbackMeta.repeatMode != RepeatMode.OFF
    val primaryInk = ArixuColors.TextPrimary
    val invertedInk = ArixuColors.Background

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. Favorito (corazón)
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(38.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) ArixuIcons.HeartFilled else ArixuIcons.HeartOutline,
                contentDescription = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                tint = if (isFavorite) activeColor else primaryInk.copy(alpha = 0.78f),
                modifier = Modifier.size(21.dp),
            )
        }

        // 2. Aleatorio
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = ArixuIcons.Shuffle,
                    contentDescription = "Aleatorio",
                    tint = if (shuffleActive) activeColor else primaryInk.copy(alpha = 0.68f),
                    modifier = Modifier.size(19.dp),
                )
            }
            ControlActiveDot(visible = shuffleActive, color = activeColor)
        }

        // 3. Anterior
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = ArixuIcons.SkipPrevious,
                contentDescription = "Anterior",
                tint = primaryInk,
                modifier = Modifier.size(28.dp),
            )
        }

        // 4. Botón central grande de Play / Pause
        Surface(
            modifier = Modifier
                .width(56.dp)
                .height(48.dp)
                .clip(PlayButtonShape)
                .clickable(onClick = onTogglePlayPause),
            shape = PlayButtonShape,
            color = if (isLyricsVisible) primaryInk.copy(alpha = 0.08f) else primaryInk,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isLyricsVisible) primaryInk.copy(alpha = 0.85f) else Color.Transparent,
            ),
            shadowElevation = if (isLyricsVisible) 0.dp else 6.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                val iconTint = if (isLyricsVisible) primaryInk else invertedInk
                if (playbackMeta.isBuffering) {
                    CircularProgressIndicator(
                        color = iconTint,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (playbackMeta.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                        contentDescription = if (playbackMeta.isPlaying) "Pausar" else "Reproducir",
                        tint = iconTint,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        // 5. Siguiente
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = ArixuIcons.SkipNext,
                contentDescription = "Siguiente",
                tint = primaryInk,
                modifier = Modifier.size(28.dp),
            )
        }

        // 6. Repetir
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = onCycleRepeatMode,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = "Repetir: ${playbackMeta.repeatMode.name}",
                    tint = if (repeatActive) activeColor else primaryInk.copy(alpha = 0.68f),
                    modifier = Modifier.size(19.dp),
                )
            }
            ControlActiveDot(visible = repeatActive, color = activeColor)
        }

        // 7. Botón LYRICS con estado activo (invertido) / inactivo (borde sutil)
        LyricsToggleButton(
            isActive = isLyricsVisible,
            onClick = onToggleLyrics,
        )
    }
}

@Composable
fun LyricsToggleButton(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryInk = ArixuColors.TextPrimary
    val invertedInk = ArixuColors.Background

    Surface(
        modifier = modifier
            .clip(LyricsPillShape)
            .clickable(onClick = onClick),
        shape = LyricsPillShape,
        color = if (isActive) primaryInk else primaryInk.copy(alpha = 0.08f),
        border = if (isActive) null else BorderStroke(1.dp, primaryInk.copy(alpha = 0.36f)),
    ) {
        Text(
            text = "LYRICS",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
            ),
            color = if (isActive) invertedInk else primaryInk,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun ControlActiveDot(
    visible: Boolean,
    color: Color,
) {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(if (visible) color else Color.Transparent),
    )
}
