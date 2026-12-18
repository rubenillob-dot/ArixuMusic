package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.settings.AppLanguage
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Bandera vectorial nítida y 100% multiplataforma (Android, Web JS y Web WasmJS)
 * para cada variante de [AppLanguage], evitando los fallos de emojis en Windows/navegadores
 * e incluyendo la Real Senyera Valenciana.
 */
@Composable
fun LanguageFlagIcon(
    language: AppLanguage,
    width: Dp = 32.dp,
    height: Dp = 22.dp,
    cornerRadius: Dp = 5.dp,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (ArixuColors.IsDark) {
        Color.White.copy(alpha = 0.20f)
    } else {
        Color.Black.copy(alpha = 0.14f)
    }

    Surface(
        modifier = modifier
            .width(width)
            .height(height),
        shape = RoundedCornerShape(cornerRadius),
        color = Color.Transparent,
        border = BorderStroke(0.8.dp, borderColor),
        shadowElevation = if (ArixuColors.IsDark) 0.dp else 1.dp,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (language) {
                AppLanguage.ES_ES -> drawSpainFlag()
                AppLanguage.ES_LATAM -> drawMexicoFlag()
                AppLanguage.EN_US -> drawUsFlag()
                AppLanguage.EN_GB -> drawUkFlag(0f, 0f, size.width, size.height)
                AppLanguage.EN_AU -> drawAustraliaFlag()
                AppLanguage.FR -> drawVerticalTricolor(
                    left = Color(0xFF002395),
                    center = Color.White,
                    right = Color(0xFFED2939),
                )
                AppLanguage.IT -> drawVerticalTricolor(
                    left = Color(0xFF009246),
                    center = Color.White,
                    right = Color(0xFFCE2B37),
                )
                AppLanguage.CA_VAL -> drawValencianSenyeraFlag()
                AppLanguage.PT -> drawPortugalFlag()
            }
        }
    }
}

private fun DrawScope.drawSpainFlag() {
    val red = Color(0xFFAA151B)
    val gold = Color(0xFFF1BF00)
    val w = size.width
    val h = size.height
    drawRect(color = red, topLeft = Offset.Zero, size = Size(w, h * 0.25f))
    drawRect(color = gold, topLeft = Offset(0f, h * 0.25f), size = Size(w, h * 0.50f))
    drawRect(color = red, topLeft = Offset(0f, h * 0.75f), size = Size(w, h * 0.25f))

    // Escudo estilizado en el tercio izquierdo
    val cx = w * 0.30f
    val cy = h * 0.50f
    val shieldW = w * 0.12f
    val shieldH = h * 0.26f
    drawRect(
        color = Color(0xFFC60B1E),
        topLeft = Offset(cx - shieldW / 2f, cy - shieldH / 2f),
        size = Size(shieldW, shieldH),
    )
    drawRect(
        color = Color(0xFFFFC400),
        topLeft = Offset(cx - shieldW * 0.35f, cy - shieldH * 0.72f),
        size = Size(shieldW * 0.70f, shieldH * 0.22f),
    )
    drawCircle(
        color = Color(0xFF005BBB),
        radius = shieldW * 0.20f,
        center = Offset(cx, cy),
    )
}

private fun DrawScope.drawMexicoFlag() {
    drawVerticalTricolor(
        left = Color(0xFF006847),
        center = Color.White,
        right = Color(0xFFCE1126),
    )
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = size.height * 0.16f
    drawCircle(color = Color(0xFF8C5828), radius = r, center = Offset(cx, cy))
    drawCircle(color = Color(0xFF2E7D32), radius = r * 0.55f, center = Offset(cx, cy + r * 0.35f))
}

private fun DrawScope.drawUsFlag() {
    val red = Color(0xFFB22234)
    val navy = Color(0xFF3C3B6E)
    val w = size.width
    val h = size.height
    val stripeCount = 13
    val stripeH = h / stripeCount

    drawRect(color = Color.White, topLeft = Offset.Zero, size = size)
    for (i in 0 until stripeCount step 2) {
        drawRect(
            color = red,
            topLeft = Offset(0f, i * stripeH),
            size = Size(w, stripeH + 0.5f),
        )
    }

    val cantonW = w * 0.44f
    val cantonH = stripeH * 7f
    drawRect(color = navy, topLeft = Offset.Zero, size = Size(cantonW, cantonH))

    // Cuadrícula nítida de estrellas blancas
    val rows = 4
    val cols = 5
    val dotR = (cantonH / 16f).coerceAtLeast(0.8f)
    for (row in 0 until rows) {
        val y = cantonH * (row + 0.75f) / (rows + 0.5f)
        for (col in 0 until cols) {
            val x = cantonW * (col + 0.75f) / (cols + 0.5f)
            drawCircle(color = Color.White, radius = dotR, center = Offset(x, y))
        }
    }
}

