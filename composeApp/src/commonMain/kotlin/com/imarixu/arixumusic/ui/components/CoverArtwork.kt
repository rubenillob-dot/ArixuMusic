package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.LocalDataSaverMode
import kotlin.math.roundToInt

/**
 * Portada visual reutilizable acentuada por la Era actual con carga remota real vía Coil 3:
 * - Renderiza instantáneamente el fondo estilizado de la Era (sin parpadeos ni huecos en blanco).
 * - Superpone la carátula remota downsampled al tamaño exacto en píxeles (`sizePx`) con caché
 *   de memoria/disco y fallback limpio si la conexión es lenta, offline o la URL falla.
 */
@Composable
fun CoverArtwork(
    title: String,
    accentColor: Color,
    size: Dp,
    coverUrl: String? = null,
    cornerRadius: Dp = 14.dp,
    isPlayingIndicator: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val surfaceElevated = ArixuColors.SurfaceElevated
    val gradientBrush = remember(accentColor, surfaceElevated) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.30f),
                surfaceElevated,
            ),
        )
    }
    val borderColor = remember(accentColor) { accentColor.copy(alpha = 0.45f) }
    val monogram = remember(title) {
        title
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "AM" }
    }

    val platformContext = LocalPlatformContext.current
    val density = LocalDensity.current
    val dataSaverMode = LocalDataSaverMode.current
    val targetPx = remember(size, density, dataSaverMode) {
        val rawPx = with(density) { size.toPx().roundToInt().coerceAtLeast(64) }
        // Agrupa tamaños en 3 niveles para maximizar aciertos de caché entre Inicio, Explorar, Biblioteca y MiniPlayer
        val bucketPx = when {
            rawPx <= 192 -> 192
            rawPx <= 420 -> 384
            else -> 640
        }
        if (dataSaverMode) (bucketPx / 2).coerceAtLeast(96) else bucketPx
    }
    val validUrl = remember(coverUrl) {
        UrlSecurityValidator.sanitizeMediaUrl(coverUrl)
    }
    val imageRequest = remember(validUrl, targetPx, platformContext, dataSaverMode) {
        validUrl?.let { url ->
            ImageRequest.Builder(platformContext)
                .data(url)
                .size(targetPx, targetPx)
                .memoryCacheKey("$url#$targetPx")
                .diskCacheKey(url)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(if (dataSaverMode) 0 else 120)
                .build()
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush = gradientBrush)
            .border(width = 1.dp, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        // Fallback inmediato y sin red visible mientras carga o si la carátula falla
        Box(
            modifier = Modifier
                .size(size * 0.62f)
                .clip(CircleShape)
                .background(ArixuColors.Background.copy(alpha = 0.32f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (size >= 96.dp) {
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = ArixuColors.TextPrimary,
                )
            } else {
                Icon(
                    imageVector = ArixuIcons.MusicNote,
                    contentDescription = null,
                    tint = ArixuColors.TextPrimary.copy(alpha = 0.92f),
                    modifier = Modifier.size(size * 0.36f),
                )
            }
        }

        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = "Portada de $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
            )
        }

        if (isPlayingIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .border(1.5.dp, ArixuColors.Background, CircleShape),
            )
        }
    }
}

/** Formatea una duración en segundos como `m:ss`. */
fun formatTimeSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    val paddedSeconds = if (seconds < 10) "0$seconds" else seconds.toString()
    return "$minutes:$paddedSeconds"
}
