package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.PlaybackMetaState
import com.imarixu.arixumusic.domain.model.PlaybackProgressState
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuFavoriteIcon
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/**
 * Pestañas del selector visual minimalista (`Portada` · `Vinilo` · `Letras`) compartido
 * entre el modo vertical y el modo horizontal / Sideways.
 */
enum class PlayerVisualTab(val label: String) {
    STANDARD("Portada"),
    VINYL("Vinilo"),
    LYRICS("Letras"),
}

/**
 * Matemáticas puras y deterministas del giro del vinilo:
 * - Gira únicamente cuando `isPlaying && !isBuffering`.
 * - Cadencia sobria y elegante (`22°/s`, ~16,4 s por vuelta).
 * - Clamping por fotograma (`0.05 s`) para evitar saltos tras cambios de foco o pausas del sistema.
 */
object VinylRotationMath {
    const val DEFAULT_DEGREES_PER_SECOND: Float = 22f
    const val MAX_FRAME_DELTA_SECONDS: Float = 0.05f
    const val TONEARM_PARKED_DEGREES: Float = 0f
    const val TONEARM_PLAYING_DEGREES: Float = 18.5f
    /** Proporción editorial del disco: 80% portada protagonista y 20% aro negro fino con surcos. */
    const val COVER_TO_DISC_RATIO: Float = 0.80f

    fun shouldSpin(isPlaying: Boolean, isBuffering: Boolean): Boolean =
        isPlaying && !isBuffering

    fun advanceAngle(
        currentDegrees: Float,
        deltaNanos: Long,
        degreesPerSecond: Float = DEFAULT_DEGREES_PER_SECOND,
    ): Float {
        if (deltaNanos <= 0L || degreesPerSecond <= 0f) {
            return normalizeDegrees(currentDegrees)
        }
        val deltaSeconds = (deltaNanos / 1_000_000_000f).coerceIn(0f, MAX_FRAME_DELTA_SECONDS)
        return normalizeDegrees(currentDegrees + deltaSeconds * degreesPerSecond)
    }

    fun targetTonearmDegrees(isPlaying: Boolean, isBuffering: Boolean): Float =
        if (shouldSpin(isPlaying = isPlaying, isBuffering = isBuffering)) {
            TONEARM_PLAYING_DEGREES
        } else {
            TONEARM_PARKED_DEGREES
        }

    fun normalizeDegrees(degrees: Float): Float {
        val mod = degrees % 360f
        return if (mod < 0f) mod + 360f else mod
    }
}

/**
 * Mantiene el ángulo de giro del vinilo (`0f..360f`) en un `State<Float>` leído únicamente en
 * `graphicsLayer` (0 recomposiciones por fotograma). Al pausar, congela al instante en el ángulo
 * exacto y reanuda suavemente desde ese mismo punto sin cortes ni reinicios.
 */
@Composable
fun rememberVinylSpinAngle(
    isPlaying: Boolean,
    isBuffering: Boolean,
): State<Float> {
    val shouldSpin = VinylRotationMath.shouldSpin(isPlaying = isPlaying, isBuffering = isBuffering)
    val angleState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(shouldSpin) {
        if (!shouldSpin) return@LaunchedEffect
        var previousFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (previousFrameNanos != 0L) {
                    angleState.floatValue = VinylRotationMath.advanceAngle(
                        currentDegrees = angleState.floatValue,
                        deltaNanos = frameNanos - previousFrameNanos,
                    )
                }
                previousFrameNanos = frameNanos
            }
        }
    }

    return angleState
}

/**
 * Selector minimalista y de bajo perfil (`Portada` · `Vinilo` · `Letras`):
 * pastilla translúcida ligera con subrayado de acento sutil en la opción activa para no competir
 * con el vinilo sangrado ni sobrecargar la cabecera.
 */
