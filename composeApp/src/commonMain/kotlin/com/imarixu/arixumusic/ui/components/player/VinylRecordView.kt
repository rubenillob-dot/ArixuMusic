package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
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
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.isActive

/**
 * Opciones rápidas del selector visual de `NowPlayingScreen` en vertical:
 * - [STANDARD]: portada panorámica editorial.
 * - [VINYL]: tocadiscos minimalista con vinilo giratorio.
 * - [LYRICS]: vista de letras sincronizadas (o lore/anuncio si no hay letra).
 */
enum class PlayerVisualTab(val label: String) {
    STANDARD("Portada"),
    VINYL("Vinilo"),
    LYRICS("Letras"),
}

/**
 * Lógica pura y determinista del giro del disco de vinilo:
 * - Gira únicamente cuando `isPlaying && !isBuffering`.
 * - Mantiene una cadencia sobria (`22°/s`, ~16,4 s por vuelta) evitando efecto mareante o de juguete.
 * - Limita cada salto de fotograma (`MAX_FRAME_DELTA_SECONDS`) para evitar saltos bruscos tras pausas del sistema.
 */
object VinylRotationMath {
    const val DEFAULT_DEGREES_PER_SECOND: Float = 22f
    const val MAX_FRAME_DELTA_SECONDS: Float = 0.05f
    const val TONEARM_PARKED_DEGREES: Float = 0f
    const val TONEARM_PLAYING_DEGREES: Float = 18.5f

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
 * Mantiene el ángulo de giro del vinilo (`0f..360f`) en un `State<Float>` leído exclusivamente en fase
 * `graphicsLayer` (sin recomposiciones por fotograma). Al pausar, congela la rotación al instante en el
 * ángulo exacto sin saltar a `0°` y reanuda suavemente desde ese mismo punto.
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
 * Disco de vinilo editorial y sobrio con:
 * - Cuerpo mate oscuro con micro-surcos concéntricos sutiles y cortes de pista realistas.
 * - Etiqueta central circular con la portada del temazo y orificio/eje metálico de precisión.
 * - Brillo radial anisotrópico fijo en el espacio (el disco y la portada giran debajo del reflejo).
 * - Brazo/aguja minimalista opcional posicionado en la esquina superior derecha sin tapar la portada ni textos.
 */
@Composable
fun VinylTurntableArtwork(
    title: String,
    coverUrl: String,
    accentColor: Color,
    isPlaying: Boolean,
    isBuffering: Boolean,
    rotationDegreesState: State<Float>,
    discSize: Dp,
    showTonearm: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val activeAccent = ArixuColors.AccentActive
    val shouldSpin = VinylRotationMath.shouldSpin(isPlaying = isPlaying, isBuffering = isBuffering)
    val tonearmAngle by animateFloatAsState(
        targetValue = VinylRotationMath.targetTonearmDegrees(isPlaying = isPlaying, isBuffering = isBuffering),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "VinylTonearmAngle",
    )
    val labelSize = discSize * 0.44f
    val spindleOuterSize = (discSize * 0.088f).coerceIn(12.dp, 22.dp)
    val spindleInnerSize = (spindleOuterSize * 0.44f).coerceAtLeast(5.dp)
    val stageWidth = if (showTonearm) discSize + (discSize * 0.14f).coerceIn(18.dp, 36.dp) else discSize

    Box(
        modifier = modifier
            .size(width = stageWidth, height = discSize),
        contentAlignment = Alignment.Center,
    ) {
        // Halo ambiental muy controlado tintado con el color de la Era y el acento del tema activo
        Box(
            modifier = Modifier
                .size(discSize + 36.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (shouldSpin) 0.22f else 0.12f),
                            activeAccent.copy(alpha = if (shouldSpin) 0.08f else 0.04f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        // Disco de vinilo centrado (desplazado ligeramente a la izquierda si lleva brazo a la derecha)
        Box(
            modifier = Modifier
                .align(if (showTonearm) Alignment.CenterStart else Alignment.Center)
                .size(discSize)
                .shadow(elevation = 18.dp, shape = CircleShape, clip = false),
            contentAlignment = Alignment.Center,
        ) {
            // Capa giratoria: surcos + etiqueta central con portada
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
                    modifier = Modifier.fillMaxSize(),
                )

                // Collar oscuro de salida (run-out groove) + etiqueta circular con la portada
                Box(
                    modifier = Modifier
                        .size(labelSize + 8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A0B0E))
                        .border(1.dp, activeAccent.copy(alpha = 0.42f), CircleShape),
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
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                    )
                }

                // Orificio y eje metálico central
                Box(
                    modifier = Modifier
                        .size(spindleOuterSize)
                        .clip(CircleShape)
                        .background(Color(0xFF1D1F27))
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

            // Capa fija en espacio de cámara: brillo radial/anisotrópico controlado y bisel exterior nítido
            VinylFixedSheenOverlay(
                accentColor = activeAccent,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Brazo / aguja minimalista opcional en la esquina superior derecha (nunca tapa la portada)
        if (showTonearm) {
            MinimalistTonearm(
                rotationDegrees = tonearmAngle,
                isEngaged = shouldSpin,
                accentColor = activeAccent,
                discSize = discSize,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = (discSize * 0.03f).coerceAtLeast(4.dp)),
            )
        }
    }
}

@Composable
private fun VinylGroovesCanvas(
    accentColor: Color,
    themeAccent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // Base de vinilo negro mate profundo con ligera gradación tonal
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF16171E),
                    0.46f to Color(0xFF0F1015),
                    0.78f to Color(0xFF0A0B0F),
                    0.96f to Color(0xFF14151C),
                    1.0f to Color(0xFF08090C),
                ),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )

        // Micro-surcos concéntricos discretos entre el 50% y el 95% del radio
        val grooveCount = 19
        val minFrac = 0.50f
        val maxFrac = 0.95f
        for (i in 0 until grooveCount) {
            val t = i.toFloat() / (grooveCount - 1).toFloat()
            val grooveRadius = radius * (minFrac + (maxFrac - minFrac) * t)
            val isTrackSeparator = i == 6 || i == 13
            val strokeColor = when {
                isTrackSeparator -> Color.Black.copy(alpha = 0.42f)
                i % 3 == 0 -> Color.White.copy(alpha = 0.065f)
                else -> Color.White.copy(alpha = 0.035f)
            }
            drawCircle(
                color = strokeColor,
                radius = grooveRadius,
                center = center,
                style = Stroke(width = if (isTrackSeparator) 1.4.dp.toPx() else 0.65.dp.toPx()),
            )
        }

        // Marca microscópica de rotación en el surco exterior para que el giro se perciba con elegancia
        val markerAngleOffset = radius * 0.87f
        drawCircle(
            color = accentColor.copy(alpha = 0.22f),
            radius = 1.6.dp.toPx(),
            center = Offset(center.x + markerAngleOffset, center.y),
        )

        // Filete sutil junto al anillo de salida
        drawCircle(
            color = themeAccent.copy(alpha = 0.16f),
            radius = radius * 0.485f,
            center = center,
            style = Stroke(width = 0.8.dp.toPx()),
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

        // Reflejo anisotrópico doble (luz editorial limpia a ~35° y ~215°)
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
            radius = radius * 0.965f,
            center = center,
        )

        // Bisel fino exterior de precisión (1 dp)
        drawCircle(
            color = Color.White.copy(alpha = 0.15f),
            radius = radius - 0.75.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun MinimalistTonearm(
    rotationDegrees: Float,
    isEngaged: Boolean,
    accentColor: Color,
    discSize: Dp,
    modifier: Modifier = Modifier,
) {
    val armLength = (discSize * 0.56f).coerceIn(82.dp, 162.dp)
    val pivotBoxSize = (discSize * 0.16f).coerceIn(26.dp, 38.dp)

    Box(
        modifier = modifier
            .size(width = pivotBoxSize + 14.dp, height = armLength + pivotBoxSize * 0.5f),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Brazo pivotante con origen exactamente en el centro de la base metálica superior
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotationDegrees
                    transformOrigin = TransformOrigin(0.58f, 0.11f)
                },
        ) {
            val pivot = Offset(size.width * 0.58f, size.height * 0.11f)
            val elbow = Offset(pivot.x - size.width * 0.04f, size.height * 0.74f)
            val tip = Offset(elbow.x - size.width * 0.24f, size.height * 0.90f)

            // Sombra sutil del brazo
            drawLine(
                color = Color.Black.copy(alpha = 0.42f),
                start = pivot + Offset(2f, 3f),
                end = elbow + Offset(2f, 3f),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Varilla metálica principal (aluminio cepillado sobrio)
            drawLine(
                color = Color(0xFFD6D8E2),
                start = pivot,
                end = elbow,
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Tramo angulado hacia la cápsula
            drawLine(
                color = Color(0xFFD6D8E2),
                start = elbow,
                end = tip,
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Cápsula / aguja geométrica minimalista
            val cartWidth = 6.5.dp.toPx()
            val cartHeight = 12.dp.toPx()
            drawRoundRect(
                color = Color(0xFF22242E),
                topLeft = Offset(tip.x - cartWidth / 2f, tip.y - cartHeight * 0.35f),
                size = Size(cartWidth, cartHeight),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
            drawRoundRect(
                color = if (isEngaged) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f),
                topLeft = Offset(tip.x - cartWidth / 2f, tip.y - cartHeight * 0.35f),
                size = Size(cartWidth, cartHeight),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Base circular del pivote (fija en el chasis)
        Canvas(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .size(pivotBoxSize),
        ) {
            val c = Offset(size.width * 0.58f, size.height * 0.50f)
            val outerR = size.minDimension * 0.44f
            drawCircle(
                color = Color(0xFF171820),
                radius = outerR,
                center = c,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = outerR,
                center = c,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = if (isEngaged) accentColor else Color.White.copy(alpha = 0.36f),
                radius = outerR * 0.34f,
                center = c,
            )
        }
    }
}

/**
 * Selector segmentado compacto y sobrio (`Portada | Vinilo | Letras`) con borde fino de 1 dp
 * y transición nítida al cambiar de modo visual sin cortar la música.
 */
@Composable
fun PlayerVisualModeSwitcher(
    selectedTab: PlayerVisualTab,
    onSelectTab: (PlayerVisualTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(999.dp)
    Surface(
        modifier = modifier,
        shape = pillShape,
        color = ArixuColors.Surface.copy(alpha = 0.66f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerVisualTab.entries.forEach { tab ->
                val active = tab == selectedTab
                val bgColor by animateColorAsState(
                    targetValue = if (active) ArixuColors.AccentActive else Color.Transparent,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "VisualTabBg_${tab.name}",
                )
                val textColor by animateColorAsState(
                    targetValue = if (active) ArixuColors.OnAccentActive else Color.White.copy(alpha = 0.80f),
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "VisualTabInk_${tab.name}",
                )

                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(bgColor)
                        .selectable(
                            selected = active,
                            role = Role.Tab,
                            onClick = { onSelectTab(tab) },
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Vista vertical dedicada al estilo **Vinilo** dentro de `NowPlayingScreen`:
 * - Barra superior con colapsar, selector rápido `Portada | Vinilo | Letras` y acceso a cola/promo/Sideways.
 * - Disco de vinilo centrado con aguja minimalista y rotación vinculada a `isPlaying`.
 * - Título, autores/comunidad, etiqueta de Era y ficha de lore compacta opcional debajo,
 *   dejando libres los controles inferiores.
 */
@Composable
fun VinylPlayerBody(
    track: Track,
    era: Era?,
    accentColor: Color,
    isPlaying: Boolean,
    isBuffering: Boolean,
    rotationDegreesState: State<Float>,
    isShortLandscape: Boolean,
    showLoreNote: Boolean,
    showSidewaysToggle: Boolean,
    onCollapse: () -> Unit,
    onSelectVisualTab: (PlayerVisualTab) -> Unit,
    onOpenPromoAd: (() -> Unit)?,
    onOpenQueue: () -> Unit,
    onEnableSideways: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lyricistsText = remember(track.credits.lyricists) {
        track.credits.lyricists.joinToString(", ").ifBlank { "Comunidad ImArixu" }
    }
    val secondaryMeta = remember(era?.name, track.credits.featuredIn, track.style) {
        listOfNotNull(
            era?.name?.takeIf { it.isNotBlank() },
            track.credits.featuredIn?.takeIf { it.isNotBlank() } ?: track.style.takeIf { it.isNotBlank() },
        ).distinct().joinToString(" · ")
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Barra superior con selector rápido Portada | Vinilo | Letras
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = ArixuColors.Surface.copy(alpha = 0.52f),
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
                selectedTab = PlayerVisualTab.VINYL,
                onSelectTab = onSelectVisualTab,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showSidewaysToggle) {
                    Surface(
                        shape = CircleShape,
                        color = ArixuColors.Surface.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.55f)),
                        modifier = Modifier.size(38.dp),
                    ) {
                        IconButton(onClick = onEnableSideways) {
                            Icon(
                                imageVector = ArixuIcons.SplitLayout,
                                contentDescription = "Activar vista horizontal Sideways",
                                tint = ArixuColors.AccentActive,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = ArixuColors.Surface.copy(alpha = 0.52f),
                    border = BorderStroke(
                        1.dp,
                        if (onOpenPromoAd != null) accentColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f),
                    ),
                    modifier = Modifier.size(38.dp),
                ) {
                    if (onOpenPromoAd != null) {
                        IconButton(onClick = onOpenPromoAd) {
                            Icon(
                                imageVector = ArixuIcons.Sparkles,
                                contentDescription = "Ver tarjeta promocional de ImArixu",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        IconButton(onClick = onOpenQueue) {
                            Icon(
                                imageVector = ArixuIcons.QueueMusic,
                                contentDescription = "Ver cola de reproducción",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Escenario central del disco de vinilo con proporción adaptativa
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = if (isShortLandscape) 4.dp else 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val discSize = minOf(maxWidth * 0.74f, maxHeight * 0.88f, 300.dp).coerceAtLeast(132.dp)
            VinylTurntableArtwork(
                title = track.title,
                coverUrl = track.coverUrl,
                accentColor = accentColor,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                rotationDegreesState = rotationDegreesState,
                discSize = discSize,
                showTonearm = discSize >= 152.dp,
            )
        }

        // Información editorial limpia debajo del disco (nunca solapada por el brazo)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (isShortLandscape) 2.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (secondaryMeta.isNotBlank()) {
                Text(
                    text = secondaryMeta.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.AccentActive.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Text(
                text = lyricistsText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            if (showLoreNote && !isShortLandscape) {
                track.loreNote?.takeIf { it.isNotBlank() }?.let { lore ->
                    Spacer(modifier = Modifier.height(4.dp))
                    VinylCompactLorePill(
                        loreNote = lore,
                        accentColor = accentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun VinylCompactLorePill(
    loreNote: String,
    accentColor: Color,
) {
    var expanded by remember(loreNote) { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        color = ArixuColors.Surface.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = ArixuIcons.Sparkles,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(14.dp),
            )
            Text(
                text = loreNote,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = if (expanded) 6 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
