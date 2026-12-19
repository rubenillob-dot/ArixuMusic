package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.core.monotonicTimeMs
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
import com.imarixu.arixumusic.domain.lyrics.LyricLineState
import com.imarixu.arixumusic.domain.lyrics.LyricsItem
import com.imarixu.arixumusic.domain.lyrics.LyricsSyncClock
import com.imarixu.arixumusic.domain.lyrics.LyricsSyncMode
import com.imarixu.arixumusic.domain.lyrics.LyricsTimelineParser
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.settings.AppSettingsState
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

private val EditorialCardBg: Color
    @Composable get() = ArixuColors.Surface

/**
 * Vista inmersiva de letras con seguimiento progresivo y estado editorial enriquecido sin letra:
 * - **Con letra (LRC o texto plano):** destaca la línea activa con mayor contraste, escala sutil y
 *   barra de acento, atenúa líneas pasadas/futuras y centra automáticamente el scroll al compás.
 *   Si el usuario desliza manualmente (táctil en Android o rueda/trackpad en Web), pausa el
 *   auto-scroll y ofrece un botón discreto **"Recentrar"**.
 * - **Sin letra:** sustituye el vacío por un bloque compositivo con marco de portada con profundidad,
 *   visualizador de ritmo ligero, ficha de lore y créditos en formato cita y accesos discretos a
 *   mini-anuncios de la comunidad o a la cola de reproducción sin cortar el audio.
 */