@Composable
fun PlayerVisualModeSwitcher(
    selectedTab: PlayerVisualTab,
    onSelectTab: (PlayerVisualTab) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(999.dp)
    Surface(
        modifier = modifier,
        shape = pillShape,
        color = Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerVisualTab.entries.forEach { tab ->
                val active = tab == selectedTab
                val bgColor by animateColorAsState(
                    targetValue = if (active) Color.White.copy(alpha = 0.15f) else Color.Transparent,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "MinimalTabBg_${tab.name}",
                )
                val textColor by animateColorAsState(
                    targetValue = if (active) Color.White else Color.White.copy(alpha = 0.62f),
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "MinimalTabInk_${tab.name}",
                )
                val indicatorColor by animateColorAsState(
                    targetValue = if (active) ArixuColors.AccentActive else Color.Transparent,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "MinimalTabIndicator_${tab.name}",
                )

                Column(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(bgColor)
                        .selectable(
                            selected = active,
                            role = Role.Tab,
                            onClick = { onSelectTab(tab) },
                        )
                        .padding(
                            horizontal = if (compact) 8.dp else 11.dp,
                            vertical = if (compact) 4.dp else 5.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = if (compact) 9.5.sp else 10.5.sp,
                            letterSpacing = 0.3.sp,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .width(if (compact) 12.dp else 14.dp)
                            .height(1.75.dp)
                            .clip(CircleShape)
                            .background(indicatorColor),
                    )
                }
            }
        }
    }
}

/**
 * Disco de vinilo editorial con proporción protagonista de portada (`coverRatio`, 80%–85%)
 * rodeada de un aro negro mate con micro-surcos concéntricos, eje central opcional y brillo fijo.
 */
