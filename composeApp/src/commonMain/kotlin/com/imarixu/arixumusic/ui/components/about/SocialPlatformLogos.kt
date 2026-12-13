package com.imarixu.arixumusic.ui.components.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.SocialPlatform
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val SocialBadgeShape = RoundedCornerShape(10.dp)

private val TwitchBrandPurple = Color(0xFF9146FF)
private val KickBrandBg = Color(0xFF0B0F10)
private val KickBrandGreen = Color(0xFF53FC18)
private val YouTubeBrandRed = Color(0xFFFF0033)
private val TikTokBrandBg = Color(0xFF0D0E12)
private val TikTokCyan = Color(0xFF25F4EE)
private val TikTokMagenta = Color(0xFFFE2C55)
private val DiscordBrandBlurple = Color(0xFF5865F2)
private val WhatsAppBrandGreen = Color(0xFF25D366)
private val GitHubBrandBgTop = Color(0xFF1F2630)
private val GitHubBrandBgBottom = Color(0xFF0D1117)

/**
 * Contenedor cuadrado redondeado con el fondo/degradado característico de cada plataforma
 * y su logotipo vectorial centrado, nítido y de alto contraste tanto en modo oscuro como en claro.
 */
@Composable
fun SocialPlatformLogoBadge(
    platform: SocialPlatform,
    contentLabel: String,
    badgeSize: Dp = 38.dp,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark

    val backgroundBrush = remember(platform) {
        when (platform) {
            SocialPlatform.TWITCH -> Brush.linearGradient(
                listOf(Color(0xFF9B55FF), TwitchBrandPurple),
            )
            SocialPlatform.KICK -> Brush.linearGradient(
                listOf(Color(0xFF12181A), KickBrandBg),
            )
            SocialPlatform.YOUTUBE -> Brush.linearGradient(
                listOf(Color(0xFFFF1A40), YouTubeBrandRed),
            )
            SocialPlatform.INSTAGRAM -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFEDA75),
                    Color(0xFFFA7E1E),
                    Color(0xFFD62976),
                    Color(0xFF962FBF),
                    Color(0xFF4F5BD5),
                ),
                start = Offset(0f, Float.POSITIVE_INFINITY),
                end = Offset(Float.POSITIVE_INFINITY, 0f),
            )
            SocialPlatform.TIKTOK -> Brush.linearGradient(
                listOf(Color(0xFF171821), TikTokBrandBg),
            )
            SocialPlatform.DISCORD -> Brush.linearGradient(
                listOf(Color(0xFF6B77FF), DiscordBrandBlurple),
            )
            SocialPlatform.WHATSAPP -> Brush.linearGradient(
                listOf(Color(0xFF2EE371), Color(0xFF1EBE5D)),
            )
            SocialPlatform.SOLOTO -> Brush.linearGradient(
                listOf(Color(0xFF5B47FF), Color(0xFF8B5CF6)),
            )
            SocialPlatform.GITHUB -> Brush.linearGradient(
                listOf(GitHubBrandBgTop, GitHubBrandBgBottom),
            )
        }
    }

    val badgeBorder = remember(platform, isDark) {
        when (platform) {
            SocialPlatform.KICK -> BorderStroke(
                width = 1.dp,
                color = KickBrandGreen.copy(alpha = if (isDark) 0.48f else 0.35f),
            )
            SocialPlatform.TIKTOK,
            SocialPlatform.GITHUB,
            -> BorderStroke(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f),
            )
            else -> null
        }
    }

    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(SocialBadgeShape)
            .background(brush = backgroundBrush)
            .then(
                if (badgeBorder != null) {
                    Modifier.border(border = badgeBorder, shape = SocialBadgeShape)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = contentLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            when (platform) {
                SocialPlatform.TWITCH -> drawTwitchLogo()
                SocialPlatform.KICK -> drawKickLogo()
                SocialPlatform.YOUTUBE -> drawYouTubeLogo()
                SocialPlatform.INSTAGRAM -> drawInstagramLogo()
                SocialPlatform.TIKTOK -> drawTikTokLogo()
                SocialPlatform.DISCORD -> drawDiscordLogo()
                SocialPlatform.WHATSAPP -> drawWhatsAppLogo()
                SocialPlatform.SOLOTO -> drawSoloToLogo()
                SocialPlatform.GITHUB -> drawGitHubLogo()
            }
        }
    }
}

/**
 * Twitch: bocadillo "Glitch" blanco con interior morado y dos ojos verticales blancos.
 */
