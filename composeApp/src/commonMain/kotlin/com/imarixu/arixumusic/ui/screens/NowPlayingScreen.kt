package com.imarixu.arixumusic.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.PlatformBackHandler
import com.imarixu.arixumusic.domain.lyrics.LyricsTimelineParser
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.player.CommunityPromoAdView
import com.imarixu.arixumusic.ui.components.player.CommunityPromoCatalog
import com.imarixu.arixumusic.ui.components.player.LyricsView
import com.imarixu.arixumusic.ui.components.player.PlayerBackdrop
import com.imarixu.arixumusic.ui.components.player.PlayerControlBar
import com.imarixu.arixumusic.ui.components.player.PlayerDragHandle
import com.imarixu.arixumusic.ui.components.player.PlayerHeroRow
import com.imarixu.arixumusic.ui.components.player.PlayerLayoutBreakpoints
import com.imarixu.arixumusic.ui.components.player.PlayerLayoutMode
import com.imarixu.arixumusic.ui.components.player.PlayerProgressBar
import com.imarixu.arixumusic.ui.components.player.PlayerQueueView
import com.imarixu.arixumusic.ui.components.player.PlayerVisualModeSwitcher
import com.imarixu.arixumusic.ui.components.player.PlayerVisualTab
import com.imarixu.arixumusic.ui.components.player.SidewaysPlayerLayout
import com.imarixu.arixumusic.ui.components.player.SwipeToDismissPlayerContainer
import com.imarixu.arixumusic.ui.components.player.VinylPlayerBody
import com.imarixu.arixumusic.ui.components.player.rememberSwipeToDismissPlayerState
import com.imarixu.arixumusic.ui.components.player.rememberVinylSpinAngle
import com.imarixu.arixumusic.ui.components.player.verticalDismissDragGesture
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuTheme
import com.imarixu.arixumusic.ui.theme.LocalArixuFontPreset
import com.imarixu.arixumusic.ui.theme.LocalArixuLastDarkPreset
import com.imarixu.arixumusic.ui.theme.LocalArixuThemePreset
import com.imarixu.arixumusic.ui.theme.LocalDataSaverMode
import com.imarixu.arixumusic.ui.theme.parseAccentHex
import kotlinx.coroutines.flow.StateFlow

private enum class PlayerContentMode {
    PANORAMIC,
    VINYL,
    LYRICS,
    PROMO_AD,
    QUEUE,
}