@Composable
fun VinylDiscPlatter(
    title: String,
    coverUrl: String,
    accentColor: Color,
    isPlaying: Boolean,
    isBuffering: Boolean,
    rotationDegreesState: State<Float>,
    discSize: Dp,
    coverRatio: Float = VinylRotationMath.COVER_TO_DISC_RATIO,
    showSpindle: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val activeAccent = ArixuColors.AccentActive
    val shouldSpin = VinylRotationMath.shouldSpin(isPlaying = isPlaying, isBuffering = isBuffering)
    val safeCoverRatio = coverRatio.coerceIn(0.45f, 0.90f)
    val labelSize = discSize * safeCoverRatio
    val spindleOuterSize = (discSize * 0.068f).coerceIn(12.dp, 20.dp)
    val spindleInnerSize = (spindleOuterSize * 0.44f).coerceAtLeast(5.dp)

    Box(
        modifier = modifier
            .requiredSize(discSize)
            .shadow(elevation = 24.dp, shape = CircleShape, clip = false),
        contentAlignment = Alignment.Center,
    ) {
        // Capa giratoria (aro negro con surcos + gran portada circular) animada solo en graphicsLayer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotationDegreesState.value
                },
            contentAlignment = Alignment.Center,
        ) {
            VinylGroovesCanvas(
                accentColor = accentColor,
                themeAccent = activeAccent,
                coverRatio = safeCoverRatio,
                isSpinning = shouldSpin,
                modifier = Modifier.fillMaxSize(),
            )

            // Portada circular protagonista (80%–85% del diámetro) con filete sutil de transición
            Box(
                modifier = Modifier
                    .requiredSize(labelSize + 3.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF06070A)),
                contentAlignment = Alignment.Center,
            ) {
                CoverArtwork(
                    title = title,
                    coverUrl = coverUrl,
                    accentColor = accentColor,
                    size = labelSize,
                    cornerRadius = labelSize / 2,
                    isPlayingIndicator = false,
                    modifier = Modifier.clip(CircleShape),
                )
            }

            if (showSpindle) {
                Box(
                    modifier = Modifier
                        .size(spindleOuterSize)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1C24))
                        .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(spindleInnerSize)
                            .clip(CircleShape)
                            .background(Color(0xFF07080B)),
                    )
                }
            }
        }

        // Brillo radial/anisotrópico fijo en el espacio + bisel fino exterior
        VinylFixedSheenOverlay(
            accentColor = activeAccent,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Vista vertical **Vinilo** fiel al diseño de referencia:
 * - **Vinilo gigante en cuadrante superior izquierdo (sangrado full-bleed):** portada enorme (85 %)
 *   rodeada por un aro negro mate con micro-surcos sutiles, girando solo cuando `isPlaying == true`.
 * - **Arco de progreso diagonal concéntrico:** abraza el borde exacto del vinilo de abajo-izquierda
 *   a centro-derecha con punto blanco nítido y tiempos alineados bajo ambos extremos.
 * - **Zona inferior elevada y equilibrada (anclada al arco, sin hueco central):**
 *   - Izquierda: 4 iconos flotantes minimalistas (`Letras`, `Cola`, `Aleatorio`, `Repetir`).
 *   - Centro: Artista arriba, Título en negrita debajo, chips aireados `Me gusta` y `Lore` y
 *     cápsula oscura semitransparente con botón cuadrado redondeado (*squircle*) en color de acento.
 *   - Derecha: barra vertical delgada de volumen (`+` / barra luminosa / `-`) sincronizada con la plataforma.
 */
@Composable
fun ReferenceVinylPlayerStage(
    track: Track,
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    volumeStateFlow: StateFlow<Float>,
    accentColor: Color,
    isFavorite: Boolean,
    rotationDegreesState: State<Float>,
    showLoreNote: Boolean,
    hasSingableLyrics: Boolean,
    isShortHeight: Boolean,
    onToggleFavorite: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetVolume: (Float) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onOpenPromoAd: (() -> Unit)?,
    errorBanner: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lyricistsText = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    var showInlineLore by remember(track.id) { mutableStateOf(false) }
    val hasLore = showLoreNote && !track.loreNote.isNullOrBlank()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val bottomInsetPx = WindowInsets.safeDrawing.getBottom(density).toFloat()
        val arcOffsetPx = with(density) { (if (isShortHeight) 22.dp else 28.dp).toPx() }
        val minLowerZonePx = with(density) { (if (isShortHeight) 268.dp else 318.dp).toPx() }

        val geometry = remember(widthPx, heightPx, arcOffsetPx, minLowerZonePx) {
            CurvedProgressMath.resolveConcentricVinylGeometry(
                widthPx = widthPx,
                heightPx = heightPx,
                arcOffsetPx = arcOffsetPx,
                minLowerZoneHeightPx = minLowerZonePx,
            )
        }

        val discDiameterPx = (geometry.vinylRadiusPx * 2f).roundToInt().coerceAtLeast(1)
        val discDiameterDp = with(density) { discDiameterPx.toDp() }
        val discLeftPx = (geometry.center.x - geometry.vinylRadiusPx).roundToInt()
        val discTopPx = (geometry.center.y - geometry.vinylRadiusPx).roundToInt()

        val lowerDeckEstimatedHeightPx = with(density) { (if (isShortHeight) 196.dp else 224.dp).toPx() }
        val gapBelowArcCenterPx = with(density) { (if (isShortHeight) 62.dp else 88.dp).toPx() }
        val minGapBelowArcStartPx = with(density) { (if (isShortHeight) 14.dp else 24.dp).toPx() }
        val bottomMarginPx = with(density) { (if (isShortHeight) 16.dp else 24.dp).toPx() }
        val lowerDeckTopPx = CurvedProgressMath.resolveLowerDeckTopY(
            geometry = geometry,
            containerHeightPx = heightPx,
            bottomInsetPx = bottomInsetPx,
            lowerDeckHeightPx = lowerDeckEstimatedHeightPx,
            gapBelowArcCenterPx = gapBelowArcCenterPx,
            bottomMarginPx = bottomMarginPx,
            minGapBelowArcStartPx = minGapBelowArcStartPx,
            lowerSlackBias = 0.25f,
        )

        val leftColumnHeight = if (isShortHeight) 172.dp else 196.dp
        val volumeBarHeight = if (isShortHeight) 186.dp else 224.dp
        val startPt = geometry.pointOnProgressArc(0f)
        val endPt = geometry.pointOnProgressArc(1f)
        val leftHeightPx = with(density) { leftColumnHeight.toPx() }
        val rightHeightPx = with(density) { volumeBarHeight.toPx() }
        val leftMaxTopPx = (heightPx - bottomInsetPx - leftHeightPx - bottomMarginPx).coerceAtLeast(0f)
        val rightMaxTopPx = (heightPx - bottomInsetPx - rightHeightPx - bottomMarginPx).coerceAtLeast(0f)
        val leftTopPx = maxOf(
            lowerDeckTopPx + with(density) { 12.dp.toPx() },
            startPt.y + with(density) { 30.dp.toPx() },
        ).coerceAtMost(leftMaxTopPx)
        val rightMinTopPx = (endPt.y + with(density) { 42.dp.toPx() }).coerceAtMost(rightMaxTopPx)
        val rightTopPx = (lowerDeckTopPx - with(density) { 10.dp.toPx() })
            .coerceIn(rightMinTopPx, rightMaxTopPx)

        val lowerDeckTopDp = with(density) { lowerDeckTopPx.toDp() }
        val leftTopDp = with(density) { leftTopPx.toDp() }
        val rightTopDp = with(density) { rightTopPx.toDp() }
        val bottomSafePadDp = with(density) { (bottomInsetPx + bottomMarginPx).toDp() }

        // 1. Vinilo gigante colocado en coordenadas exactas (sin auto-centrado de requiredSize)
        // para que comparta exactamente el mismo centro que el arco curvo de progreso
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            VinylDiscPlatter(
                title = track.title,
                coverUrl = track.coverUrl,
                accentColor = accentColor,
                isPlaying = playbackMeta.isPlaying,
                isBuffering = playbackMeta.isBuffering,
                rotationDegreesState = rotationDegreesState,
                discSize = discDiameterDp,
                coverRatio = CurvedProgressMath.COVER_TO_VINYL_RADIUS_RATIO,
                showSpindle = false,
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(
                        Constraints.fixed(discDiameterPx, discDiameterPx),
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(x = discLeftPx, y = discTopPx)
                    }
                },
            )
        }

        // 2. Línea curva de progreso concéntrica con el borde del vinilo + tiempos alineados
        ConcentricVinylProgressOverlay(
            trackId = track.id,
            fallbackDurationSec = track.durationSec,
            geometry = geometry,
            progressStateFlow = progressStateFlow,
            activeColor = ArixuColors.AccentActive,
            onSeekTo = onSeekTo,
            modifier = Modifier.fillMaxSize(),
        )

        // 3. Zona inferior elevada y anclada respecto al arco de progreso (sin hueco central muerto)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                ),
        ) {
            // Izquierda: 4 iconos flotantes minimalistas sin caja, claros bajo el tiempo izquierdo
            FloatingSideActionsColumn(
                isLyricsActive = false,
                shuffleEnabled = playbackMeta.shuffleEnabled,
                repeatMode = playbackMeta.repeatMode,
                onToggleLyrics = onOpenLyrics,
                onOpenQueue = onOpenQueue,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeatMode = onCycleRepeatMode,
                height = leftColumnHeight,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 14.dp, top = leftTopDp),
            )

            // Derecha: barra vertical delgada y alta de volumen (+ / barra blanca / -)
            MinimalVerticalVolumeBar(
                volumeStateFlow = volumeStateFlow,
                onSetVolume = onSetVolume,
                height = volumeBarHeight,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 14.dp, top = rightTopDp),
            )

            // Centro: Artista -> Título -> Chips Favorito / Lore -> Cápsula con Play squircle
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(
                        start = 58.dp,
                        end = 58.dp,
                        top = lowerDeckTopDp,
                        bottom = bottomSafePadDp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isShortHeight) 11.dp else 15.dp),
            ) {
                // Artista arriba, Título en negrita debajo con presencia editorial mejorada
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = lyricistsText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (isShortHeight) 12.sp else 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.2.sp,
                        ),
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = if (isShortHeight) 20.sp else 23.5.sp,
                            lineHeight = if (isShortHeight) 24.sp else 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                // Chips aireados y táctiles (Me gusta / Favorito + Lore o Comunidad) sin apretarse
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                                onClick = onToggleFavorite,
                            ),
                        shape = RoundedCornerShape(999.dp),
                        color = if (isFavorite) {
                            ArixuColors.AccentActive.copy(alpha = 0.24f)
                        } else {
                            Color.Black.copy(alpha = 0.30f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isFavorite) {
                                ArixuColors.AccentActive.copy(alpha = 0.65f)
                            } else {
                                Color.White.copy(alpha = 0.16f)
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            ArixuFavoriteIcon(
                                isFavorite = isFavorite,
                                size = 20.dp,
                                activeAccentColor = ArixuColors.AccentActive,
                            )
                            Text(
                                text = if (isFavorite) "Favorito" else "Me gusta",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                            )
                        }
                    }

                    if (hasLore || (!hasSingableLyrics && onOpenPromoAd != null)) {
                        val isSecondaryActive = hasLore && showInlineLore
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = if (hasLore) "Ver lore del temazo" else "Ver anuncios comunidad",
                                ) {
                                    if (hasLore) {
                                        showInlineLore = !showInlineLore
                                    } else {
                                        onOpenPromoAd?.invoke()
                                    }
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSecondaryActive) {
                                accentColor.copy(alpha = 0.26f)
                            } else {
                                Color.Black.copy(alpha = 0.30f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSecondaryActive) {
                                    accentColor.copy(alpha = 0.68f)
                                } else {
                                    Color.White.copy(alpha = 0.16f)
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = ArixuIcons.Sparkles,
                                    contentDescription = if (hasLore) "Lore" else "Comunidad",
                                    tint = if (isSecondaryActive) ArixuColors.AccentActive else accentColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (hasLore) "Lore" else "Comunidad",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showInlineLore && hasLore,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(140)),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showInlineLore = false },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.50f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                    ) {
                        Text(
                            text = "«${track.loreNote.orEmpty()}»",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                if (errorBanner != null) {
                    errorBanner()
                }

                // Cápsula oscura de reproducción con botón squircle protagonista
                PlaybackCapsuleControls(
                    playbackMeta = playbackMeta,
                    onPrevious = onPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    compact = isShortHeight,
                )
            }
        }
    }
}