@Composable
fun LyricsView(
    track: Track,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
    isPlaying: Boolean,
    onCollapse: () -> Unit,
    eraName: String? = null,
    queueCount: Int = 0,
    lyricOffsetMs: Long = 0L,
    onChangeLyricOffsetMs: ((Long) -> Unit)? = null,
    onSeekTo: ((Long) -> Unit)? = null,
    onOpenPromoAd: (() -> Unit)? = null,
    onOpenQueue: (() -> Unit)? = null,
    onOpenVinylMode: (() -> Unit)? = null,
    onEnableSideways: (() -> Unit)? = null,
    showLoreNote: Boolean = true,
    showHeader: Boolean = true,
    embeddedInSideways: Boolean = false,
    headerModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val lyricists = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val hasSingableLyrics = remember(track.id, track.lyrics) {
        LyricsTimelineParser.hasSingableLyrics(track.lyrics)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Cabecera compacta: portada + título + autores + accesos discretos (omitida en Sideways porque ya está a la izquierda)
        if (showHeader) {
            Row(
                modifier = headerModifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArtwork(
                    title = track.title,
                    coverUrl = track.coverUrl,
                    accentColor = accentColor,
                    size = 46.dp,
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
                        style = MaterialTheme.typography.bodySmall,
                        color = ArixuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (onOpenVinylMode != null) {
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Ver estilo vinilo",
                                onClick = onOpenVinylMode,
                            ),
                        shape = CircleShape,
                        color = EditorialCardBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ArixuIcons.VinylDisc,
                                contentDescription = "Ver estilo vinilo",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (onEnableSideways != null) {
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Activar vista horizontal Sideways",
                                onClick = onEnableSideways,
                            ),
                        shape = CircleShape,
                        color = EditorialCardBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.55f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ArixuIcons.SplitLayout,
                                contentDescription = "Activar vista horizontal Sideways",
                                tint = ArixuColors.AccentActive,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (onOpenQueue != null && hasSingableLyrics) {
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Ver cola de reproducción",
                                onClick = onOpenQueue,
                            ),
                        shape = CircleShape,
                        color = EditorialCardBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ArixuIcons.QueueMusic,
                                contentDescription = "Ver cola de reproducción",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(18.dp),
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
        }

        if (!hasSingableLyrics) {
            RichNoLyricsState(
                track = track,
                lyricists = lyricists,
                eraName = eraName,
                accentColor = accentColor,
                isPlaying = isPlaying,
                showLoreNote = showLoreNote,
                queueCount = queueCount,
                embeddedInSideways = embeddedInSideways,
                onOpenPromoAd = onOpenPromoAd,
                onOpenQueue = onOpenQueue,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            SyncedLyricsBody(
                track = track,
                progressStateFlow = progressStateFlow,
                accentColor = accentColor,
                lyricOffsetMs = lyricOffsetMs,
                onChangeLyricOffsetMs = onChangeLyricOffsetMs,
                showLoreNote = showLoreNote,
                onSeekTo = onSeekTo,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

/**
 * Composable hoja que sincroniza la letra con interpolación por fotograma (`withFrameNanos`)
 * sobre los anclajes monotónicos de [progressStateFlow], evitando recomposiciones globales y
 * eliminando el retraso entre ticks del reproductor (Android Media3 y Web HTML5 Audio).
 */
@Composable
private fun SyncedLyricsBody(
    track: Track,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
    lyricOffsetMs: Long,
    onChangeLyricOffsetMs: ((Long) -> Unit)?,
    showLoreNote: Boolean,
    onSeekTo: ((Long) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val fallbackDurationMs = remember(track.id, track.durationSec) {
        track.durationSec.coerceAtLeast(0) * 1_000L
    }
    var effectiveDurationMs by remember(track.id) {
        val currentSnapshot = progressStateFlow.value
        val initialDuration = if (currentSnapshot.trackId == track.id && currentSnapshot.durationMs > 0L) {
            currentSnapshot.durationMs
        } else {
            fallbackDurationMs
        }
        mutableLongStateOf(initialDuration)
    }

    val timeline = remember(track.id, track.lyrics, effectiveDurationMs) {
        LyricsTimelineParser.parse(
            rawLyrics = track.lyrics,
            durationMs = effectiveDurationMs,
            fallbackDurationSec = track.durationSec,
        )
    }

    if (timeline.isEmpty) {
        RichNoLyricsState(
            track = track,
            lyricists = track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" },
            eraName = null,
            accentColor = accentColor,
            isPlaying = false,
            showLoreNote = showLoreNote,
            queueCount = 0,
            onOpenPromoAd = null,
            onOpenQueue = null,
            modifier = modifier,
        )
        return
    }

    val listState = rememberLazyListState()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var autoScrollEnabled by remember(track.id) { mutableStateOf(true) }
    var showOffsetControls by remember { mutableStateOf(false) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }

    var activeItemIndex by remember(track.id) {
        val initialPos = LyricsSyncClock.interpolatedPositionMs(
            progress = progressStateFlow.value,
            nowMonotonicMs = monotonicTimeMs(),
            expectedTrackId = track.id,
            fallbackDurationMs = effectiveDurationMs,
        )
        mutableIntStateOf(
            timeline.findActiveItemIndex(
                positionMs = initialPos,
                lyricOffsetMs = lyricOffsetMs,
            ),
        )
    }
    var scrollTargetIndex by remember(track.id) { mutableIntStateOf(activeItemIndex) }
    var seekPulse by remember(track.id) { mutableLongStateOf(0L) }
    var recenterPulse by remember(track.id) { mutableLongStateOf(0L) }

    // Motor de sincronización reactivo e interpolado a 60fps: solo recompone cuando cambia la línea activa
    LaunchedEffect(track.id, timeline, lyricOffsetMs) {
        var latestSnapshot = progressStateFlow.value
        var lastSeekGeneration = latestSnapshot.seekGeneration
        var frameTickerJob: Job? = null

        fun applySnapshot(snapshot: PlaybackProgressState, nowMs: Long) {
            if (snapshot.trackId == track.id && snapshot.durationMs > 0L &&
                abs(snapshot.durationMs - effectiveDurationMs) >= 500L
            ) {
                effectiveDurationMs = snapshot.durationMs
            }

            val interpolatedPosMs = LyricsSyncClock.interpolatedPositionMs(
                progress = snapshot,
                nowMonotonicMs = nowMs,
                expectedTrackId = track.id,
                fallbackDurationMs = effectiveDurationMs,
            )

            val nextActive = timeline.findActiveItemIndex(
                positionMs = interpolatedPosMs,
                lyricOffsetMs = lyricOffsetMs,
                anticipationMs = 0L,
            )
            val canAnticipate = snapshot.isPlaying &&
                !snapshot.isBuffering &&
                (snapshot.trackId == null || snapshot.trackId == track.id)
            val anticipationMs = if (canAnticipate) LyricsSyncClock.DEFAULT_SCROLL_ANTICIPATION_MS else 0L
            val nextScrollTarget = timeline.findActiveItemIndex(
                positionMs = interpolatedPosMs,
                lyricOffsetMs = lyricOffsetMs,
                anticipationMs = anticipationMs,
            )

            if (activeItemIndex != nextActive) {
                activeItemIndex = nextActive
            }
            if (scrollTargetIndex != nextScrollTarget) {
                scrollTargetIndex = nextScrollTarget
            }
        }

        fun updateFrameTicker(snapshot: PlaybackProgressState) {
            val shouldTick = snapshot.isPlaying &&
                !snapshot.isBuffering &&
                (snapshot.trackId == null || snapshot.trackId == track.id)
            if (shouldTick) {
                if (frameTickerJob?.isActive != true) {
                    frameTickerJob = launch {
                        while (isActive) {
                            withFrameNanos {
                                applySnapshot(latestSnapshot, monotonicTimeMs())
                            }
                        }
                    }
                }
            } else {
                frameTickerJob?.cancel()
                frameTickerJob = null
            }
        }

        applySnapshot(latestSnapshot, monotonicTimeMs())
        updateFrameTicker(latestSnapshot)

        try {
            progressStateFlow.collect { snapshot ->
                latestSnapshot = snapshot
                if (snapshot.seekGeneration != lastSeekGeneration) {
                    lastSeekGeneration = snapshot.seekGeneration
                    seekPulse++
                }
                applySnapshot(snapshot, monotonicTimeMs())
                updateFrameTicker(snapshot)
            }
        } finally {
            frameTickerJob?.cancel()
        }
    }

    // Desactiva auto-scroll cuando el usuario arrastra manualmente en móvil
    LaunchedEffect(isDragged) {
        if (isDragged) {
            autoScrollEnabled = false
        }
    }

    // Desactiva auto-scroll también con rueda de ratón o trackpad en Web
    val manualScrollDetector = remember(track.id) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 0.5f) {
                    autoScrollEnabled = false
                }
                return Offset.Zero
            }
        }
    }

    // Auto-scroll unificado: evita carreras al cambiar de pista, salta limpio tras seek y centra con suavidad
    var lastScrolledTrackId by remember { mutableStateOf<String?>(null) }
    var lastHandledSeekPulse by remember(track.id) { mutableLongStateOf(0L) }
    var lastHandledRecenterPulse by remember(track.id) { mutableLongStateOf(0L) }

    LaunchedEffect(track.id, scrollTargetIndex, seekPulse, recenterPulse, autoScrollEnabled, viewportHeightPx) {
        if (!autoScrollEnabled || viewportHeightPx <= 0) return@LaunchedEffect

        val isTrackSwitch = lastScrolledTrackId != track.id
        val isSeekJump = seekPulse != lastHandledSeekPulse
        val isManualRecenter = recenterPulse != lastHandledRecenterPulse

        lastScrolledTrackId = track.id
        lastHandledSeekPulse = seekPulse
        lastHandledRecenterPulse = recenterPulse

        val targetIndex = if (isSeekJump || isManualRecenter) activeItemIndex else scrollTargetIndex
        if (targetIndex < 0) {
            if (isTrackSwitch || isSeekJump || isManualRecenter) {
                listState.scrollToItem(0)
            }
            return@LaunchedEffect
        }

        listState.smoothCenterLyricItem(
            targetIndex = targetIndex,
            viewportHeightPx = viewportHeightPx,
            immediate = isTrackSwitch || isSeekJump,
        )
    }

    val strings = LocalAppStrings.current
    val syncBadgeText = when (timeline.syncMode) {
        LyricsSyncMode.TIMED_LRC -> strings.lyricsSyncSynced
        LyricsSyncMode.TIMED_BLOCKS -> strings.lyricsSyncBlocks
        LyricsSyncMode.ESTIMATED -> strings.lyricsSyncEstimated
    }
    val offsetLabel = remember(lyricOffsetMs) { LyricsSyncClock.formatOffsetLabel(lyricOffsetMs) }

    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Indicador editorial discreto del modo de sincronización + ajuste fino de offset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (autoScrollEnabled) accentColor else Color.White.copy(alpha = 0.35f)),
                    )
                    Text(
                        text = if (autoScrollEnabled) syncBadgeText else strings.lyricsManualExplore,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White.copy(alpha = 0.66f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onChangeLyricOffsetMs != null) {
                        val isOffsetActive = lyricOffsetMs != 0L || showOffsetControls
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Ajustar desfase de sincronización de letras",
                                ) {
                                    showOffsetControls = !showOffsetControls
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isOffsetActive) {
                                accentColor.copy(alpha = 0.18f)
                            } else {
                                EditorialCardBg.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isOffsetActive) accentColor.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.14f),
                            ),
                        ) {
                            Text(
                                text = if (lyricOffsetMs == 0L) strings.lyricsAdjustOffset else "Sincro $offsetLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.4.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isOffsetActive) Color.White else Color.White.copy(alpha = 0.68f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    } else if (onSeekTo != null) {
                        Text(
                            text = "Pulsa un verso para saltar",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.4.sp,
                            ),
                            color = Color.White.copy(alpha = 0.42f),
                        )
                    }
                }
            }

            // Controles discretos de ajuste fino de offset (±250 ms) sin cortar el audio
            AnimatedVisibility(
                visible = showOffsetControls && onChangeLyricOffsetMs != null,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(120)),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = EditorialCardBg.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ajuste de sincronización ($offsetLabel)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "+ adelanta la letra · − la atrasa",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Color.White.copy(alpha = 0.56f),
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OffsetStepPill(
                                label = "−0.25s",
                                enabled = lyricOffsetMs > AppSettingsState.MIN_LYRIC_OFFSET_MS,
                                onClick = {
                                    onChangeLyricOffsetMs?.invoke(
                                        AppSettingsState.clampLyricOffsetMs(
                                            lyricOffsetMs - AppSettingsState.LYRIC_OFFSET_STEP_MS,
                                        ),
                                    )
                                },
                            )
                            if (lyricOffsetMs != 0L) {
                                OffsetStepPill(
                                    label = "0",
                                    enabled = true,
                                    accentColor = accentColor,
                                    onClick = { onChangeLyricOffsetMs?.invoke(0L) },
                                )
                            }
                            OffsetStepPill(
                                label = "+0.25s",
                                enabled = lyricOffsetMs < AppSettingsState.MAX_LYRIC_OFFSET_MS,
                                onClick = {
                                    onChangeLyricOffsetMs?.invoke(
                                        AppSettingsState.clampLyricOffsetMs(
                                            lyricOffsetMs + AppSettingsState.LYRIC_OFFSET_STEP_MS,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(manualScrollDetector)
                    .onSizeChanged { viewportHeightPx = it.height },
                contentPadding = PaddingValues(top = 14.dp, bottom = 128.dp, start = 2.dp, end = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    items = timeline.items,
                    key = { _, item -> "${track.id}-lyric-${item.id}" },
                ) { itemIndex, item ->
                    when (item) {
                        is LyricsItem.SectionTag -> {
                            val isPastSection = activeItemIndex > itemIndex
                            Row(
                                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(1.5.dp)
                                        .background(
                                            accentColor.copy(alpha = if (isPastSection) 0.40f else 0.85f),
                                        ),
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp,
                                    ),
                                    color = accentColor.copy(alpha = if (isPastSection) 0.45f else 0.92f),
                                )
                            }
                        }

                        is LyricsItem.LyricLine -> {
                            val lineState = timeline.stateForItem(
                                itemIndex = itemIndex,
                                activeItemIndex = activeItemIndex,
                            )
                            SyncedLyricLineRow(
                                text = item.text,
                                state = lineState,
                                accentColor = accentColor,
                                onClick = onSeekTo?.let { seek ->
                                    {
                                        autoScrollEnabled = true
                                        val targetAudioMs = LyricsSyncClock.seekPositionForLine(
                                            lineStartMs = item.startMs,
                                            lyricOffsetMs = lyricOffsetMs,
                                            durationMs = effectiveDurationMs,
                                        )
                                        seek(targetAudioMs)
                                    }
                                },
                            )
                        }

                        is LyricsItem.StanzaBreak -> {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }

                if (showLoreNote) {
                    track.loreNote?.takeIf { it.isNotBlank() }?.let { lore ->
                        item(key = "${track.id}-lyrics-lore-footer") {
                            Spacer(modifier = Modifier.height(14.dp))
                            DiscreetLoreQuoteCard(
                                loreNote = lore,
                                featuredIn = track.credits.featuredIn,
                                accentColor = accentColor,
                            )
                        }
                    }
                }
            }
        }

        // Botón discreto "Recentrar" cuando el usuario desliza manualmente
        AnimatedVisibility(
            visible = !autoScrollEnabled && (activeItemIndex >= 0 || listState.firstVisibleItemIndex > 0),
            enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(role = Role.Button) {
                        autoScrollEnabled = true
                        recenterPulse++
                    },
                shape = RoundedCornerShape(999.dp),
                color = EditorialCardBg.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.65f)),
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ArixuIcons.CenterFocus,
                        contentDescription = "Recentrar letra activa",
                        tint = ArixuColors.AccentActive,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = strings.lyricsRecenter,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

/**
 * Centra suavemente la línea [targetIndex] en la banda focal superior-central (~36% del viewport)
 * usando desplazamiento exacto por píxel (`animateScrollBy`) cuando el verso ya está en pantalla
 * para evitar los tirones de estimación de `LazyColumn`, o salto directo si hubo un `seek` grande.
 */
private suspend fun LazyListState.smoothCenterLyricItem(
    targetIndex: Int,
    viewportHeightPx: Int,
    immediate: Boolean,
) {
    if (viewportHeightPx <= 0 || targetIndex < 0) return

    val focalY = (viewportHeightPx * 0.36f).toInt()
    val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    if (visibleItem != null) {
        val itemCenterY = visibleItem.offset + (visibleItem.size / 2)
        val deltaPx = (itemCenterY - focalY).toFloat()
        if (abs(deltaPx) < 6f) return
        if (immediate) {
            scrollBy(deltaPx)
        } else {
            animateScrollBy(
                value = deltaPx,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            )
        }
        return
    }

    val approxTopOffsetPx = -(viewportHeightPx * 0.30f).toInt()
    val distance = abs(targetIndex - firstVisibleItemIndex)
    if (immediate || distance > 8) {
        scrollToItem(index = targetIndex, scrollOffset = approxTopOffsetPx)
        // Tras medir el ítem recién traído a pantalla, ajustamos con precisión su centro vertical
        withFrameNanos { }
        val settled = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex } ?: return
        val settledDelta = (settled.offset + (settled.size / 2) - focalY).toFloat()
        if (abs(settledDelta) > 10f) {
            scrollBy(settledDelta)
        }
    } else {
        animateScrollToItem(index = targetIndex, scrollOffset = approxTopOffsetPx)
    }
}