/**
 * Vista panorámica e inmersiva de reproducción de ArixuMusic:
 * - **Fondo envolvente:** portada del temazo a pantalla completa (`PlayerBackdrop`) con viñeta
 *   y degradado oscuro sutilmente tintado según `Era.accentHex`.
 * - **Bloque principal inferior-medio (`PlayerHeroRow`):** carátula cuadrada redondeada a la izquierda
 *   y título grande en negrita + autores/créditos (y `loreNote` compacto) a la derecha.
 * - **Alternancia fluida con `LYRICS` y mini-anuncio comunitario:** cambia a `LyricsView` o a
 *   `CommunityPromoAdView` (con botón `X` de cierre inmediato) manteniendo el fondo y el dock inferior
 *   fijo (`PlayerProgressBar` + `PlayerControlBar`) sin interrumpir la reproducción.
 * - **Responsive:** se adapta automáticamente a pantallas móviles verticales y a vistas apaisadas/escritorio.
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
    onSelectQueueTrack: (Track) -> Unit = {},
    initialLyricsMode: Boolean = false,
    initialVinylMode: Boolean = false,
    showLoreNote: Boolean = true,
    lyricOffsetMs: Long = 0L,
    onChangeLyricOffsetMs: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val track = playbackMeta.currentTrack ?: return
    val accentColor = remember(era?.accentHex) { parseAccentHex(era?.accentHex) }
    val appIsDark = ArixuColors.IsDark
    val hasSingableLyrics = remember(track.id, track.lyrics) {
        LyricsTimelineParser.hasSingableLyrics(track.lyrics)
    }
    val initialMode = when {
        initialVinylMode -> PlayerContentMode.VINYL
        initialLyricsMode -> PlayerContentMode.LYRICS
        else -> PlayerContentMode.PANORAMIC
    }
    var contentMode by rememberSaveable { mutableStateOf(initialMode) }
    var isVinylStyleEnabled by rememberSaveable { mutableStateOf(initialVinylMode) }
    var previousModeBeforeOverlay by rememberSaveable { mutableStateOf(initialMode) }
    var activePromoIndex by rememberSaveable {
        mutableStateOf(CommunityPromoCatalog.randomIndex())
    }
    var lastAutoPromoTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    var dismissedPromoTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    var manualSidewaysOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val dismissState = rememberSwipeToDismissPlayerState(onDismiss = onCollapse)
    val vinylRotationDegrees = rememberVinylSpinAngle(
        isPlaying = playbackMeta.isPlaying,
        isBuffering = playbackMeta.isBuffering,
    )

    val selectVisualTab: (PlayerVisualTab) -> Unit = { tab ->
        when (tab) {
            PlayerVisualTab.STANDARD -> {
                isVinylStyleEnabled = false
                contentMode = PlayerContentMode.PANORAMIC
            }
            PlayerVisualTab.VINYL -> {
                isVinylStyleEnabled = true
                contentMode = PlayerContentMode.VINYL
            }
            PlayerVisualTab.LYRICS -> {
                contentMode = PlayerContentMode.LYRICS
            }
        }
    }

    // Cuando cambia la pista: si no tiene letra rota automáticamente a un anuncio nuevo;
    // si tiene letra sale del modo anuncio para priorizar siempre las lyrics.
    LaunchedEffect(track.id, hasSingableLyrics) {
        if (hasSingableLyrics) {
            if (contentMode == PlayerContentMode.PROMO_AD) {
                contentMode = previousModeBeforeOverlay
            }
        } else if (lastAutoPromoTrackId != track.id) {
            lastAutoPromoTrackId = track.id
            activePromoIndex = CommunityPromoCatalog.randomIndex(excludingIndex = activePromoIndex)
        }
    }

    val showAutoPromoInLyrics = CommunityPromoCatalog.shouldShowAutoPromoInLyrics(
        hasSingableLyrics = hasSingableLyrics,
        dismissedForCurrentTrack = dismissedPromoTrackId == track.id,
    )

    val openPromoAd: () -> Unit = {
        if (!hasSingableLyrics && contentMode != PlayerContentMode.PROMO_AD) {
            if (contentMode != PlayerContentMode.QUEUE) {
                previousModeBeforeOverlay = contentMode
            }
            activePromoIndex = CommunityPromoCatalog.randomIndex(excludingIndex = activePromoIndex)
            contentMode = PlayerContentMode.PROMO_AD
        }
    }

    val openQueue: () -> Unit = {
        if (contentMode != PlayerContentMode.QUEUE) {
            if (contentMode != PlayerContentMode.PROMO_AD) {
                previousModeBeforeOverlay = contentMode
            }
            contentMode = PlayerContentMode.QUEUE
        }
    }

    val toggleQueue: () -> Unit = {
        if (contentMode == PlayerContentMode.QUEUE) {
            contentMode = previousModeBeforeOverlay
        } else {
            openQueue()
        }
    }

    PlatformBackHandler(
        enabled = contentMode == PlayerContentMode.PROMO_AD || contentMode == PlayerContentMode.QUEUE,
    ) {
        contentMode = previousModeBeforeOverlay
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val layoutSpec = PlayerLayoutBreakpoints.resolve(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            manualSidewaysOverride = manualSidewaysOverride,
        )
        // Si el usuario rota físicamente el dispositivo o cruza el breakpoint, se restablece el modo automático
        var lastAutoSideways by rememberSaveable { mutableStateOf(layoutSpec.isAutoSideways) }
        LaunchedEffect(layoutSpec.isAutoSideways) {
            if (lastAutoSideways != layoutSpec.isAutoSideways) {
                lastAutoSideways = layoutSpec.isAutoSideways
                manualSidewaysOverride = null
            }
        }
        val isWideLayout = maxWidth >= 600.dp
        val isShortLandscape = maxHeight < 500.dp
        val horizontalPadding = if (isWideLayout) 32.dp else 20.dp

        val currentThemePreset = LocalArixuThemePreset.current
        val preferredDarkPreset = LocalArixuLastDarkPreset.current
        val activeFontPreset = LocalArixuFontPreset.current
        val playerDarkPreset = currentThemePreset.darkCounterpart(preferredDark = preferredDarkPreset)

        SwipeToDismissPlayerContainer(
            state = dismissState,
            directDragEnabled = !layoutSpec.isSideways &&
                (contentMode == PlayerContentMode.PANORAMIC || contentMode == PlayerContentMode.VINYL),
            modifier = Modifier.fillMaxSize(),
        ) {
            // MaterialTheme oscuro completo conservando el vibe oscuro elegido y la familia tipográfica activa
            ArixuTheme(
                themeMode = ThemeModeOption.DARK,
                themePreset = playerDarkPreset,
                lastDarkThemePreset = playerDarkPreset,
                fontPreset = activeFontPreset,
                dataSaverMode = LocalDataSaverMode.current,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 1. Portada envolvente a pantalla completa con escudo de toques para no filtrar clics al Scaffold inferior
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    ) {
                        PlayerBackdrop(
                            coverUrl = track.coverUrl,
                            accentColor = accentColor,
                            isLyricsMode = contentMode != PlayerContentMode.PANORAMIC,
                            appIsDarkTheme = appIsDark,
                            isSideways = layoutSpec.isSideways,
                            themeBaseBackground = ArixuColors.Background,
                        )
                    }

                    // 2. Contenido protegido por safe areas / display cutouts (móviles apaisados y Web)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Crossfade(
                            targetState = layoutSpec.mode,
                            animationSpec = tween(durationMillis = 220),
                            label = "NowPlayingLayoutModeCrossfade",
                            modifier = Modifier
                                .widthIn(max = layoutSpec.maxContentWidth)
                                .fillMaxSize(),
                        ) { activeLayoutMode ->
                            when (activeLayoutMode) {
                                PlayerLayoutMode.SIDEWAYS -> {
                                    val isShowingLyricsInRightPane =
                                        contentMode != PlayerContentMode.QUEUE &&
                                            contentMode != PlayerContentMode.PROMO_AD

                                    SidewaysPlayerLayout(
                                        layoutSpec = layoutSpec,
                                        track = track,
                                        playbackMeta = playbackMeta,
                                        progressStateFlow = progressStateFlow,
                                        era = era,
                                        accentColor = accentColor,
                                        isFavorite = isFavorite,
                                        isLyricsHighlighted = isShowingLyricsInRightPane,
                                        isVinylMode = isVinylStyleEnabled || contentMode == PlayerContentMode.VINYL,
                                        vinylRotationDegreesState = vinylRotationDegrees,
                                        isQueueOpen = contentMode == PlayerContentMode.QUEUE,
                                        isPromoOpen = contentMode == PlayerContentMode.PROMO_AD ||
                                            (isShowingLyricsInRightPane && showAutoPromoInLyrics),
                                        showPromoAction = !hasSingableLyrics,
                                        onCollapse = onCollapse,
                                        onToggleFavorite = onToggleFavorite,
                                        onToggleShuffle = onToggleShuffle,
                                        onPrevious = onPrevious,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onNext = onNext,
                                        onCycleRepeatMode = onCycleRepeatMode,
                                        onSeekTo = onSeekTo,
                                        onToggleLyrics = {
                                            if (!isShowingLyricsInRightPane) {
                                                contentMode = PlayerContentMode.LYRICS
                                            } else if (showAutoPromoInLyrics) {
                                                dismissedPromoTrackId = track.id
                                            } else {
                                                contentMode = if (contentMode == PlayerContentMode.LYRICS) {
                                                    if (isVinylStyleEnabled) {
                                                        PlayerContentMode.VINYL
                                                    } else {
                                                        PlayerContentMode.PANORAMIC
                                                    }
                                                } else {
                                                    PlayerContentMode.LYRICS
                                                }
                                            }
                                        },
                                        onToggleVinylMode = {
                                            val nextVinyl = !(isVinylStyleEnabled || contentMode == PlayerContentMode.VINYL)
                                            isVinylStyleEnabled = nextVinyl
                                            if (contentMode == PlayerContentMode.VINYL && !nextVinyl) {
                                                contentMode = PlayerContentMode.PANORAMIC
                                            } else if (contentMode == PlayerContentMode.PANORAMIC && nextVinyl) {
                                                contentMode = PlayerContentMode.VINYL
                                            }
                                        },
                                        onToggleQueue = toggleQueue,
                                        onOpenPromoAd = if (!hasSingableLyrics) {
                                            {
                                                if (contentMode == PlayerContentMode.PROMO_AD || showAutoPromoInLyrics) {
                                                    dismissedPromoTrackId = track.id
                                                    if (contentMode == PlayerContentMode.PROMO_AD) {
                                                        contentMode = previousModeBeforeOverlay
                                                    }
                                                } else {
                                                    dismissedPromoTrackId = null
                                                    openPromoAd()
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                        onToggleSidewaysLayout = {
                                            manualSidewaysOverride = false
                                        },
                                        errorBanner = playbackMeta.errorMessage?.let { errorMsg ->
                                            {
                                                PlayerErrorBanner(
                                                    message = errorMsg,
                                                    onDismiss = onDismissError,
                                                )
                                            }
                                        },
                                        headerDragModifier = Modifier.verticalDismissDragGesture(
                                            state = dismissState,
                                            enabled = true,
                                        ),
                                        rightPaneContent = {
                                            val rightPaneMode = when (contentMode) {
                                                PlayerContentMode.QUEUE -> PlayerContentMode.QUEUE
                                                PlayerContentMode.PROMO_AD -> PlayerContentMode.PROMO_AD
                                                PlayerContentMode.LYRICS,
                                                PlayerContentMode.VINYL,
                                                PlayerContentMode.PANORAMIC,
                                                -> PlayerContentMode.LYRICS
                                            }

                                            Crossfade(
                                                targetState = rightPaneMode,
                                                animationSpec = tween(durationMillis = 200),
                                                label = "SidewaysRightPaneCrossfade",
                                                modifier = Modifier.fillMaxSize(),
                                            ) { paneMode ->
                                                when (paneMode) {
                                                    PlayerContentMode.QUEUE -> {
                                                        PlayerQueueView(
                                                            currentTrack = track,
                                                            queue = playbackMeta.queue,
                                                            accentColor = accentColor,
                                                            isPlaying = playbackMeta.isPlaying,
                                                            onSelectTrack = onSelectQueueTrack,
                                                            onClose = { contentMode = previousModeBeforeOverlay },
                                                        )
                                                    }

                                                    PlayerContentMode.PROMO_AD -> {
                                                        val activeAd = CommunityPromoCatalog.adAt(activePromoIndex)
                                                        CommunityPromoAdView(
                                                            track = track,
                                                            promoAd = activeAd,
                                                            currentIndex = activePromoIndex.mod(CommunityPromoCatalog.ALL_ADS.size),
                                                            totalCount = CommunityPromoCatalog.ALL_ADS.size,
                                                            isPlaying = playbackMeta.isPlaying,
                                                            accentColor = accentColor,
                                                            onClose = {
                                                                dismissedPromoTrackId = track.id
                                                                contentMode = previousModeBeforeOverlay
                                                            },
                                                            onNextAd = {
                                                                activePromoIndex = CommunityPromoCatalog.randomIndex(
                                                                    excludingIndex = activePromoIndex,
                                                                )
                                                            },
                                                            onCollapsePlayer = onCollapse,
                                                            onOpenQueue = openQueue,
                                                            showHeader = false,
                                                        )
                                                    }

                                                    PlayerContentMode.LYRICS,
                                                    PlayerContentMode.VINYL,
                                                    PlayerContentMode.PANORAMIC,
                                                    -> {
                                                        Crossfade(
                                                            targetState = showAutoPromoInLyrics,
                                                            animationSpec = tween(durationMillis = 200),
                                                            label = "SidewaysLyricsOrPromoCrossfade",
                                                            modifier = Modifier.fillMaxSize(),
                                                        ) { showingAutoPromo ->
                                                            if (showingAutoPromo) {
                                                                val activeAd = CommunityPromoCatalog.adAt(activePromoIndex)
                                                                CommunityPromoAdView(
                                                                    track = track,
                                                                    promoAd = activeAd,
                                                                    currentIndex = activePromoIndex.mod(CommunityPromoCatalog.ALL_ADS.size),
                                                                    totalCount = CommunityPromoCatalog.ALL_ADS.size,
                                                                    isPlaying = playbackMeta.isPlaying,
                                                                    accentColor = accentColor,
                                                                    onClose = { dismissedPromoTrackId = track.id },
                                                                    onNextAd = {
                                                                        activePromoIndex = CommunityPromoCatalog.randomIndex(
                                                                            excludingIndex = activePromoIndex,
                                                                        )
                                                                    },
                                                                    onCollapsePlayer = onCollapse,
                                                                    onOpenQueue = openQueue,
                                                                    showHeader = false,
                                                                )
                                                            } else {
                                                                LyricsView(
                                                                    track = track,
                                                                    progressStateFlow = progressStateFlow,
                                                                    accentColor = accentColor,
                                                                    isPlaying = playbackMeta.isPlaying,
                                                                    eraName = era?.name,
                                                                    queueCount = playbackMeta.queue.size,
                                                                    lyricOffsetMs = lyricOffsetMs,
                                                                    onChangeLyricOffsetMs = onChangeLyricOffsetMs,
                                                                    showLoreNote = showLoreNote,
                                                                    showHeader = false,
                                                                    embeddedInSideways = true,
                                                                    onCollapse = onCollapse,
                                                                    onSeekTo = onSeekTo,
                                                                    onOpenPromoAd = if (!hasSingableLyrics) {
                                                                        {
                                                                            dismissedPromoTrackId = null
                                                                            activePromoIndex = CommunityPromoCatalog.randomIndex(
                                                                                excludingIndex = activePromoIndex,
                                                                            )
                                                                        }
                                                                    } else {
                                                                        null
                                                                    },
                                                                    onOpenQueue = openQueue,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    )
                                }

                                PlayerLayoutMode.PORTRAIT -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = horizontalPadding,
                                                vertical = if (isShortLandscape) 4.dp else 8.dp,
                                            ),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        // Asa visual superior arrastrable en todos los modos (normal, letras y tarjeta promo)
                                        PlayerDragHandle(state = dismissState)

                                        Crossfade(
                                            targetState = contentMode,
                                            animationSpec = tween(durationMillis = 220),
                                            label = "NowPlayingBackdropCrossfade",
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                        ) { mode ->
                                            when (mode) {
                                                PlayerContentMode.LYRICS -> {
                                                    Crossfade(
                                                        targetState = showAutoPromoInLyrics,
                                                        animationSpec = tween(durationMillis = 200),
                                                        label = "LyricsOrNoLyricsPromoCrossfade",
                                                        modifier = Modifier.fillMaxSize(),
                                                    ) { showingAutoPromo ->
                                                        if (showingAutoPromo) {
                                                            val activeAd = CommunityPromoCatalog.adAt(activePromoIndex)
                                                            CommunityPromoAdView(
                                                                track = track,
                                                                promoAd = activeAd,
                                                                currentIndex = activePromoIndex.mod(CommunityPromoCatalog.ALL_ADS.size),
                                                                totalCount = CommunityPromoCatalog.ALL_ADS.size,
                                                                isPlaying = playbackMeta.isPlaying,
                                                                accentColor = accentColor,
                                                                onClose = { dismissedPromoTrackId = track.id },
                                                                onNextAd = {
                                                                    activePromoIndex = CommunityPromoCatalog.randomIndex(
                                                                        excludingIndex = activePromoIndex,
                                                                    )
                                                                },
                                                                onCollapsePlayer = onCollapse,
                                                                onOpenQueue = openQueue,
                                                                headerModifier = Modifier.verticalDismissDragGesture(
                                                                    state = dismissState,
                                                                    enabled = true,
                                                                ),
                                                            )
                                                        } else {
                                                            LyricsView(
                                                                track = track,
                                                                progressStateFlow = progressStateFlow,
                                                                accentColor = accentColor,
                                                                isPlaying = playbackMeta.isPlaying,
                                                                eraName = era?.name,
                                                                queueCount = playbackMeta.queue.size,
                                                                lyricOffsetMs = lyricOffsetMs,
                                                                onChangeLyricOffsetMs = onChangeLyricOffsetMs,
                                                                showLoreNote = showLoreNote,
                                                                onCollapse = onCollapse,
                                                                onSeekTo = onSeekTo,
                                                                onOpenPromoAd = if (!hasSingableLyrics) {
                                                                    {
                                                                        dismissedPromoTrackId = null
                                                                        activePromoIndex = CommunityPromoCatalog.randomIndex(
                                                                            excludingIndex = activePromoIndex,
                                                                        )
                                                                    }
                                                                } else {
                                                                    null
                                                                },
                                                                onOpenQueue = openQueue,
                                                                onOpenVinylMode = { selectVisualTab(PlayerVisualTab.VINYL) },
                                                                onEnableSideways = if (layoutSpec.isSidewaysEligible) {
                                                                    { manualSidewaysOverride = true }
                                                                } else {
                                                                    null
                                                                },
                                                                headerModifier = Modifier.verticalDismissDragGesture(
                                                                    state = dismissState,
                                                                    enabled = true,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }

                                                PlayerContentMode.PROMO_AD -> {
                                                    val activeAd = CommunityPromoCatalog.adAt(activePromoIndex)
                                                    CommunityPromoAdView(
                                                        track = track,
                                                        promoAd = activeAd,
                                                        currentIndex = activePromoIndex.mod(CommunityPromoCatalog.ALL_ADS.size),
                                                        totalCount = CommunityPromoCatalog.ALL_ADS.size,
                                                        isPlaying = playbackMeta.isPlaying,
                                                        accentColor = accentColor,
                                                        onClose = { contentMode = previousModeBeforeOverlay },
                                                        onNextAd = {
                                                            activePromoIndex = CommunityPromoCatalog.randomIndex(
                                                                excludingIndex = activePromoIndex,
                                                            )
                                                        },
                                                        onCollapsePlayer = onCollapse,
                                                        onOpenQueue = openQueue,
                                                        headerModifier = Modifier.verticalDismissDragGesture(
                                                            state = dismissState,
                                                            enabled = true,
                                                        ),
                                                    )
                                                }

                                                PlayerContentMode.QUEUE -> {
                                                    PlayerQueueView(
                                                        currentTrack = track,
                                                        queue = playbackMeta.queue,
                                                        accentColor = accentColor,
                                                        isPlaying = playbackMeta.isPlaying,
                                                        onSelectTrack = { selected ->
                                                            onSelectQueueTrack(selected)
                                                        },
                                                        onClose = { contentMode = previousModeBeforeOverlay },
                                                        headerModifier = Modifier.verticalDismissDragGesture(
                                                            state = dismissState,
                                                            enabled = true,
                                                        ),
                                                    )
                                                }

                                                PlayerContentMode.VINYL -> {
                                                    VinylPlayerBody(
                                                        track = track,
                                                        era = era,
                                                        accentColor = accentColor,
                                                        isPlaying = playbackMeta.isPlaying,
                                                        isBuffering = playbackMeta.isBuffering,
                                                        rotationDegreesState = vinylRotationDegrees,
                                                        isShortLandscape = isShortLandscape,
                                                        showLoreNote = showLoreNote,
                                                        showSidewaysToggle = layoutSpec.isSidewaysEligible,
                                                        onCollapse = onCollapse,
                                                        onSelectVisualTab = selectVisualTab,
                                                        onOpenPromoAd = if (!hasSingableLyrics) openPromoAd else null,
                                                        onOpenQueue = openQueue,
                                                        onEnableSideways = { manualSidewaysOverride = true },
                                                    )
                                                }

                                                PlayerContentMode.PANORAMIC -> {
                                                    PanoramicPlayerBody(
                                                        track = track,
                                                        era = era,
                                                        accentColor = accentColor,
                                                        isPlaying = playbackMeta.isPlaying,
                                                        isWideLayout = isWideLayout,
                                                        isShortLandscape = isShortLandscape,
                                                        showLoreNote = showLoreNote,
                                                        showSidewaysToggle = layoutSpec.isSidewaysEligible,
                                                        onCollapse = onCollapse,
                                                        onSelectVisualTab = selectVisualTab,
                                                        onOpenPromoAd = if (!hasSingableLyrics) openPromoAd else null,
                                                        onOpenQueue = openQueue,
                                                        onEnableSideways = { manualSidewaysOverride = true },
                                                    )
                                                }
                                            }
                                        }

                                        playbackMeta.errorMessage?.let { errorMsg ->
                                            Spacer(modifier = Modifier.height(6.dp))
                                            PlayerErrorBanner(
                                                message = errorMsg,
                                                onDismiss = onDismissError,
                                            )
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    top = if (isShortLandscape) 4.dp else 10.dp,
                                                    bottom = if (isShortLandscape) 2.dp else 6.dp,
                                                ),
                                            verticalArrangement = Arrangement.spacedBy(if (isShortLandscape) 4.dp else 8.dp),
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
                                                isLyricsVisible = contentMode == PlayerContentMode.LYRICS,
                                                activeColor = ArixuColors.AccentActive,
                                                onToggleFavorite = onToggleFavorite,
                                                onToggleShuffle = onToggleShuffle,
                                                onPrevious = onPrevious,
                                                onTogglePlayPause = onTogglePlayPause,
                                                onNext = onNext,
                                                onCycleRepeatMode = onCycleRepeatMode,
                                                onToggleLyrics = {
                                                    contentMode = if (contentMode == PlayerContentMode.LYRICS) {
                                                        if (isVinylStyleEnabled) {
                                                            PlayerContentMode.VINYL
                                                        } else {
                                                            PlayerContentMode.PANORAMIC
                                                        }
                                                    } else {
                                                        PlayerContentMode.LYRICS
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanoramicPlayerBody(
    track: Track,
    era: Era?,
    accentColor: Color,
    isPlaying: Boolean,
    isWideLayout: Boolean,
    isShortLandscape: Boolean,
    showLoreNote: Boolean,
    showSidewaysToggle: Boolean = false,
    onCollapse: () -> Unit,
    onSelectVisualTab: (PlayerVisualTab) -> Unit = {},
    onOpenPromoAd: (() -> Unit)?,
    onOpenQueue: () -> Unit,
    onEnableSideways: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Barra superior discreta sobre la portada envolvente con selector rápido Portada | Vinilo | Letras
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.size(38.dp),
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = ArixuIcons.ChevronDown,
                        contentDescription = "Minimizar reproductor",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            PlayerVisualModeSwitcher(
                selectedTab = PlayerVisualTab.STANDARD,
                onSelectTab = onSelectVisualTab,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showSidewaysToggle) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.34f),
                        border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.55f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        IconButton(onClick = onEnableSideways) {
                            Icon(
                                imageVector = ArixuIcons.SplitLayout,
                                contentDescription = "Activar vista horizontal Sideways",
                                tint = ArixuColors.AccentActive,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.34f),
                    border = BorderStroke(
                        1.dp,
                        if (onOpenPromoAd != null) accentColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f),
                    ),
                    modifier = Modifier.size(40.dp),
                ) {
                    if (onOpenPromoAd != null) {
                        IconButton(onClick = onOpenPromoAd) {
                            Icon(
                                imageVector = ArixuIcons.Sparkles,
                                contentDescription = "Ver tarjeta promocional de ImArixu",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    } else {
                        IconButton(onClick = onOpenQueue) {
                            Icon(
                                imageVector = ArixuIcons.QueueMusic,
                                contentDescription = "Ver cola de reproducción",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }

        // Zona inferior-media: insignia sutil de Era + carátula cuadrada + título grande y créditos
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (isShortLandscape) 4.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            era?.name?.takeIf { it.isNotBlank() }?.let { eraName ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.36f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = eraName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }

            PlayerHeroRow(
                track = track,
                accentColor = accentColor,
                isPlaying = isPlaying,
                isWideLayout = isWideLayout,
                showLoreNote = showLoreNote && !isShortLandscape,
            )
        }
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
        color = ArixuColors.Error.copy(alpha = 0.22f),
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
                color = Color.White,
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