@Composable
private fun VinylGroovesCanvas(
    accentColor: Color,
    themeAccent: Color,
    coverRatio: Float,
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // Aro exterior negro profundo mate con ligerísima variación tonal
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A0B0E),
                    coverRatio to Color(0xFF06070A),
                    (coverRatio + (1f - coverRatio) * 0.45f) to Color(0xFF0E1015),
                    0.985f to Color(0xFF08090D),
                    1.0f to Color(0xFF040507),
                ),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )

        // Micro-surcos concéntricos discretos exclusivamente dentro del aro negro exterior
        val grooveCount = 12
        val minFrac = (coverRatio + 0.015f).coerceAtMost(0.95f)
        val maxFrac = 0.98f
        for (i in 0 until grooveCount) {
            val t = i.toFloat() / (grooveCount - 1).toFloat()
            val grooveRadius = radius * (minFrac + (maxFrac - minFrac) * t)
            val isTrackSeparator = i == 5
            val strokeColor = when {
                isTrackSeparator -> Color.Black.copy(alpha = 0.52f)
                i % 2 == 0 -> Color.White.copy(alpha = 0.055f)
                else -> Color.White.copy(alpha = 0.025f)
            }
            drawCircle(
                color = strokeColor,
                radius = grooveRadius,
                center = center,
                style = Stroke(width = if (isTrackSeparator) 1.2.dp.toPx() else 0.55.dp.toPx()),
            )
        }

        // Discreto punto índice en el aro para percibir suavemente la rotación
        val markerFrac = minFrac + (maxFrac - minFrac) * 0.55f
        drawCircle(
            color = accentColor.copy(alpha = if (isSpinning) 0.24f else 0.12f),
            radius = 1.6.dp.toPx(),
            center = Offset(center.x + radius * markerFrac, center.y),
        )

        drawCircle(
            color = themeAccent.copy(alpha = 0.12f),
            radius = radius * (coverRatio + 0.008f),
            center = center,
            style = Stroke(width = 0.75.dp.toPx()),
        )
    }
}

