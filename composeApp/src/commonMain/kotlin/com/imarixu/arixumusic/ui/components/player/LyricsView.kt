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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.imarixu.arixumusic.domain.lyrics.LyricLineState
import com.imarixu.arixumusic.domain.lyrics.LyricsItem
import com.imarixu.arixumusic.domain.lyrics.LyricsSyncMode
import com.imarixu.arixumusic.domain.lyrics.LyricsTimelineParser
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

private val EditorialCardBg = Color(0xFF101014)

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
    onSeekTo: ((Long) -> Unit)? = null,
    onOpenPromoAd: (() -> Unit)? = null,
    onOpenQueue: (() -> Unit)? = null,
    showLoreNote: Boolean = true,
    headerModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val lyricists = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val hasRawLyrics = remember(track.id, track.lyrics) {
        !track.lyrics.isNullOrBlank()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Cabecera compacta: portada + título + autores + accesos discretos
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

            if (onOpenQueue != null && hasRawLyrics) {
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

            if (onOpenPromoAd != null && hasRawLyrics) {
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
                    color = EditorialCardBg.copy(alpha = 0.76f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Sparkles,
                            contentDescription = "Ver mini-anuncio de ImArixu",
                            tint = accentColor,
                            modifier = Modifier.size(13.dp),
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

        if (!hasRawLyrics) {
            RichNoLyricsState(
                track = track,
                lyricists = lyricists,
                eraName = eraName,
                accentColor = accentColor,
                isPlaying = isPlaying,
                showLoreNote = showLoreNote,
                queueCount = queueCount,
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
 * Composable hoja que observa [progressStateFlow] de forma aislada para que los ticks de progreso
 * no recompongan la cabecera ni el resto de `NowPlayingScreen`.
 */
@Composable
private fun SyncedLyricsBody(
    track: Track,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    accentColor: Color,
    showLoreNote: Boolean,
    onSeekTo: ((Long) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val progress by progressStateFlow.collectAsState()
    val effectiveDurationMs = if (progress.durationMs > 0L) {
        progress.durationMs
    } else {
        track.durationSec.coerceAtLeast(0) * 1_000L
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
    val coroutineScope = rememberCoroutineScope()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var autoScrollEnabled by remember(track.id) { mutableStateOf(true) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }

    val activeItemIndex = remember(timeline, progress.progressMs) {
        timeline.findActiveItemIndex(progress.progressMs)
    }

    // Al cambiar de canción, reactiva el seguimiento y vuelve al inicio sin cortar el audio
    LaunchedEffect(track.id) {
        autoScrollEnabled = true
        listState.scrollToItem(0)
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

    // Scroll centrado automático suave cuando cambia la línea activa
    LaunchedEffect(track.id, activeItemIndex, autoScrollEnabled, viewportHeightPx) {
        if (!autoScrollEnabled || activeItemIndex < 0 || viewportHeightPx <= 0) return@LaunchedEffect
        val centerOffsetPx = -(viewportHeightPx * 0.34f).toInt()
        listState.animateScrollToItem(
            index = activeItemIndex,
            scrollOffset = centerOffsetPx,
        )
    }

    val syncBadgeText = when (timeline.syncMode) {
        LyricsSyncMode.TIMED_LRC -> "SINCRONIZADA"
        LyricsSyncMode.ESTIMATED -> "RITMO ESTIMADO"
    }

    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Indicador editorial discreto del modo de sincronización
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
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (autoScrollEnabled) accentColor else Color.White.copy(alpha = 0.35f)),
                    )
                    Text(
                        text = if (autoScrollEnabled) syncBadgeText else "EXPLORACIÓN MANUAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White.copy(alpha = 0.60f),
                    )
                }

                if (onSeekTo != null) {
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
                                        seek(item.startMs)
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
            visible = !autoScrollEnabled && activeItemIndex >= 0,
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
                        if (activeItemIndex >= 0 && viewportHeightPx > 0) {
                            coroutineScope.launch {
                                val centerOffsetPx = -(viewportHeightPx * 0.34f).toInt()
                                listState.animateScrollToItem(
                                    index = activeItemIndex,
                                    scrollOffset = centerOffsetPx,
                                )
                            }
                        }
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
                        text = "Recentrar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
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
        animationSpec = tween(durationMillis = 260),
        label = "LyricLineColor",
    )
    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            EditorialCardBg.copy(alpha = 0.58f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 240),
        label = "LyricContainerColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) {
            accentColor.copy(alpha = 0.42f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 240),
        label = "LyricBorderColor",
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.035f else 0.985f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "LyricLineScale",
    )
    val barAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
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
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 12.dp else 16.dp),
        ) {
            // 1. Marco de portada con profundidad sutil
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