private fun DrawScope.drawTwitchLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f

    val outerBubble = Path().apply {
        moveTo(4.6f * sx, 2.0f * sy)
        lineTo(20.8f * sx, 2.0f * sy)
        lineTo(20.8f * sx, 13.5f * sy)
        lineTo(16.4f * sx, 17.9f * sy)
        lineTo(12.6f * sx, 17.9f * sy)
        lineTo(9.4f * sx, 21.1f * sy)
        lineTo(9.4f * sx, 17.9f * sy)
        lineTo(3.4f * sx, 17.9f * sy)
        lineTo(3.4f * sx, 5.4f * sy)
        close()
    }
    drawPath(path = outerBubble, color = Color.White)

    val innerFace = Path().apply {
        moveTo(6.4f * sx, 3.9f * sy)
        lineTo(18.9f * sx, 3.9f * sy)
        lineTo(18.9f * sx, 12.6f * sy)
        lineTo(15.6f * sx, 15.9f * sy)
        lineTo(11.7f * sx, 15.9f * sy)
        lineTo(9.6f * sx, 18.0f * sy)
        lineTo(9.6f * sx, 15.9f * sy)
        lineTo(6.4f * sx, 15.9f * sy)
        close()
    }
    drawPath(path = innerFace, color = TwitchBrandPurple)

    val eyeRadius = CornerRadius(0.55f * sx, 0.55f * sy)
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(10.8f * sx, 6.7f * sy),
        size = Size(1.9f * sx, 5.1f * sy),
        cornerRadius = eyeRadius,
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(14.9f * sx, 6.7f * sy),
        size = Size(1.9f * sx, 5.1f * sy),
        cornerRadius = eyeRadius,
    )
}

/**
 * Kick: monograma geométrico "K" escalonado de bloques en verde neón (#53FC18).
 */
private fun DrawScope.drawKickLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f
    val u = 2.55f
    val ox = 4.35f
    val oy = 3.075f

    fun px(col: Float): Float = (ox + col * u) * sx
    fun py(row: Float): Float = (oy + row * u) * sy

    val kickPath = Path().apply {
        moveTo(px(0f), py(0f))
        lineTo(px(2f), py(0f))
        lineTo(px(2f), py(2f))
        lineTo(px(3f), py(2f))
        lineTo(px(3f), py(1f))
        lineTo(px(4f), py(1f))
        lineTo(px(4f), py(0f))
        lineTo(px(6f), py(0f))
        lineTo(px(6f), py(2f))
        lineTo(px(5f), py(2f))
        lineTo(px(5f), py(3f))
        lineTo(px(4f), py(3f))
        lineTo(px(4f), py(4f))
        lineTo(px(5f), py(4f))
        lineTo(px(5f), py(5f))
        lineTo(px(6f), py(5f))
        lineTo(px(6f), py(7f))
        lineTo(px(4f), py(7f))
        lineTo(px(4f), py(6f))
        lineTo(px(3f), py(6f))
        lineTo(px(3f), py(5f))
        lineTo(px(2f), py(5f))
        lineTo(px(2f), py(7f))
        lineTo(px(0f), py(7f))
        close()
    }
    drawPath(path = kickPath, color = KickBrandGreen)
}

/**
 * YouTube: pantalla redondeada blanca con el triángulo de reproducción en rojo oficial.
 */
private fun DrawScope.drawYouTubeLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f

    drawRoundRect(
        color = Color.White,
        topLeft = Offset(1.9f * sx, 4.9f * sy),
        size = Size(20.2f * sx, 14.2f * sy),
        cornerRadius = CornerRadius(4.4f * sx, 4.4f * sy),
    )

    val playTriangle = Path().apply {
        moveTo(9.8f * sx, 8.6f * sy)
        lineTo(16.2f * sx, 12.0f * sy)
        lineTo(9.8f * sx, 15.4f * sy)
        close()
    }
    drawPath(path = playTriangle, color = YouTubeBrandRed)
}

/**
 * Instagram: silueta de cámara blanca (marco redondeado, lente circular y punto de flash).
 */
