package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.ui.components.ArixuFavoriteIcon
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.contrastingInkOn

private val PlayButtonShape = RoundedCornerShape(14.dp)
private val LyricsPillShape = RoundedCornerShape(8.dp)

/**
 * Fila inferior unificada de controles del reproductor (adaptada a tema oscuro y claro):
 * Favorito (Arixu) · Aleatorio · Anterior · Play/Pause · Siguiente · Repetir · Botón `LYRICS`.
 */
@Composable
fun PlayerControlBar(
    playbackMeta: PlaybackMetaState,
    isFavorite: Boolean,
    isLyricsVisible: Boolean,
    activeColor: Color = playbackToggleActiveColor(),
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleLyrics: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shuffleActive = playbackMeta.shuffleEnabled
    val repeatIcon = if (playbackMeta.repeatMode == RepeatMode.ONE) {
        ArixuIcons.RepeatOne
    } else {
        ArixuIcons.Repeat
    }
    val repeatActive = playbackMeta.repeatMode != RepeatMode.OFF
    val repeatColor = if (playbackMeta.repeatMode == RepeatMode.ONE) {
        playbackRepeatActiveColor(RepeatMode.ONE)
    } else {
        activeColor
    }
    val primaryInk = ArixuColors.TextPrimary
    val invertedInk = ArixuColors.Background

    val shuffleBg by animateColorAsState(
        targetValue = if (shuffleActive) activeColor else Color.Transparent,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "BarShuffleBg",
    )
    val shuffleTint by animateColorAsState(
        targetValue = if (shuffleActive) contrastingInkOn(activeColor) else primaryInk.copy(alpha = 0.68f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "BarShuffleTint",
    )
    val repeatBg by animateColorAsState(
        targetValue = if (repeatActive) repeatColor else Color.Transparent,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "BarRepeatBg",
    )
    val repeatTint by animateColorAsState(
        targetValue = if (repeatActive) contrastingInkOn(repeatColor) else primaryInk.copy(alpha = 0.68f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "BarRepeatTint",
    )

    val favButtonSize = if (compact) 34.dp else 40.dp
    val favIconSize = if (compact) 25.dp else 30.dp
    val auxButtonSize = if (compact) 30.dp else 36.dp
    val auxIconSize = if (compact) 17.dp else 19.dp
    val skipButtonSize = if (compact) 34.dp else 40.dp
    val skipIconSize = if (compact) 24.dp else 28.dp
    val playWidth = if (compact) 48.dp else 56.dp
    val playHeight = if (compact) 40.dp else 48.dp
    val playIconSize = if (compact) 24.dp else 28.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. Favorito (mascota recortada de Arixu)
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(favButtonSize),
        ) {
            ArixuFavoriteIcon(
                isFavorite = isFavorite,
                size = favIconSize,
                activeAccentColor = activeColor,
            )
        }

        // 2. Aleatorio
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier
                    .size(auxButtonSize)
                    .clip(CircleShape)
                    .background(shuffleBg)
                    .border(
                        width = if (shuffleActive) 1.dp else 0.dp,
                        color = if (shuffleActive) primaryInk.copy(alpha = 0.24f) else Color.Transparent,
                        shape = CircleShape,
                    ),
            ) {
                Icon(
                    imageVector = ArixuIcons.Shuffle,
                    contentDescription = shuffleContentDescription(shuffleActive),
                    tint = shuffleTint,
                    modifier = Modifier.size(auxIconSize),
                )
            }
            ControlActiveDot(visible = shuffleActive, color = activeColor)
        }

        // 3. Anterior
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(skipButtonSize),
        ) {
            Icon(
                imageVector = ArixuIcons.SkipPrevious,
                contentDescription = "Anterior",
                tint = primaryInk,
                modifier = Modifier.size(skipIconSize),
            )
        }

        // 4. Botón central grande de Play / Pause
        Surface(
            modifier = Modifier
                .width(playWidth)
                .height(playHeight)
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
                        modifier = Modifier.size(if (compact) 19.dp else 22.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (playbackMeta.isPlaying) ArixuIcons.Pause else ArixuIcons.Play,
                        contentDescription = if (playbackMeta.isPlaying) "Pausar" else "Reproducir",
                        tint = iconTint,
                        modifier = Modifier.size(playIconSize),
                    )
                }
            }
        }

        // 5. Siguiente
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(skipButtonSize),
        ) {
            Icon(
                imageVector = ArixuIcons.SkipNext,
                contentDescription = "Siguiente",
                tint = primaryInk,
                modifier = Modifier.size(skipIconSize),
            )
        }

        // 6. Repetir
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = onCycleRepeatMode,
                modifier = Modifier
                    .size(auxButtonSize)
                    .clip(CircleShape)
                    .background(repeatBg)
                    .border(
                        width = if (repeatActive) 1.dp else 0.dp,
                        color = if (repeatActive) primaryInk.copy(alpha = 0.24f) else Color.Transparent,
                        shape = CircleShape,
                    ),
            ) {
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = repeatModeContentDescription(playbackMeta.repeatMode),
                    tint = repeatTint,
                    modifier = Modifier.size(auxIconSize),
                )
            }
            ControlActiveDot(visible = repeatActive, color = repeatColor)
        }

        // 7. Botón LYRICS con estado activo (invertido) / inactivo (borde sutil)
        LyricsToggleButton(
            isActive = isLyricsVisible,
            onClick = onToggleLyrics,
            compact = compact,
        )
    }
}

@Composable
fun LyricsToggleButton(
    isActive: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false,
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
                fontSize = if (compact) 9.sp else 10.sp,
                letterSpacing = if (compact) 0.5.sp else 0.7.sp,
            ),
            color = if (isActive) invertedInk else primaryInk,
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 6.dp else 7.dp,
            ),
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
