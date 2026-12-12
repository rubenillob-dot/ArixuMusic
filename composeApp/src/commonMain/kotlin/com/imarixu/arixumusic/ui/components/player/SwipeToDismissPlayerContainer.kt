package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Estado reusable para gestos verticales de arrastre hacia abajo (drag-to-dismiss)
 * compatible con hijos desplazables (`LazyColumn` de letras) mediante [NestedScrollConnection]
 * y arrastre directo en zonas no desplazables (vista normal y asa superior).
 */
@Stable
class SwipeToDismissPlayerState(
    private val scope: CoroutineScope,
    private val minDismissDistancePx: Float,
    private val minFlingDistancePx: Float,
    private val flingVelocityThresholdPx: Float,
    private val onDismiss: () -> Unit,
) {
    internal val offsetY = Animatable(0f)
    internal var containerHeightPx by mutableFloatStateOf(0f)
    private var isDismissing by mutableStateOf(false)

    val dragProgress: Float
        get() {
            val height = containerHeightPx.coerceAtLeast(1f)
            return (offsetY.value / height).coerceIn(0f, 1f)
        }

    fun onDragDelta(deltaY: Float) {
        if (isDismissing) return
        val next = (offsetY.value + deltaY).coerceAtLeast(0f)
        scope.launch {
            offsetY.snapTo(next)
        }
    }

    fun onDragEnd(velocityY: Float) {
        if (isDismissing) return
        val current = offsetY.value
        if (current <= 0f) return

        val heightThreshold = if (containerHeightPx > 0f) {
            minOf(minDismissDistancePx, containerHeightPx * 0.22f)
        } else {
            minDismissDistancePx
        }
        val shouldDismiss = current >= heightThreshold ||
            (velocityY >= flingVelocityThresholdPx && current >= minFlingDistancePx)

        if (shouldDismiss) {
            isDismissing = true
            scope.launch {
                val targetY = containerHeightPx.takeIf { it > 0f } ?: (current + 600f)
                offsetY.animateTo(
                    targetValue = targetY,
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                )
                onDismiss()
            }
        } else {
            scope.launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
    }

    /**
     * Conexión de scroll anidado para que `LyricsView` desplace normalmente sus líneas
     * y solo arrastre la pantalla hacia abajo cuando la letra ya está en la parte superior.
     */
    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (isDismissing || source != NestedScrollSource.UserInput) return Offset.Zero
            // Si ya empezamos a arrastrar hacia abajo y el usuario invierte hacia arriba, recuperamos el offset primero
            if (available.y < 0f && offsetY.value > 0f) {
                val consumedY = maxOf(available.y, -offsetY.value)
                onDragDelta(consumedY)
                return Offset(x = 0f, y = consumedY)
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (isDismissing || source != NestedScrollSource.UserInput) return Offset.Zero
            // Solo consumimos el arrastre sobrante hacia abajo (cuando LazyColumn ya llegó al tope)
            if (available.y > 0f) {
                onDragDelta(available.y)
                return Offset(x = 0f, y = available.y)
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (offsetY.value > 0f) {
                onDragEnd(velocityY = available.y)
                return available
            }
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberSwipeToDismissPlayerState(
    onDismiss: () -> Unit,
): SwipeToDismissPlayerState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val minDismissPx = with(density) { 140.dp.toPx() }
    val minFlingPx = with(density) { 28.dp.toPx() }
    val velocityThresholdPx = with(density) { 1_050.dp.toPx() }

    return remember(scope, minDismissPx, minFlingPx, velocityThresholdPx, onDismiss) {
        SwipeToDismissPlayerState(
            scope = scope,
            minDismissDistancePx = minDismissPx,
            minFlingDistancePx = minFlingPx,
            flingVelocityThresholdPx = velocityThresholdPx,
            onDismiss = onDismiss,
        )
    }
}

/**
 * Modificador de arrastre vertical directo (usado en la vista normal o en el asa/cabecera superior).
 */
fun Modifier.verticalDismissDragGesture(
    state: SwipeToDismissPlayerState,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    return this.pointerInput(state) {
        val velocityTracker = VelocityTracker()
        detectVerticalDragGestures(
            onDragStart = { velocityTracker.resetTracking() },
            onDragEnd = {
                val velocityY = velocityTracker.calculateVelocity().y
                state.onDragEnd(velocityY)
            },
            onDragCancel = {
                state.onDragEnd(0f)
            },
            onVerticalDrag = { change, dragAmount ->
                if (dragAmount > 0f || state.offsetY.value > 0f) {
                    change.consume()
                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    state.onDragDelta(dragAmount)
                }
            },
        )
    }
}

/**
 * Contenedor animado que aplica traslación vertical, escala sutil, esquinas redondeadas
 * progresivas y fondo oscurecido en fase `graphicsLayer` (sin relayouts durante el gesto).
 */
@Composable
fun SwipeToDismissPlayerContainer(
    state: SwipeToDismissPlayerState,
    directDragEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val maxCornerRadiusPx = with(density) { 28.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                state.containerHeightPx = size.height.toFloat()
            },
    ) {
        // Velo de fondo que se desvanece suavemente al arrastrar hacia abajo revelando el MiniPlayerBar
        val progress = state.dragProgress
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = ((1f - progress) * 0.55f).coerceIn(0f, 0.55f))),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val currentOffset = state.offsetY.value
                    val dragFraction = state.dragProgress
                    translationY = currentOffset
                    val scale = (1f - dragFraction * 0.06f).coerceIn(0.94f, 1f)
                    scaleX = scale
                    scaleY = scale
                    alpha = (1f - dragFraction * 0.14f).coerceIn(0.86f, 1f)
                    if (currentOffset > 1f) {
                        clip = true
                        val cornerPx = (dragFraction * 3.5f).coerceIn(0f, 1f) * maxCornerRadiusPx
                        shape = RoundedCornerShape(cornerPx)
                    }
                }
                .nestedScroll(state.nestedScrollConnection)
                .verticalDismissDragGesture(state = state, enabled = directDragEnabled),
        ) {
            content()
        }
    }
}

/**
 * Indicador visual táctil en la parte superior del reproductor para deslizar hacia abajo.
 */
@Composable
fun PlayerDragHandle(
    state: SwipeToDismissPlayerState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalDismissDragGesture(state = state, enabled = true)
            .padding(top = 6.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.36f)),
        )
    }
}
