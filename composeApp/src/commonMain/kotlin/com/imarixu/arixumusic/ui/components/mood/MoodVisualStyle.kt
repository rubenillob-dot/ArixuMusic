package com.imarixu.arixumusic.ui.components.mood

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.mood.MoodEmotion
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex

/**
 * Paleta visual individual de cada emoción (esfera 3D, halo, borde de píldora y onda inferior),
 * armonizada con el acento morado de ArixuMusic.
 */
@Immutable
data class MoodVisualPalette(
    val primary: Color,
    val secondary: Color,
    val halo: Color,
    val orbTop: Color,
    val orbBottom: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val pillAccentStart: Color,
    val pillAccentEnd: Color,
)

fun moodVisualPaletteFor(
    mood: MoodEmotion,
    themeAccent: Color = ArixuColors.AccentDefault,
): MoodVisualPalette {
    val primary = parseAccentHex(mood.primaryHex, fallback = themeAccent)
    val secondary = parseAccentHex(mood.secondaryHex, fallback = ArixuColors.AccentDefault)
    val halo = parseAccentHex(mood.haloHex, fallback = primary)
    return when (mood) {
        MoodEmotion.RELAXED -> MoodVisualPalette(
            primary = primary,
            secondary = secondary,
            halo = halo,
            orbTop = Color(0xFFFF66A8),
            orbBottom = Color(0xFF1BB7E8),
            wavePrimary = Color(0xFFD946EF),
            waveSecondary = Color(0xFF38BDF8),
            pillAccentStart = Color(0xFFE06D3E),
            pillAccentEnd = Color(0xFFA855F7),
        )
        MoodEmotion.HYPE_STREAM -> MoodVisualPalette(
            primary = primary,
            secondary = secondary,
            halo = halo,
            orbTop = Color(0xFFFF4D8D),
            orbBottom = Color(0xFFFF8A3D),
            wavePrimary = Color(0xFFFF4D8D),
            waveSecondary = Color(0xFF9333EA),
            pillAccentStart = Color(0xFFFF4D8D),
            pillAccentEnd = Color(0xFFFB923C),
        )
        MoodEmotion.MELANCHOLIC -> MoodVisualPalette(
            primary = primary,
            secondary = secondary,
            halo = halo,
            orbTop = Color(0xFF818CF8),
            orbBottom = Color(0xFF312E81),
            wavePrimary = Color(0xFF6366F1),
            waveSecondary = Color(0xFF38BDF8),
            pillAccentStart = Color(0xFF6366F1),
            pillAccentEnd = Color(0xFF38BDF8),
        )
        MoodEmotion.FOCUSED -> MoodVisualPalette(
            primary = primary,
            secondary = secondary,
            halo = halo,
            orbTop = Color(0xFF34D399),
            orbBottom = Color(0xFF0F766E),
            wavePrimary = Color(0xFF10B981),
            waveSecondary = Color(0xFF8B5CF6),
            pillAccentStart = Color(0xFF10B981),
            pillAccentEnd = Color(0xFF2DD4BF),
        )
        MoodEmotion.RANDOM_ARIXULITO -> MoodVisualPalette(
            primary = primary,
            secondary = secondary,
            halo = halo,
            orbTop = Color(0xFFE879F9),
            orbBottom = Color(0xFF7C3AED),
            wavePrimary = Color(0xFFC084FC),
            waveSecondary = Color(0xFFF472B6),
            pillAccentStart = Color(0xFFC084FC),
            pillAccentEnd = Color(0xFFE879F9),
        )
        MoodEmotion.FESTIVE -> MoodVisualPalette(
            primary = primary,
            secondary = secondary,
            halo = halo,
            orbTop = Color(0xFFFBBF24),
            orbBottom = Color(0xFFF43F5E),
            wavePrimary = Color(0xFFF59E0B),
            waveSecondary = Color(0xFFC084FC),
            pillAccentStart = Color(0xFFF59E0B),
            pillAccentEnd = Color(0xFFFB7185),
        )
    }
}

/**
 * Expresión facial minimalista dibujada sobre el orbe central enfocado (inspirada en el orbe de la referencia).
 */