private fun DrawScope.drawInstagramLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f
    val strokePx = 1.95f * sx

    drawRoundRect(
        color = Color.White,
        topLeft = Offset(3.3f * sx, 3.3f * sy),
        size = Size(17.4f * sx, 17.4f * sy),
        cornerRadius = CornerRadius(5.0f * sx, 5.0f * sy),
        style = Stroke(width = strokePx),
    )

    drawCircle(
        color = Color.White,
        radius = 4.1f * sx,
        center = Offset(12.0f * sx, 12.0f * sy),
        style = Stroke(width = strokePx),
    )

    drawCircle(
        color = Color.White,
        radius = 1.25f * sx,
        center = Offset(16.85f * sx, 7.15f * sy),
    )
}

/**
 * TikTok: nota musical de 3 capas (cian #25F4EE, magenta #FE2C55 y blanco centrado).
 */
private fun DrawScope.drawTikTokLogo() {
    drawTikTokNoteLayer(offsetX = -0.95f, offsetY = -0.75f, color = TikTokCyan)
    drawTikTokNoteLayer(offsetX = 0.95f, offsetY = 0.75f, color = TikTokMagenta)
    drawTikTokNoteLayer(offsetX = 0f, offsetY = 0f, color = Color.White)
}

private fun DrawScope.drawTikTokNoteLayer(
    offsetX: Float,
    offsetY: Float,
    color: Color,
) {
    val sx = size.width / 24f
    val sy = size.height / 24f
    val stroke = Stroke(
        width = 2.65f * sx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    // Bucle inferior abierto de la nota musical
    drawArc(
        color = color,
        startAngle = 0f,
        sweepAngle = 258f,
        useCenter = false,
        topLeft = Offset((6.2f + offsetX) * sx, (12.1f + offsetY) * sy),
        size = Size(7.2f * sx, 7.2f * sy),
        style = stroke,
    )

    // Mástil vertical y bandera curva superior derecha
    val stemAndFlag = Path().apply {
        moveTo((13.4f + offsetX) * sx, (15.7f + offsetY) * sy)
        lineTo((13.4f + offsetX) * sx, (4.4f + offsetY) * sy)
        cubicTo(
            (13.5f + offsetX) * sx,
            (7.4f + offsetY) * sy,
            (15.6f + offsetX) * sx,
            (9.1f + offsetY) * sy,
            (18.5f + offsetX) * sx,
            (9.3f + offsetY) * sy,
        )
    }
    drawPath(path = stemAndFlag, color = color, style = stroke)
}

/**
 * Discord: silueta blanca del emblema Clyde con visor curvo y ojos en Blurple (#5865F2).
 */
private fun DrawScope.drawDiscordLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f

    val clydePath = Path().apply {
        moveTo(8.9f * sx, 5.1f * sy)
        cubicTo(7.1f * sx, 5.4f * sy, 5.6f * sx, 6.0f * sy, 4.7f * sx, 6.7f * sy)
        cubicTo(3.2f * sx, 9.2f * sy, 2.5f * sx, 12.6f * sy, 2.9f * sx, 15.8f * sy)
        cubicTo(4.3f * sx, 17.0f * sy, 5.9f * sx, 17.8f * sy, 7.6f * sx, 18.4f * sy)
        lineTo(8.7f * sx, 16.7f * sy)
        cubicTo(9.8f * sx, 17.0f * sy, 10.9f * sx, 17.2f * sy, 12.0f * sx, 17.2f * sy)
        cubicTo(13.1f * sx, 17.2f * sy, 14.2f * sx, 17.0f * sy, 15.3f * sx, 16.7f * sy)
        lineTo(16.4f * sx, 18.4f * sy)
        cubicTo(18.1f * sx, 17.8f * sy, 19.7f * sx, 17.0f * sy, 21.1f * sx, 15.8f * sy)
        cubicTo(21.5f * sx, 12.6f * sy, 20.8f * sx, 9.2f * sy, 19.3f * sx, 6.7f * sy)
        cubicTo(18.4f * sx, 6.0f * sy, 16.9f * sx, 5.4f * sy, 15.1f * sx, 5.1f * sy)
        lineTo(14.5f * sx, 6.3f * sy)
        cubicTo(13.7f * sx, 6.1f * sy, 12.9f * sx, 6.0f * sy, 12.0f * sx, 6.0f * sy)
        cubicTo(11.1f * sx, 6.0f * sy, 10.3f * sx, 6.1f * sy, 9.5f * sx, 6.3f * sy)
        close()
    }
    drawPath(path = clydePath, color = Color.White)

    // Ojos de Clyde
    drawOval(
        color = DiscordBrandBlurple,
        topLeft = Offset(7.2f * sx, 10.3f * sy),
        size = Size(3.2f * sx, 3.7f * sy),
    )
    drawOval(
        color = DiscordBrandBlurple,
        topLeft = Offset(13.6f * sx, 10.3f * sy),
        size = Size(3.2f * sx, 3.7f * sy),
    )
}