@Composable
private fun VinylFixedSheenOverlay(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        drawCircle(
            brush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.07f to Color.White.copy(alpha = 0.11f),
                    0.12f to accentColor.copy(alpha = 0.07f),
                    0.19f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.57f to Color.White.copy(alpha = 0.09f),
                    0.62f to accentColor.copy(alpha = 0.05f),
                    0.69f to Color.Transparent,
                    1.00f to Color.Transparent,
                ),
                center = center,
            ),
            radius = radius * 0.97f,
            center = center,
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = radius - 0.75.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

/**
 * Vista vertical editorial unificada para los modos **`Vinilo`** y **`Portada`**:
 * - Zona superior: vinilo gigante sangrado + barra de progreso curva (en `Vinilo`) o portada enmarcada
 *   de gran formato + barra fina integrada (en `Portada`).
 * - Zona media: título centrado, artista/comunidad, contexto de Era y fila limpia de acciones secundarias
 *   (favorito Arixu, nota de lore expandible o acceso rápido a comunidad).
 * - Zona inferior de 3 columnas inspirada en la referencia:
 *   - Izquierda: **Slider de volumen vertical** (`+` / `-`) sincronizado con el volumen real.
 *   - Centro: **Cápsula semitransparente** de controles principales (`Anterior · Play/Pausa · Siguiente`).
 *   - Derecha: **Columna lateral compacta** (`Letras · Cola · Aleatorio · Repetir`).
 */