@Composable
private fun OffsetStepPill(
    label: String,
    enabled: Boolean,
    accentColor: Color = Color.White,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = if (enabled) 0.10f else 0.04f),
        border = BorderStroke(
            1.dp,
            accentColor.copy(alpha = if (enabled) 0.32f else 0.10f),
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White.copy(alpha = if (enabled) 0.92f else 0.35f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun SyncedLyricLineRow(
    text: String,
    state: LyricLineState,
    accentColor: Color,
    onClick: (() -> Unit)?,
) {
    val isActive = state == LyricLineState.ACTIVE
    val textColor by animateColorAsState(
        targetValue = when (state) {
            LyricLineState.ACTIVE -> Color.White
            LyricLineState.PAST -> Color.White.copy(alpha = 0.32f)
            LyricLineState.UPCOMING -> Color.White.copy(alpha = 0.56f)
        },
        animationSpec = tween(durationMillis = 150),
        label = "LyricLineColor",
    )
    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            EditorialCardBg.copy(alpha = 0.58f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 150),
        label = "LyricContainerColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) {
            accentColor.copy(alpha = 0.42f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 150),
        label = "LyricBorderColor",
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.035f else 0.985f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "LyricLineScale",
    )
    val barAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "LyricAccentBarAlpha",
    )

    val rowShape = RoundedCornerShape(12.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = rowShape,
        color = containerColor,
        border = if (isActive) BorderStroke(1.dp, borderColor) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(
                    horizontal = if (isActive) 12.dp else 8.dp,
                    vertical = if (isActive) 10.dp else 4.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(ArixuColors.AccentActive.copy(alpha = barAlpha)),
            )

            Spacer(modifier = Modifier.width(if (isActive) 12.dp else 8.dp))

            Text(
                text = text,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 21.sp,
                    lineHeight = 30.sp,
                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                    letterSpacing = (-0.25).sp,
                ),
                color = textColor,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
            )
        }
    }
}