/**
 * WhatsApp: burbuja circular blanca con pico inferior izquierdo y auricular telefónico interior.
 */
private fun DrawScope.drawWhatsAppLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f
    val ringStroke = Stroke(
        width = 1.95f * sx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    // Aro del bocadillo con apertura inferior izquierda
    drawArc(
        color = Color.White,
        startAngle = 152f,
        sweepAngle = 324f,
        useCenter = false,
        topLeft = Offset(4.4f * sx, 3.8f * sy),
        size = Size(15.8f * sx, 15.8f * sy),
        style = ringStroke,
    )

    // Cola triangular inferior izquierda del bocadillo
    val tailPath = Path().apply {
        moveTo(5.3f * sx, 15.4f * sy)
        lineTo(3.9f * sx, 20.1f * sy)
        lineTo(8.8f * sx, 18.8f * sy)
    }
    drawPath(path = tailPath, color = Color.White, style = ringStroke)

    // Auricular de teléfono centrado dentro del bocadillo
    val handsetPath = Path().apply {
        moveTo(9.4f * sx, 7.8f * sy)
        lineTo(10.6f * sx, 8.0f * sy)
        lineTo(11.3f * sx, 9.8f * sy)
        lineTo(10.5f * sx, 10.7f * sy)
        cubicTo(
            11.0f * sx,
            11.8f * sy,
            12.1f * sx,
            12.9f * sy,
            13.2f * sx,
            13.4f * sy,
        )
        lineTo(14.1f * sx, 12.6f * sy)
        lineTo(15.9f * sx, 13.3f * sy)
        lineTo(16.1f * sx, 14.5f * sy)
        cubicTo(
            15.6f * sx,
            15.7f * sy,
            14.1f * sx,
            16.1f * sy,
            12.5f * sx,
            15.4f * sy,
        )
        cubicTo(
            10.5f * sx,
            14.6f * sy,
            9.3f * sx,
            13.4f * sy,
            8.5f * sx,
            11.4f * sy,
        )
        cubicTo(
            7.8f * sx,
            9.8f * sy,
            8.2f * sx,
            8.3f * sy,
            9.4f * sx,
            7.8f * sy,
        )
        close()
    }
    drawPath(path = handsetPath, color = Color.White)
}

/**
 * Solo.to: icono de eslabones enlazados + punto de hub que representa el portal unificado de enlaces.
 */
private fun DrawScope.drawSoloToLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f
    val stroke = Stroke(
        width = 2.15f * sx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    rotate(degrees = -45f, pivot = Offset(12.0f * sx, 12.0f * sy)) {
        // Eslabón izquierdo abierto
        val leftLink = Path().apply {
            moveTo(10.3f * sx, 9.0f * sy)
            lineTo(7.4f * sx, 9.0f * sy)
            cubicTo(
                5.3f * sx,
                9.0f * sy,
                4.0f * sx,
                10.3f * sy,
                4.0f * sx,
                12.0f * sy,
            )
            cubicTo(
                4.0f * sx,
                13.7f * sy,
                5.3f * sx,
                15.0f * sy,
                7.4f * sx,
                15.0f * sy,
            )
            lineTo(10.3f * sx, 15.0f * sy)
        }
        drawPath(path = leftLink, color = Color.White, style = stroke)

        // Eslabón derecho abierto
        val rightLink = Path().apply {
            moveTo(13.7f * sx, 9.0f * sy)
            lineTo(16.6f * sx, 9.0f * sy)
            cubicTo(
                18.7f * sx,
                9.0f * sy,
                20.0f * sx,
                10.3f * sy,
                20.0f * sx,
                12.0f * sy,
            )
            cubicTo(
                20.0f * sx,
                13.7f * sy,
                18.7f * sx,
                15.0f * sy,
                16.6f * sx,
                15.0f * sy,
            )
            lineTo(13.7f * sx, 15.0f * sy)
        }
        drawPath(path = rightLink, color = Color.White, style = stroke)

        // Puente central de unión
        drawLine(
            color = Color.White,
            start = Offset(9.0f * sx, 12.0f * sy),
            end = Offset(15.0f * sx, 12.0f * sy),
            strokeWidth = 2.15f * sx,
            cap = StrokeCap.Round,
        )
    }

    // Punto luminoso de hub en la esquina superior izquierda
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = 1.35f * sx,
        center = Offset(5.6f * sx, 5.6f * sy),
    )
}