@Composable
fun VerticalEditorialPlayerBody(
    isVinylMode: Boolean,
    track: Track,
    era: Era?,
    playbackMeta: PlaybackMetaState,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    volumeStateFlow: StateFlow<Float>,
    accentColor: Color,
    isFavorite: Boolean,
    rotationDegreesState: State<Float>,
    showLoreNote: Boolean,
    hasSingableLyrics: Boolean,
    isShortHeight: Boolean,
    onToggleFavorite: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetVolume: (Float) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onOpenPromoAd: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val lyricistsText = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val contextLabel = remember(era?.name, track.credits.featuredIn, track.style) {
        listOfNotNull(
            era?.name?.takeIf { it.isNotBlank() },
            track.credits.featuredIn?.takeIf { it.isNotBlank() } ?: track.style.takeIf { it.isNotBlank() },
        ).distinct().joinToString(" · ")
    }
    var showInlineLore by remember(track.id) { mutableStateOf(false) }
    val hasLore = showLoreNote && !track.loreNote.isNullOrBlank()
    val actionsRailHeight = if (isShortHeight) 144.dp else 168.dp
    val volumeSliderHeight = if (isShortHeight) 160.dp else 192.dp

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Escenario visual de portada enmarcada + barra de progreso fina integrada
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val coverSize = minOf(maxWidth * 0.84f, maxHeight * 0.88f, 320.dp).coerceAtLeast(164.dp)
                val coverRadius = 22.dp
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(coverSize + 48.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.28f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    CoverArtwork(
                        title = track.title,
                        coverUrl = track.coverUrl,
                        accentColor = accentColor,
                        size = coverSize,
                        cornerRadius = coverRadius,
                        isPlayingIndicator = playbackMeta.isPlaying,
                        modifier = Modifier
                            .shadow(elevation = 20.dp, shape = RoundedCornerShape(coverRadius))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(coverRadius),
                            ),
                    )
                }
            }

            PlayerProgressBar(
                trackId = track.id,
                fallbackDurationSec = track.durationSec,
                progressStateFlow = progressStateFlow,
                activeColor = ArixuColors.AccentActive,
                onSeekTo = onSeekTo,
                compact = isShortHeight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
            )
        }

        Spacer(modifier = Modifier.height(if (isShortHeight) 8.dp else 12.dp))

        // 2. Identidad del temazo (centrada y aireada) + chips Me gusta / Lore refinados
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (contextLabel.isNotBlank()) {
                Text(
                    text = contextLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.AccentActive.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (isShortHeight) 19.sp else 22.sp,
                    lineHeight = if (isShortHeight) 24.sp else 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Text(
                text = lyricistsText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            // Chips Me gusta y Lore equilibrados (padding cómodo, aire entre sí y contraste claro)
            Row(
                modifier = Modifier.padding(top = if (isShortHeight) 8.dp else 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button, onClick = onToggleFavorite),
                    shape = RoundedCornerShape(999.dp),
                    color = if (isFavorite) {
                        ArixuColors.AccentActive.copy(alpha = 0.22f)
                    } else {
                        Color.White.copy(alpha = 0.10f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isFavorite) ArixuColors.AccentActive.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.18f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ArixuFavoriteIcon(
                            isFavorite = isFavorite,
                            size = 18.dp,
                            activeAccentColor = ArixuColors.AccentActive,
                        )
                        Text(
                            text = if (isFavorite) "Favorito" else "Me gusta",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White.copy(alpha = 0.94f),
                        )
                    }
                }

                if (hasLore) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { showInlineLore = !showInlineLore },
                        shape = RoundedCornerShape(999.dp),
                        color = if (showInlineLore) {
                            accentColor.copy(alpha = 0.24f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (showInlineLore) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Sparkles,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Lore",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                } else if (!hasSingableLyrics && onOpenPromoAd != null) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = onOpenPromoAd),
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Sparkles,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Comunidad",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showInlineLore && hasLore,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showInlineLore = false },
                    shape = RoundedCornerShape(12.dp),
                    color = ArixuColors.Surface.copy(alpha = 0.70f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                ) {
                    Text(
                        text = "«${track.loreNote.orEmpty()}»",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isShortHeight) 8.dp else 14.dp))

        // 3. Zona inferior de 3 bloques coherente con el estilo minimalista flotante:
        //    [Iconos flotantes (IZQUIERDA)]  —  [Cápsula squircle (CENTRO)]  —  [Barra vertical de volumen (DERECHA)]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = if (isShortHeight) 2.dp else 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FloatingSideActionsColumn(
                isLyricsActive = false,
                shuffleEnabled = playbackMeta.shuffleEnabled,
                repeatMode = playbackMeta.repeatMode,
                onToggleLyrics = onOpenLyrics,
                onOpenQueue = onOpenQueue,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeatMode = onCycleRepeatMode,
                height = actionsRailHeight,
            )

            PlaybackCapsuleControls(
                playbackMeta = playbackMeta,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                compact = isShortHeight,
            )

            MinimalVerticalVolumeBar(
                volumeStateFlow = volumeStateFlow,
                onSetVolume = onSetVolume,
                height = volumeSliderHeight,
            )
        }
    }
}
