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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
 * Disco de vinilo editorial con proporción invertida (80% portada protagonista, 20% aro negro fino
 * con surcos sutiles), eje metálico discreto y brillo anisotrópico fijo en espacio de pantalla.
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
    modifier: Modifier = Modifier,
) {
    val activeAccent = ArixuColors.AccentActive
    val shouldSpin = VinylRotationMath.shouldSpin(isPlaying = isPlaying, isBuffering = isBuffering)
    val labelSize = discSize * VinylRotationMath.COVER_TO_DISC_RATIO
    val spindleOuterSize = (discSize * 0.068f).coerceIn(12.dp, 20.dp)
    val spindleInnerSize = (spindleOuterSize * 0.44f).coerceAtLeast(5.dp)

    Box(
        modifier = modifier
            .size(discSize)
            .shadow(elevation = 20.dp, shape = CircleShape, clip = false),
        contentAlignment = Alignment.Center,
    ) {
        // Capa giratoria (aro fino con micro-surcos + gran portada circular) animada solo en graphicsLayer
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
                isSpinning = shouldSpin,
                modifier = Modifier.fillMaxSize(),
            )

            // Filete oscuro fino de transición + portada circular protagonista (80% del diámetro)
            Box(
                modifier = Modifier
                    .size(labelSize + 4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF090A0E))
                    .border(0.85.dp, activeAccent.copy(alpha = 0.34f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CoverArtwork(
                    title = title,
                    coverUrl = coverUrl,
                    accentColor = accentColor,
                    size = labelSize,
                    cornerRadius = labelSize / 2,
                    isPlayingIndicator = false,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                )
            }

            // Orificio y eje metálico central discreto (no tapa el detalle de la portada)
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

        // Brillo radial/anisotrópico fijo en el espacio + bisel fino exterior
        VinylFixedSheenOverlay(
            accentColor = activeAccent,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Escenario de **vinilo editorial de gran formato anclado arriba a la izquierda** (empezando bajo
 * el selector superior y las *safe areas*):
 * - Ocupa la mayor parte del ancho de pantalla con recorte/sangrado limpio en los bordes izquierdo y superior.
 * - Se alinea al borde inferior de su zona (`Alignment.BottomStart` con 4 dp de respiro) para eliminar
 *   huecos muertos y abrazar de forma natural la curva de progreso en cualquier altura de pantalla.
 */
@Composable
fun GiantBleedVinylHero(
    title: String,
    coverUrl: String,
    accentColor: Color,
    isPlaying: Boolean,
    isBuffering: Boolean,
    rotationDegreesState: State<Float>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
        contentAlignment = Alignment.BottomStart,
    ) {
        val discSize = minOf(maxWidth * 1.18f, maxHeight * 1.12f, 492.dp).coerceAtLeast(260.dp)
        // Desplazado hacia el borde izquierdo (16%) y sangrado automáticamente hacia arriba si supera maxHeight
        val leftBleed = discSize * 0.16f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 4.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            // Halo cromático suave detrás del disco grande superior izquierdo
            Box(
                modifier = Modifier
                    .size(discSize * 0.96f)
                    .offset(x = -leftBleed)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isPlaying) 0.25f else 0.14f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

            VinylDiscPlatter(
                title = title,
                coverUrl = coverUrl,
                accentColor = accentColor,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                rotationDegreesState = rotationDegreesState,
                discSize = discSize,
                modifier = Modifier.offset(x = -leftBleed),
            )
        }
    }
}

@Composable
private fun VinylGroovesCanvas(
    accentColor: Color,
    themeAccent: Color,
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // Aro exterior negro mate de vinilo fino rodeando la portada del 80%
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0E0F14),
                    0.80f to Color(0xFF0A0B0F),
                    0.91f to Color(0xFF14151D),
                    0.97f to Color(0xFF0D0E14),
                    1.0f to Color(0xFF07080B),
                ),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )

        // Micro-surcos delicados concentrados exclusivamente en el aro exterior (82%..97.5% del radio)
        val grooveCount = 10
        val minFrac = 0.82f
        val maxFrac = 0.975f
        for (i in 0 until grooveCount) {
            val t = i.toFloat() / (grooveCount - 1).toFloat()
            val grooveRadius = radius * (minFrac + (maxFrac - minFrac) * t)
            val isTrackSeparator = i == 4
            val strokeColor = when {
                isTrackSeparator -> Color.Black.copy(alpha = 0.45f)
                i % 2 == 0 -> Color.White.copy(alpha = 0.075f)
                else -> Color.White.copy(alpha = 0.036f)
            }
            drawCircle(
                color = strokeColor,
                radius = grooveRadius,
                center = center,
                style = Stroke(width = if (isTrackSeparator) 1.1.dp.toPx() else 0.55.dp.toPx()),
            )
        }

        // Discreto punto índice en el aro exterior para apreciar el giro con sutileza
        drawCircle(
            color = accentColor.copy(alpha = if (isSpinning) 0.28f else 0.16f),
            radius = 1.5.dp.toPx(),
            center = Offset(center.x + radius * 0.905f, center.y),
        )

        // Filete sutil bordeando la etiqueta circular
        drawCircle(
            color = themeAccent.copy(alpha = 0.18f),
            radius = radius * 0.812f,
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
    val actionsRailHeight = if (isShortHeight) 128.dp else 148.dp
    val volumeSliderHeight = if (isShortHeight) 148.dp else 178.dp

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Escenario visual protagonista (Vinilo sangrado + progreso curvo, o Portada enmarcada + barra fina)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            if (isVinylMode) {
                GiantBleedVinylHero(
                    title = track.title,
                    coverUrl = track.coverUrl,
                    accentColor = accentColor,
                    isPlaying = playbackMeta.isPlaying,
                    isBuffering = playbackMeta.isBuffering,
                    rotationDegreesState = rotationDegreesState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(2.dp))

                CurvedVinylProgressBar(
                    trackId = track.id,
                    fallbackDurationSec = track.durationSec,
                    progressStateFlow = progressStateFlow,
                    activeColor = ArixuColors.AccentActive,
                    onSeekTo = onSeekTo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                )
            } else {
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

        // 3. Zona inferior de 3 bloques equilibrados:
        //    [Columna acciones (IZQUIERDA)]  —  [Cápsula Anterior·Play·Siguiente (CENTRO)]  —  [Volumen vertical alto (DERECHA)]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = if (isShortHeight) 2.dp else 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryActionsRail(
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

            VerticalVolumeSlider(
                volumeStateFlow = volumeStateFlow,
                onSetVolume = onSetVolume,
                height = volumeSliderHeight,
            )
        }
    }
}