@Composable
fun MoodOrbExpressionGlyph(
    mood: MoodEmotion,
    tint: Color = Color(0xFF12121E),
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.085f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (mood) {
            MoodEmotion.RELAXED -> {
                // Ojos cerrados en calma + cejas suaves + sonrisa serena (como el orbe "Relaxed" de la referencia)
                drawArc(
                    color = tint.copy(alpha = 0.72f),
                    startAngle = 215f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.24f, h * 0.12f),
                    style = Stroke(width = strokeWidth * 0.72f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = tint.copy(alpha = 0.72f),
                    startAngle = 225f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(w * 0.62f, h * 0.24f),
                    size = Size(w * 0.24f, h * 0.12f),
                    style = Stroke(width = strokeWidth * 0.72f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = tint,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.36f),
                    size = Size(w * 0.26f, h * 0.17f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.60f, h * 0.36f),
                    size = Size(w * 0.26f, h * 0.17f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.32f, h * 0.56f),
                    size = Size(w * 0.36f, h * 0.22f),
                    style = stroke,
                )
            }

            MoodEmotion.HYPE_STREAM -> {
                // Ojos chispeantes > < + sonrisa amplia con energía
                val leftEye = Path().apply {
                    moveTo(w * 0.18f, h * 0.34f)
                    lineTo(w * 0.36f, h * 0.43f)
                    lineTo(w * 0.18f, h * 0.52f)
                }
                val rightEye = Path().apply {
                    moveTo(w * 0.82f, h * 0.34f)
                    lineTo(w * 0.64f, h * 0.43f)
                    lineTo(w * 0.82f, h * 0.52f)
                }
                drawPath(leftEye, color = tint, style = stroke)
                drawPath(rightEye, color = tint, style = stroke)
                drawArc(
                    color = tint,
                    startAngle = 12f,
                    sweepAngle = 156f,
                    useCenter = false,
                    topLeft = Offset(w * 0.26f, h * 0.50f),
                    size = Size(w * 0.48f, h * 0.30f),
                    style = stroke,
                )
            }

            MoodEmotion.MELANCHOLIC -> {
                // Mirada tierna + gesto sereno esperanzador
                drawCircle(color = tint, radius = w * 0.06f, center = Offset(w * 0.31f, h * 0.44f))
                drawCircle(color = tint, radius = w * 0.06f, center = Offset(w * 0.69f, h * 0.44f))
                drawLine(
                    color = tint.copy(alpha = 0.72f),
                    start = Offset(w * 0.18f, h * 0.32f),
                    end = Offset(w * 0.38f, h * 0.26f),
                    strokeWidth = strokeWidth * 0.75f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint.copy(alpha = 0.72f),
                    start = Offset(w * 0.82f, h * 0.32f),
                    end = Offset(w * 0.62f, h * 0.26f),
                    strokeWidth = strokeWidth * 0.75f,
                    cap = StrokeCap.Round,
                )
                drawArc(
                    color = tint,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.34f, h * 0.62f),
                    size = Size(w * 0.32f, h * 0.16f),
                    style = stroke,
                )
            }

            MoodEmotion.FOCUSED -> {
                // Cejas firmes + ojos concentrados + línea serena
                drawLine(
                    color = tint,
                    start = Offset(w * 0.18f, h * 0.34f),
                    end = Offset(w * 0.40f, h * 0.38f),
                    strokeWidth = strokeWidth * 0.85f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.82f, h * 0.34f),
                    end = Offset(w * 0.60f, h * 0.38f),
                    strokeWidth = strokeWidth * 0.85f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = tint, radius = w * 0.065f, center = Offset(w * 0.31f, h * 0.47f))
                drawCircle(color = tint, radius = w * 0.065f, center = Offset(w * 0.69f, h * 0.47f))
                drawLine(
                    color = tint,
                    start = Offset(w * 0.36f, h * 0.68f),
                    end = Offset(w * 0.64f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }

            MoodEmotion.RANDOM_ARIXULITO -> {
                // Guiño pícaro + sonrisa traviesa Arixulito
                drawCircle(color = tint, radius = w * 0.07f, center = Offset(w * 0.30f, h * 0.42f))
                drawArc(
                    color = tint,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.56f, h * 0.34f),
                    size = Size(w * 0.26f, h * 0.18f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 10f,
                    sweepAngle = 155f,
                    useCenter = false,
                    topLeft = Offset(w * 0.28f, h * 0.52f),
                    size = Size(w * 0.44f, h * 0.26f),
                    style = stroke,
                )
            }

            MoodEmotion.FESTIVE -> {
                // Ojos felices ^ ^ + sonrisa festiva abierta
                drawArc(
                    color = tint,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.32f),
                    size = Size(w * 0.25f, h * 0.20f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.59f, h * 0.32f),
                    size = Size(w * 0.25f, h * 0.20f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.26f, h * 0.50f),
                    size = Size(w * 0.48f, h * 0.28f),
                    style = stroke,
                )
            }
        }
    }
}

/**
 * Icono lineal minimalista para los orbes laterales en vidrio oscuro (auriculares, rayo, corazón,
 * foco, chispa y estrella festiva), siguiendo la estética exacta de los orbes vecinos de la referencia.
 */
@Composable
fun MoodOrbLineIcon(
    mood: MoodEmotion,
    tint: Color = Color.White,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.075f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (mood) {
            MoodEmotion.RELAXED -> drawHeadphones(w, h, tint, stroke)
            MoodEmotion.HYPE_STREAM -> drawLightningBolt(w, h, tint, stroke)
            MoodEmotion.MELANCHOLIC -> drawSoftHeart(w, h, tint, stroke)
            MoodEmotion.FOCUSED -> drawFocusTarget(w, h, tint, stroke)
            MoodEmotion.RANDOM_ARIXULITO -> drawSparkleStar(w, h, tint, stroke)
            MoodEmotion.FESTIVE -> drawFestiveCrown(w, h, tint, stroke)
        }
    }
}