/**
 * GitHub: silueta vectorial nítida del emblema Invertocat en blanco de alto contraste.
 */
private fun DrawScope.drawGitHubLogo() {
    val sx = size.width / 24f
    val sy = size.height / 24f

    val octocatPath = Path().apply {
        moveTo(12.0f * sx, 2.2f * sy)
        cubicTo(6.48f * sx, 2.2f * sy, 2.0f * sx, 6.68f * sy, 2.0f * sx, 12.2f * sy)
        cubicTo(2.0f * sx, 16.62f * sy, 4.86f * sx, 20.36f * sy, 8.84f * sx, 21.68f * sy)
        cubicTo(9.34f * sx, 21.77f * sy, 9.52f * sx, 21.46f * sy, 9.52f * sx, 21.2f * sy)
        cubicTo(9.52f * sx, 20.96f * sy, 9.51f * sx, 20.16f * sy, 9.51f * sx, 19.32f * sy)
        cubicTo(6.73f * sx, 19.92f * sy, 6.14f * sx, 18.14f * sy, 6.14f * sx, 18.14f * sy)
        cubicTo(5.68f * sx, 16.99f * sy, 5.03f * sx, 16.68f * sy, 5.03f * sx, 16.68f * sy)
        cubicTo(4.12f * sx, 16.06f * sy, 5.10f * sx, 16.07f * sy, 5.10f * sx, 16.07f * sy)
        cubicTo(6.10f * sx, 16.14f * sy, 6.63f * sx, 17.10f * sy, 6.63f * sx, 17.10f * sy)
        cubicTo(7.52f * sx, 18.63f * sy, 8.97f * sx, 18.19f * sy, 9.54f * sx, 17.93f * sy)
        cubicTo(9.63f * sx, 17.28f * sy, 9.89f * sx, 16.84f * sy, 10.18f * sx, 16.59f * sy)
        cubicTo(7.96f * sx, 16.34f * sy, 5.62f * sx, 15.48f * sy, 5.62f * sx, 11.64f * sy)
        cubicTo(5.62f * sx, 10.55f * sy, 6.01f * sx, 9.66f * sy, 6.65f * sx, 8.96f * sy)
        cubicTo(6.55f * sx, 8.71f * sy, 6.20f * sx, 7.68f * sy, 6.75f * sx, 6.30f * sy)
        cubicTo(6.75f * sx, 6.30f * sy, 7.59f * sx, 6.03f * sy, 9.50f * sx, 7.32f * sy)
        cubicTo(10.30f * sx, 7.10f * sy, 11.15f * sx, 6.99f * sy, 12.0f * sx, 6.99f * sy)
        cubicTo(12.85f * sx, 6.99f * sy, 13.70f * sx, 7.10f * sy, 14.50f * sx, 7.32f * sy)
        cubicTo(16.41f * sx, 6.03f * sy, 17.25f * sx, 6.30f * sy, 17.25f * sx, 6.30f * sy)
        cubicTo(17.80f * sx, 7.68f * sy, 17.45f * sx, 8.71f * sy, 17.35f * sx, 8.96f * sy)
        cubicTo(17.99f * sx, 9.66f * sy, 18.38f * sx, 10.55f * sy, 18.38f * sx, 11.64f * sy)
        cubicTo(18.38f * sx, 15.49f * sy, 16.04f * sx, 16.34f * sy, 13.81f * sx, 16.58f * sy)
        cubicTo(14.17f * sx, 16.89f * sy, 14.49f * sx, 17.50f * sy, 14.49f * sx, 18.43f * sy)
        cubicTo(14.49f * sx, 19.77f * sy, 14.48f * sx, 20.85f * sy, 14.48f * sx, 21.20f * sy)
        cubicTo(14.48f * sx, 21.46f * sy, 14.66f * sx, 21.78f * sy, 15.17f * sx, 21.68f * sy)
        cubicTo(19.14f * sx, 20.36f * sy, 22.0f * sx, 16.62f * sy, 22.0f * sx, 12.2f * sy)
        cubicTo(22.0f * sx, 6.68f * sy, 17.52f * sx, 2.2f * sy, 12.0f * sx, 2.2f * sy)
        close()
    }
    drawPath(path = octocatPath, color = Color.White)
}