private fun DrawScope.drawUkFlag(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
) {
    val navy = Color(0xFF012169)
    val red = Color(0xFFC8102E)
    clipRect(left = left, top = top, right = left + w, bottom = top + h) {
        drawRect(color = navy, topLeft = Offset(left, top), size = Size(w, h))

        val diagWhite = h * 0.20f
        val diagRed = h * 0.09f
        // Aspas diagonales blancas
        drawLine(
            color = Color.White,
            start = Offset(left, top),
            end = Offset(left + w, top + h),
            strokeWidth = diagWhite,
        )
        drawLine(
            color = Color.White,
            start = Offset(left + w, top),
            end = Offset(left, top + h),
            strokeWidth = diagWhite,
        )
        // Aspas diagonales rojas
        drawLine(
            color = red,
            start = Offset(left, top),
            end = Offset(left + w, top + h),
            strokeWidth = diagRed,
        )
        drawLine(
            color = red,
            start = Offset(left + w, top),
            end = Offset(left, top + h),
            strokeWidth = diagRed,
        )

        // Cruz central blanca
        val crossWhiteH = h * 0.32f
        val crossWhiteV = w * 0.24f
        drawRect(
            color = Color.White,
            topLeft = Offset(left, top + (h - crossWhiteH) / 2f),
            size = Size(w, crossWhiteH),
        )
        drawRect(
            color = Color.White,
            topLeft = Offset(left + (w - crossWhiteV) / 2f, top),
            size = Size(crossWhiteV, h),
        )

        // Cruz central roja
        val crossRedH = h * 0.18f
        val crossRedV = w * 0.13f
        drawRect(
            color = red,
            topLeft = Offset(left, top + (h - crossRedH) / 2f),
            size = Size(w, crossRedH),
        )
        drawRect(
            color = red,
            topLeft = Offset(left + (w - crossRedV) / 2f, top),
            size = Size(crossRedV, h),
        )
    }
}

private fun DrawScope.drawAustraliaFlag() {
    val navy = Color(0xFF012169)
    val w = size.width
    val h = size.height
    drawRect(color = navy, topLeft = Offset.Zero, size = size)

    // Union Jack en el cantón superior izquierdo
    drawUkFlag(left = 0f, top = 0f, w = w * 0.50f, h = h * 0.52f)

    // Estrella de la Commonwealth debajo del cantón
    drawCircle(
        color = Color.White,
        radius = h * 0.085f,
        center = Offset(w * 0.25f, h * 0.77f),
    )

    // Cruz del Sur en la mitad derecha
    val smallR = h * 0.048f
    val tinyR = h * 0.032f
    drawCircle(color = Color.White, radius = smallR, center = Offset(w * 0.75f, h * 0.20f))
    drawCircle(color = Color.White, radius = smallR, center = Offset(w * 0.65f, h * 0.44f))
    drawCircle(color = Color.White, radius = smallR, center = Offset(w * 0.85f, h * 0.40f))
    drawCircle(color = Color.White, radius = tinyR, center = Offset(w * 0.78f, h * 0.56f))
    drawCircle(color = Color.White, radius = smallR, center = Offset(w * 0.75f, h * 0.80f))
}

private fun DrawScope.drawVerticalTricolor(
    left: Color,
    center: Color,
    right: Color,
) {
    val w = size.width
    val h = size.height
    val third = w / 3f
    drawRect(color = left, topLeft = Offset.Zero, size = Size(third + 0.5f, h))
    drawRect(color = center, topLeft = Offset(third, 0f), size = Size(third + 0.5f, h))
    drawRect(color = right, topLeft = Offset(third * 2f, 0f), size = Size(third + 0.5f, h))
}

/**
 * Real Senyera de la Comunitat Valenciana:
 * franja azul coronada al asta con filigrana dorada + 4 barras rojas sobre fondo amarillo oro.
 */
private fun DrawScope.drawValencianSenyeraFlag() {
    val gold = Color(0xFFFCDD09)
    val red = Color(0xFFDA121A)
    val royalBlue = Color(0xFF003DA5)
    val w = size.width
    val h = size.height

    // 9 franjas horizontales (5 amarillas y 4 rojas)
    drawRect(color = gold, topLeft = Offset.Zero, size = size)
    val stripeH = h / 9f
    for (i in 1..7 step 2) {
        drawRect(
            color = red,
            topLeft = Offset(0f, i * stripeH),
            size = Size(w, stripeH + 0.5f),
        )
    }

    // Franja azul coronada a la izquierda (asta)
    val hoistW = w * 0.28f
    drawRect(color = royalBlue, topLeft = Offset.Zero, size = Size(hoistW, h))

    // Detalle dorado de corona estilizada dentro de la franja azul
    val crownX = hoistW * 0.50f
    drawRect(
        color = gold,
        topLeft = Offset(hoistW * 0.18f, h * 0.34f),
        size = Size(hoistW * 0.64f, h * 0.32f),
    )
    drawCircle(color = red, radius = hoistW * 0.14f, center = Offset(crownX, h * 0.50f))
    drawCircle(color = gold, radius = hoistW * 0.12f, center = Offset(crownX, h * 0.26f))
    drawCircle(color = gold, radius = hoistW * 0.12f, center = Offset(crownX, h * 0.74f))
}

private fun DrawScope.drawPortugalFlag() {
    val green = Color(0xFF006600)
    val red = Color(0xFFFF0000)
    val gold = Color(0xFFFFD700)
    val w = size.width
    val h = size.height
    val splitX = w * 0.40f

    drawRect(color = green, topLeft = Offset.Zero, size = Size(splitX + 0.5f, h))
    drawRect(color = red, topLeft = Offset(splitX, 0f), size = Size(w - splitX, h))

    // Esfera armilar dorada y escudo sobre la línea divisoria
    val cy = h * 0.50f
    val sphereR = h * 0.24f
    drawCircle(color = gold, radius = sphereR, center = Offset(splitX, cy))
    drawCircle(color = Color(0xFFCC0000), radius = sphereR * 0.66f, center = Offset(splitX, cy))
    drawRect(
        color = Color.White,
        topLeft = Offset(splitX - sphereR * 0.34f, cy - sphereR * 0.38f),
        size = Size(sphereR * 0.68f, sphereR * 0.76f),
    )
    drawCircle(color = Color(0xFF003399), radius = sphereR * 0.16f, center = Offset(splitX, cy))
}