private fun DrawScope.drawHeadphones(w: Float, h: Float, tint: Color, stroke: Stroke) {
    drawArc(
        color = tint,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.16f, h * 0.18f),
        size = Size(w * 0.68f, h * 0.66f),
        style = stroke,
    )
    drawArc(
        color = tint,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.14f, h * 0.50f),
        size = Size(w * 0.22f, h * 0.30f),
        style = stroke,
    )
    drawLine(
        color = tint,
        start = Offset(w * 0.25f, h * 0.50f),
        end = Offset(w * 0.25f, h * 0.80f),
        strokeWidth = stroke.width,
        cap = StrokeCap.Round,
    )
    drawArc(
        color = tint,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.64f, h * 0.50f),
        size = Size(w * 0.22f, h * 0.30f),
        style = stroke,
    )
    drawLine(
        color = tint,
        start = Offset(w * 0.75f, h * 0.50f),
        end = Offset(w * 0.75f, h * 0.80f),
        strokeWidth = stroke.width,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawLightningBolt(w: Float, h: Float, tint: Color, stroke: Stroke) {
    val bolt = Path().apply {
        moveTo(w * 0.56f, h * 0.14f)
        lineTo(w * 0.26f, h * 0.54f)
        lineTo(w * 0.49f, h * 0.54f)
        lineTo(w * 0.42f, h * 0.86f)
        lineTo(w * 0.74f, h * 0.44f)
        lineTo(w * 0.51f, h * 0.44f)
        close()
    }
    drawPath(bolt, color = tint, style = stroke)
}

private fun DrawScope.drawSoftHeart(w: Float, h: Float, tint: Color, stroke: Stroke) {
    val heart = Path().apply {
        moveTo(w * 0.50f, h * 0.80f)
        cubicTo(w * 0.16f, h * 0.58f, w * 0.14f, h * 0.24f, w * 0.33f, h * 0.22f)
        cubicTo(w * 0.43f, h * 0.21f, w * 0.48f, h * 0.29f, w * 0.50f, h * 0.34f)
        cubicTo(w * 0.52f, h * 0.29f, w * 0.57f, h * 0.21f, w * 0.67f, h * 0.22f)
        cubicTo(w * 0.86f, h * 0.24f, w * 0.84f, h * 0.58f, w * 0.50f, h * 0.80f)
    }
    drawPath(heart, color = tint, style = stroke)
    val crack = Path().apply {
        moveTo(w * 0.50f, h * 0.36f)
        lineTo(w * 0.44f, h * 0.48f)
        lineTo(w * 0.54f, h * 0.56f)
        lineTo(w * 0.48f, h * 0.68f)
    }
    drawPath(crack, color = tint, style = stroke)
}

private fun DrawScope.drawFocusTarget(w: Float, h: Float, tint: Color, stroke: Stroke) {
    drawCircle(color = tint, radius = w * 0.31f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
    drawCircle(color = tint, radius = w * 0.10f, center = Offset(w * 0.5f, h * 0.5f))
    drawLine(tint, Offset(w * 0.5f, h * 0.10f), Offset(w * 0.5f, h * 0.24f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(w * 0.5f, h * 0.76f), Offset(w * 0.5f, h * 0.90f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(w * 0.10f, h * 0.5f), Offset(w * 0.24f, h * 0.5f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(w * 0.76f, h * 0.5f), Offset(w * 0.90f, h * 0.5f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawSparkleStar(w: Float, h: Float, tint: Color, stroke: Stroke) {
    val star = Path().apply {
        moveTo(w * 0.50f, h * 0.14f)
        quadraticTo(w * 0.52f, h * 0.48f, w * 0.86f, h * 0.50f)
        quadraticTo(w * 0.52f, h * 0.52f, w * 0.50f, h * 0.86f)
        quadraticTo(w * 0.48f, h * 0.52f, w * 0.14f, h * 0.50f)
        quadraticTo(w * 0.48f, h * 0.48f, w * 0.50f, h * 0.14f)
        close()
    }
    drawPath(star, color = tint, style = stroke)
}

private fun DrawScope.drawFestiveCrown(w: Float, h: Float, tint: Color, stroke: Stroke) {
    val crown = Path().apply {
        moveTo(w * 0.18f, h * 0.72f)
        lineTo(w * 0.22f, h * 0.34f)
        lineTo(w * 0.40f, h * 0.52f)
        lineTo(w * 0.50f, h * 0.26f)
        lineTo(w * 0.60f, h * 0.52f)
        lineTo(w * 0.78f, h * 0.34f)
        lineTo(w * 0.82f, h * 0.72f)
        close()
    }
    drawPath(crown, color = tint, style = stroke)
}