/**
 * Estado editorial enriquecido cuando una canción no tiene letra disponible:
 * - Marco de portada con profundidad sutil y sello de Era/estilo.
 * - Visualizador/indicador de ritmo ligero animado mientras suena.
 * - Ficha de *lore* y créditos en formato cita editorial.
 * - Accesos discretos para abrir los mini-anuncios comunitarios (con cierre `X`) o la cola sin cortar el audio.
 */
@Composable
private fun RichNoLyricsState(
    track: Track,
    lyricists: String,
    eraName: String?,
    accentColor: Color,
    isPlaying: Boolean,
    showLoreNote: Boolean,
    queueCount: Int,
    embeddedInSideways: Boolean = false,
    onOpenPromoAd: (() -> Unit)?,
    onOpenQueue: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val producers = remember(track.credits.producersOrTools) {
        track.credits.producersOrTools
            .filter { it.isNotBlank() }
            .joinToString(", ")
    }
    val resolvedLoreQuote = remember(track.loreNote, showLoreNote, lyricists, eraName, track.credits.featuredIn) {
        val rawLore = if (showLoreNote) track.loreNote?.takeIf { it.isNotBlank() } else null
        rawLore ?: buildString {
            append("Tema de la comunidad creado por ")
            append(lyricists)
            val context = track.credits.featuredIn?.takeIf { it.isNotBlank() } ?: eraName
            if (!context.isNullOrBlank()) {
                append(" dentro de ")
                append(context)
            }
            append(".")
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val compactHeight = maxHeight < 420.dp
        val artworkSize = if (compactHeight) 110.dp else 148.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                space = if (compactHeight) 12.dp else 16.dp,
                alignment = if (embeddedInSideways) Alignment.CenterVertically else Alignment.Top,
            ),
        ) {
            // 1. Marco de portada con profundidad sutil (en Sideways la portada ya luce en la columna izquierda)
            if (!embeddedInSideways) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(artworkSize + 44.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.24f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = EditorialCardBg.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 14.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CoverArtwork(
                                title = track.title,
                                coverUrl = track.coverUrl,
                                accentColor = accentColor,
                                size = artworkSize,
                                cornerRadius = 12.dp,
                                isPlayingIndicator = isPlaying,
                                modifier = Modifier.shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(12.dp),
                                ),
                            )

                            Row(
                                modifier = Modifier.width(artworkSize),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = (eraName ?: track.style).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        letterSpacing = 0.9.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = track.releaseDate.take(4).ifBlank { "LIVE" },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = Color.White.copy(alpha = 0.50f),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Visualizador / indicador de ritmo ligero
            LightweightRhythmVisualizer(
                isPlaying = isPlaying,
                accentColor = accentColor,
            )

            // 3. Ficha de lore / créditos en formato cita editorial
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = EditorialCardBg.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(accentColor),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "FICHA DE LORE Y CRÉDITOS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.1.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ArixuColors.AccentActive,
                            )
                            Text(
                                text = "SIN LETRA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.9.sp,
                                ),
                                color = Color.White.copy(alpha = 0.45f),
                            )
                        }

                        Text(
                            text = "«$resolvedLoreQuote»",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = FontStyle.Italic,
                                lineHeight = 22.sp,
                            ),
                            color = Color.White.copy(alpha = 0.92f),
                        )

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = Color.White.copy(alpha = 0.09f),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CreditMetaColumn(
                                label = "AUTORÍA",
                                value = lyricists,
                                modifier = Modifier.weight(1f),
                            )
                            CreditMetaColumn(
                                label = if (!track.credits.featuredIn.isNullOrBlank()) "DIRECTO" else "PRODUCCIÓN",
                                value = track.credits.featuredIn?.takeIf { it.isNotBlank() }
                                    ?: producers.ifBlank { "Comunidad ImArixu" },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // 4. Accesos discretos sin cortar la reproducción
            if (onOpenPromoAd != null || onOpenQueue != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onOpenPromoAd != null) {
                        DiscreetNoLyricsActionPill(
                            icon = ArixuIcons.Sparkles,
                            label = "Anuncios comunidad",
                            accentColor = accentColor,
                            onClick = onOpenPromoAd,
                        )
                    }
                    if (onOpenQueue != null) {
                        val queueLabel = if (queueCount > 0) "Ver cola ($queueCount)" else "Ver cola"
                        DiscreetNoLyricsActionPill(
                            icon = ArixuIcons.QueueMusic,
                            label = queueLabel,
                            accentColor = ArixuColors.AccentActive,
                            onClick = onOpenQueue,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun LightweightRhythmVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
) {
    val barMultipliers = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "NoLyricsRhythmVisualizer")
        val bar0 by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
            label = "bar0",
        )
        val bar1 by transition.animateFloat(
            initialValue = 0.84f,
            targetValue = 0.26f,
            animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
            label = "bar1",
        )
        val bar2 by transition.animateFloat(
            initialValue = 0.36f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(390), RepeatMode.Reverse),
            label = "bar2",
        )
        val bar3 by transition.animateFloat(
            initialValue = 0.90f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(tween(540), RepeatMode.Reverse),
            label = "bar3",
        )
        val bar4 by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.86f,
            animationSpec = infiniteRepeatable(tween(430), RepeatMode.Reverse),
            label = "bar4",
        )
        val bar5 by transition.animateFloat(
            initialValue = 0.72f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
            label = "bar5",
        )
        listOf(bar0, bar1, bar2, bar3, bar4, bar5)
    } else {
        listOf(0.28f, 0.42f, 0.34f, 0.46f, 0.30f, 0.38f)
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = EditorialCardBg.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.height(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                barMultipliers.forEachIndexed { idx, level ->
                    val barColor = if (idx % 2 == 0) accentColor else ArixuColors.AccentActive
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((16.dp * level).coerceAtLeast(4.dp))
                            .clip(CircleShape)
                            .background(barColor.copy(alpha = if (isPlaying) 0.95f else 0.45f)),
                    )
                }
            }

            Text(
                text = if (isPlaying) "SONANDO · MODO INSTRUMENTAL / SIN LETRA" else "EN PAUSA · SIN LETRA DISPONIBLE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun CreditMetaColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                letterSpacing = 0.9.sp,
            ),
            color = Color.White.copy(alpha = 0.48f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DiscreetNoLyricsActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = EditorialCardBg.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
private fun DiscreetLoreQuoteCard(
    loreNote: String,
    featuredIn: String?,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = EditorialCardBg.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "LORE DEL DIRECTO",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                    color = ArixuColors.AccentActive,
                )
                Text(
                    text = "«$loreNote»",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = Color.White.copy(alpha = 0.90f),
                )
                if (!featuredIn.isNullOrBlank()) {
                    Text(
                        text = "Destacado en: $featuredIn",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.62f),
                    )
                }
            }
        }
    }
}
