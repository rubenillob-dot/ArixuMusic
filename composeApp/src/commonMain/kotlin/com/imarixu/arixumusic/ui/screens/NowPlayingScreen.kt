package com.imarixu.arixumusic.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.PlatformBackHandler
import com.imarixu.arixumusic.domain.lyrics.LyricsTimelineParser
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.ui.components.ArixuFavoriteIcon
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.player.CommunityPromoAdView
import com.imarixu.arixumusic.ui.components.player.CommunityPromoCatalog
import com.imarixu.arixumusic.ui.components.player.LyricsView
import com.imarixu.arixumusic.ui.components.player.PlaybackCapsuleControls
import com.imarixu.arixumusic.ui.components.player.PlayerBackdrop
import com.imarixu.arixumusic.ui.components.player.PlayerLayoutBreakpoints
import com.imarixu.arixumusic.ui.components.player.PlayerLayoutMode
import com.imarixu.arixumusic.ui.components.player.PlayerProgressBar
import com.imarixu.arixumusic.ui.components.player.PlayerQueueView
import com.imarixu.arixumusic.ui.components.player.PlayerVisualModeSwitcher
import com.imarixu.arixumusic.ui.components.player.PlayerVisualTab
import com.imarixu.arixumusic.ui.components.player.ReferenceVinylPlayerStage
import com.imarixu.arixumusic.ui.components.player.SidewaysPlayerLayout
import com.imarixu.arixumusic.ui.components.player.SwipeToDismissPlayerContainer
import com.imarixu.arixumusic.ui.components.player.VerticalEditorialPlayerBody
import com.imarixu.arixumusic.ui.components.player.playbackRepeatActiveColor
import com.imarixu.arixumusic.ui.components.player.playbackToggleActiveColor
import com.imarixu.arixumusic.ui.components.player.rememberSwipeToDismissPlayerState
import com.imarixu.arixumusic.ui.components.player.rememberVinylSpinAngle
import com.imarixu.arixumusic.ui.components.player.repeatModeContentDescription
import com.imarixu.arixumusic.ui.components.player.shuffleContentDescription
import com.imarixu.arixumusic.ui.components.player.verticalDismissDragGesture
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuTheme
import com.imarixu.arixumusic.ui.theme.LocalArixuFontPreset
import com.imarixu.arixumusic.ui.theme.LocalArixuLastDarkPreset
import com.imarixu.arixumusic.ui.theme.LocalArixuThemePreset
import com.imarixu.arixumusic.ui.theme.LocalDataSaverMode
import com.imarixu.arixumusic.ui.theme.contrastingInkOn
import com.imarixu.arixumusic.ui.theme.parseAccentHex
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private enum class PlayerContentMode {
    PANORAMIC,
    VINYL,
    LYRICS,
    PROMO_AD,
    QUEUE,
}

private val DefaultVolumeFlow: StateFlow<Float> = MutableStateFlow(0.8f)

/**
 * Pantalla de reproducción editorial de ArixuMusic en vertical y horizontal (**Sideways**):
 * - **Selector minimalista `Portada` · `Vinilo` · `Letras`** en la cabecera segura (vertical y horizontal)
 *   para alternar estilos visuales sin cortar ni reiniciar la pista.
 * - **Fondo reactivo a la portada:** atmósfera orgánica suavizada y blooms cromáticos adaptados al tema activo.
 * - **Modo Vinilo (vertical):** vinilo gigante sangrado en la zona superior con surcos y portada central,
 *   barra de progreso curva integrada, identidad centrada, slider vertical de volumen a la izquierda,
 *   cápsula semitransparente de controles al centro y columna lateral de acciones a la derecha.
 * - **Modo Sideways (horizontal / escritorio):** portada o vinilo giratorio a la izquierda; selector minimalista,
 *   metadatos, letras sincronizadas (o estado sin letra / mini-anuncio con `X` / cola) y controles en cápsula a la derecha.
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
    volumeStateFlow: StateFlow<Float> = DefaultVolumeFlow,
    onSetVolume: (Float) -> Unit = {},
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
        var lastAutoSideways by rememberSaveable { mutableStateOf(layoutSpec.isAutoSideways) }
        LaunchedEffect(layoutSpec.isAutoSideways) {
            if (lastAutoSideways != layoutSpec.isAutoSideways) {
                lastAutoSideways = layoutSpec.isAutoSideways
                manualSidewaysOverride = null
            }
        }

        val isShortPortrait = maxHeight < 710.dp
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
            ArixuTheme(
                themeMode = ThemeModeOption.DARK,
                themePreset = playerDarkPreset,
                lastDarkThemePreset = playerDarkPreset,
                fontPreset = activeFontPreset,
                dataSaverMode = LocalDataSaverMode.current,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 1. Fondo reactivo a la portada + blooms orgánicos + escudo de toques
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
                            isLyricsMode = contentMode == PlayerContentMode.LYRICS,
                            appIsDarkTheme = appIsDark,
                            isSideways = layoutSpec.isSideways,
                            isVinylMode = contentMode == PlayerContentMode.VINYL ||
                                (layoutSpec.isSideways && isVinylStyleEnabled),
                            themeBaseBackground = ArixuColors.Background,
                        )
                    }

                    // 2. Contenido principal: en Vinilo vertical el disco sangra full-bleed detrás de la barra de estado
                    // mientras todos los controles interactivos respetan WindowInsets.safeDrawing
                    val isFullBleedPortraitVinyl = !layoutSpec.isSideways && contentMode == PlayerContentMode.VINYL
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isFullBleedPortraitVinyl) {
                                    Modifier
                                } else {
                                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                                },
                            ),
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
                                    val selectedTab = when (contentMode) {
                                        PlayerContentMode.VINYL -> PlayerVisualTab.VINYL
                                        PlayerContentMode.PANORAMIC -> PlayerVisualTab.STANDARD
                                        PlayerContentMode.LYRICS,
                                        PlayerContentMode.PROMO_AD,
                                        PlayerContentMode.QUEUE,
                                        -> PlayerVisualTab.LYRICS
                                    }
                                    val isShowingLyricsInRightPane =
                                        contentMode != PlayerContentMode.QUEUE &&
                                            contentMode != PlayerContentMode.PROMO_AD

                                    SidewaysPlayerLayout(
                                        layoutSpec = layoutSpec,
                                        track = track,
                                        playbackMeta = playbackMeta,
                                        progressStateFlow = progressStateFlow,
                                        volumeStateFlow = volumeStateFlow,
                                        era = era,
                                        accentColor = accentColor,
                                        isFavorite = isFavorite,
                                        selectedVisualTab = selectedTab,
                                        isVinylArtwork = isVinylStyleEnabled || contentMode == PlayerContentMode.VINYL,
                                        vinylRotationDegreesState = vinylRotationDegrees,
                                        isQueueOpen = contentMode == PlayerContentMode.QUEUE,
                                        isPromoOpen = contentMode == PlayerContentMode.PROMO_AD ||
                                            (isShowingLyricsInRightPane && showAutoPromoInLyrics),
                                        showPromoAction = !hasSingableLyrics,
                                        onCollapse = onCollapse,
                                        onSelectVisualTab = selectVisualTab,
                                        onToggleFavorite = onToggleFavorite,
                                        onToggleShuffle = onToggleShuffle,
                                        onPrevious = onPrevious,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onNext = onNext,
                                        onCycleRepeatMode = onCycleRepeatMode,
                                        onSeekTo = onSeekTo,
                                        onSetVolume = onSetVolume,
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
                                        onToggleSidewaysLayout = { manualSidewaysOverride = false },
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
                                    val selectedPortraitTab = when (contentMode) {
                                        PlayerContentMode.VINYL -> PlayerVisualTab.VINYL
                                        PlayerContentMode.PANORAMIC -> PlayerVisualTab.STANDARD
                                        PlayerContentMode.LYRICS,
                                        PlayerContentMode.PROMO_AD,
                                        PlayerContentMode.QUEUE,
                                        -> PlayerVisualTab.LYRICS
                                    }

                                    Box(modifier = Modifier.fillMaxSize()) {
                                        // Contenido vertical: en Vinilo usa ReferenceVinylPlayerStage full-bleed
                                        Crossfade(
                                            targetState = contentMode,
                                            animationSpec = tween(durationMillis = 220),
                                            label = "PortraitPlayerContentCrossfade",
                                            modifier = Modifier.fillMaxSize(),
                                        ) { mode ->
                                            when (mode) {
                                                PlayerContentMode.VINYL -> {
                                                    ReferenceVinylPlayerStage(
                                                        track = track,
                                                        playbackMeta = playbackMeta,
                                                        progressStateFlow = progressStateFlow,
                                                        volumeStateFlow = volumeStateFlow,
                                                        accentColor = accentColor,
                                                        isFavorite = isFavorite,
                                                        rotationDegreesState = vinylRotationDegrees,
                                                        showLoreNote = showLoreNote,
                                                        hasSingableLyrics = hasSingableLyrics,
                                                        isShortHeight = isShortPortrait,
                                                        onToggleFavorite = onToggleFavorite,
                                                        onPrevious = onPrevious,
                                                        onTogglePlayPause = onTogglePlayPause,
                                                        onNext = onNext,
                                                        onSeekTo = onSeekTo,
                                                        onSetVolume = onSetVolume,
                                                        onOpenLyrics = { selectVisualTab(PlayerVisualTab.LYRICS) },
                                                        onOpenQueue = openQueue,
                                                        onToggleShuffle = onToggleShuffle,
                                                        onCycleRepeatMode = onCycleRepeatMode,
                                                        onOpenPromoAd = if (!hasSingableLyrics) openPromoAd else null,
                                                        errorBanner = playbackMeta.errorMessage?.let { errorMsg ->
                                                            {
                                                                PlayerErrorBanner(
                                                                    message = errorMsg,
                                                                    onDismiss = onDismissError,
                                                                )
                                                            }
                                                        },
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }

                                                PlayerContentMode.PANORAMIC -> {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(
                                                                top = 54.dp,
                                                                bottom = 6.dp,
                                                            ),
                                                    ) {
                                                        VerticalEditorialPlayerBody(
                                                            isVinylMode = false,
                                                            track = track,
                                                            era = era,
                                                            playbackMeta = playbackMeta,
                                                            progressStateFlow = progressStateFlow,
                                                            volumeStateFlow = volumeStateFlow,
                                                            accentColor = accentColor,
                                                            isFavorite = isFavorite,
                                                            rotationDegreesState = vinylRotationDegrees,
                                                            showLoreNote = showLoreNote,
                                                            hasSingableLyrics = hasSingableLyrics,
                                                            isShortHeight = isShortPortrait,
                                                            onToggleFavorite = onToggleFavorite,
                                                            onPrevious = onPrevious,
                                                            onTogglePlayPause = onTogglePlayPause,
                                                            onNext = onNext,
                                                            onSeekTo = onSeekTo,
                                                            onSetVolume = onSetVolume,
                                                            onOpenLyrics = { selectVisualTab(PlayerVisualTab.LYRICS) },
                                                            onOpenQueue = openQueue,
                                                            onToggleShuffle = onToggleShuffle,
                                                            onCycleRepeatMode = onCycleRepeatMode,
                                                            onOpenPromoAd = if (!hasSingableLyrics) openPromoAd else null,
                                                            modifier = Modifier.weight(1f),
                                                        )

                                                        playbackMeta.errorMessage?.let { errorMsg ->
                                                            Box(
                                                                modifier = Modifier.padding(
                                                                    horizontal = 16.dp,
                                                                    vertical = 4.dp,
                                                                ),
                                                            ) {
                                                                PlayerErrorBanner(
                                                                    message = errorMsg,
                                                                    onDismiss = onDismissError,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                PlayerContentMode.LYRICS,
                                                PlayerContentMode.PROMO_AD,
                                                PlayerContentMode.QUEUE,
                                                -> {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(
                                                                start = 18.dp,
                                                                end = 18.dp,
                                                                top = 52.dp,
                                                                bottom = 10.dp,
                                                            ),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .fillMaxWidth(),
                                                        ) {
                                                            when (mode) {
                                                                PlayerContentMode.QUEUE -> {
                                                                    PlayerQueueView(
                                                                        currentTrack = track,
                                                                        queue = playbackMeta.queue,
                                                                        accentColor = accentColor,
                                                                        isPlaying = playbackMeta.isPlaying,
                                                                        onSelectTrack = onSelectQueueTrack,
                                                                        onClose = { contentMode = previousModeBeforeOverlay },
                                                                        headerModifier = Modifier.verticalDismissDragGesture(
                                                                            state = dismissState,
                                                                            enabled = true,
                                                                        ),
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
                                                                        onClose = { contentMode = previousModeBeforeOverlay },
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

                                                                else -> {
                                                                    Crossfade(
                                                                        targetState = showAutoPromoInLyrics,
                                                                        animationSpec = tween(durationMillis = 200),
                                                                        label = "PortraitLyricsOrPromoCrossfade",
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

                                                        playbackMeta.errorMessage?.let { errorMsg ->
                                                            PlayerErrorBanner(
                                                                message = errorMsg,
                                                                onDismiss = onDismissError,
                                                            )
                                                        }

                                                        // Dock inferior unificado en Lyrics / Cola / Promo con la misma cápsula
                                                        PlayerProgressBar(
                                                            trackId = track.id,
                                                            fallbackDurationSec = track.durationSec,
                                                            progressStateFlow = progressStateFlow,
                                                            activeColor = ArixuColors.AccentActive,
                                                            onSeekTo = onSeekTo,
                                                            compact = true,
                                                        )

                                                        PortraitCompactCapsuleDock(
                                                            playbackMeta = playbackMeta,
                                                            isFavorite = isFavorite,
                                                            isQueueOpen = mode == PlayerContentMode.QUEUE,
                                                            onToggleFavorite = onToggleFavorite,
                                                            onToggleShuffle = onToggleShuffle,
                                                            onPrevious = onPrevious,
                                                            onTogglePlayPause = onTogglePlayPause,
                                                            onNext = onNext,
                                                            onToggleQueue = toggleQueue,
                                                            onCycleRepeatMode = onCycleRepeatMode,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Cabecera superior minimalista flotante (respetando safe areas sin tapar barra de estado)
                                        PortraitMinimalTopHeader(
                                            selectedTab = selectedPortraitTab,
                                            showSidewaysToggle = layoutSpec.isSidewaysEligible,
                                            isQueueOpen = contentMode == PlayerContentMode.QUEUE,
                                            onCollapse = onCollapse,
                                            onSelectTab = selectVisualTab,
                                            onToggleQueue = toggleQueue,
                                            onEnableSideways = { manualSidewaysOverride = true },
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .fillMaxWidth()
                                                .then(
                                                    if (isFullBleedPortraitVinyl) {
                                                        Modifier.windowInsetsPadding(
                                                            WindowInsets.safeDrawing.only(
                                                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                                                            ),
                                                        )
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .verticalDismissDragGesture(state = dismissState, enabled = true)
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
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

@Composable
private fun PortraitMinimalTopHeader(
    selectedTab: PlayerVisualTab,
    showSidewaysToggle: Boolean,
    isQueueOpen: Boolean,
    onCollapse: () -> Unit,
    onSelectTab: (PlayerVisualTab) -> Unit,
    onToggleQueue: () -> Unit,
    onEnableSideways: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.30f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.size(36.dp),
        ) {
            IconButton(onClick = onCollapse) {
                Icon(
                    imageVector = ArixuIcons.ChevronDown,
                    contentDescription = "Minimizar reproductor",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        PlayerVisualModeSwitcher(
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
        )

        if (showSidewaysToggle) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.30f),
                border = BorderStroke(0.75.dp, ArixuColors.AccentActive.copy(alpha = 0.55f)),
                modifier = Modifier.size(36.dp),
            ) {
                IconButton(onClick = onEnableSideways) {
                    Icon(
                        imageVector = ArixuIcons.SplitLayout,
                        contentDescription = "Activar vista horizontal Sideways",
                        tint = ArixuColors.AccentActive,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = if (isQueueOpen) {
                    ArixuColors.AccentActive.copy(alpha = 0.24f)
                } else {
                    Color.Black.copy(alpha = 0.30f)
                },
                border = BorderStroke(
                    0.75.dp,
                    if (isQueueOpen) ArixuColors.AccentActive.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.16f),
                ),
                modifier = Modifier.size(36.dp),
            ) {
                IconButton(onClick = onToggleQueue) {
                    Icon(
                        imageVector = ArixuIcons.QueueMusic,
                        contentDescription = if (isQueueOpen) "Cerrar cola" else "Ver cola",
                        tint = if (isQueueOpen) ArixuColors.AccentActive else Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitCompactCapsuleDock(
    playbackMeta: PlaybackMetaState,
    isFavorite: Boolean,
    isQueueOpen: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleQueue: () -> Unit,
    onCycleRepeatMode: () -> Unit,
) {
    val shuffleActive = playbackMeta.shuffleEnabled
    val repeatActive = playbackMeta.repeatMode != RepeatMode.OFF
    val repeatIcon = if (playbackMeta.repeatMode == RepeatMode.ONE) ArixuIcons.RepeatOne else ArixuIcons.Repeat
    val toggleActiveColor = playbackToggleActiveColor()
    val repeatActiveColor = playbackRepeatActiveColor(playbackMeta.repeatMode)

    val shuffleContainer by animateColorAsState(
        targetValue = if (shuffleActive) toggleActiveColor else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockShuffleContainer",
    )
    val shuffleBorder by animateColorAsState(
        targetValue = if (shuffleActive) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockShuffleBorder",
    )
    val shuffleTint by animateColorAsState(
        targetValue = if (shuffleActive) contrastingInkOn(toggleActiveColor) else Color.White.copy(alpha = 0.76f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockShuffleTint",
    )

    val repeatContainer by animateColorAsState(
        targetValue = if (repeatActive) repeatActiveColor else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockRepeatContainer",
    )
    val repeatBorder by animateColorAsState(
        targetValue = if (repeatActive) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockRepeatBorder",
    )
    val repeatTint by animateColorAsState(
        targetValue = if (repeatActive) contrastingInkOn(repeatActiveColor) else Color.White.copy(alpha = 0.76f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockRepeatTint",
    )

    val queueContainer by animateColorAsState(
        targetValue = if (isQueueOpen) toggleActiveColor else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockQueueContainer",
    )
    val queueBorder by animateColorAsState(
        targetValue = if (isQueueOpen) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockQueueBorder",
    )
    val queueTint by animateColorAsState(
        targetValue = if (isQueueOpen) contrastingInkOn(toggleActiveColor) else Color.White.copy(alpha = 0.76f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "DockQueueTint",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = if (isFavorite) toggleActiveColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                border = BorderStroke(
                    1.dp,
                    if (isFavorite) toggleActiveColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                ),
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleFavorite),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ArixuFavoriteIcon(
                        isFavorite = isFavorite,
                        size = 21.dp,
                        activeAccentColor = toggleActiveColor,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = shuffleContainer,
                border = BorderStroke(1.dp, shuffleBorder),
                modifier = Modifier.size(34.dp),
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = ArixuIcons.Shuffle,
                        contentDescription = shuffleContentDescription(shuffleActive),
                        tint = shuffleTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        PlaybackCapsuleControls(
            playbackMeta = playbackMeta,
            onPrevious = onPrevious,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            compact = true,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = repeatContainer,
                border = BorderStroke(1.dp, repeatBorder),
                modifier = Modifier.size(34.dp),
            ) {
                IconButton(onClick = onCycleRepeatMode) {
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = repeatModeContentDescription(playbackMeta.repeatMode),
                        tint = repeatTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = queueContainer,
                border = BorderStroke(1.dp, queueBorder),
                modifier = Modifier.size(34.dp),
            ) {
                IconButton(onClick = onToggleQueue) {
                    Icon(
                        imageVector = ArixuIcons.QueueMusic,
                        contentDescription = "Cola de reproducción",
                        tint = queueTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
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
