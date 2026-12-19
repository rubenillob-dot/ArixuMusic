package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.LocalDataSaverMode

/**
 * Fondo envolvente a pantalla completa para el reproductor:
 * - Muestra la portada del temazo (`coverUrl`) a pantalla completa (`ContentScale.Crop`)
 *   con degradado de la Era como respaldo inmediato.
 * - Superpone una viñeta y degradado oscuro sutilmente tintado con `accentColor` para
 *   garantizar máximo contraste en título, letras y controles tanto en modo oscuro como claro.
 */
@Composable
fun PlayerBackdrop(
    coverUrl: String?,
    accentColor: Color,
    isLyricsMode: Boolean,
    appIsDarkTheme: Boolean,
    isSideways: Boolean = false,
    themeBaseBackground: Color = if (appIsDarkTheme) ArixuColors.Background else Color(0xFF12131A),
    modifier: Modifier = Modifier,
) {
    val platformContext = LocalPlatformContext.current
    val dataSaverMode = LocalDataSaverMode.current
    val validUrl = remember(coverUrl) {
        UrlSecurityValidator.sanitizeMediaUrl(coverUrl)
    }
    val imageRequest = remember(validUrl, platformContext, dataSaverMode) {
        validUrl?.let { url ->
            val maxDim = if (dataSaverMode) 360 else 720
            ImageRequest.Builder(platformContext)
                .data(url)
                .size(maxDim, maxDim)
                .memoryCacheKey("$url#backdrop-$maxDim")
                .diskCacheKey(url)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(!dataSaverMode)
                .build()
        }
    }

    val baseFallbackBrush = remember(accentColor) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(Color(0xFF181822), accentColor, 0.36f),
                lerp(Color(0xFF101016), accentColor, 0.16f),
                Color(0xFF0A0A0E),
            ),
        )
    }

    val scrimBrush = remember(accentColor, isLyricsMode, appIsDarkTheme, isSideways, themeBaseBackground) {
        val baseDark = if (appIsDarkTheme) themeBaseBackground else Color(0xFF12131A)
        val tintedMid = lerp(baseDark, accentColor, 0.14f)
        when {
            isSideways -> {
                // En horizontal / Sideways creamos un degradado diagonal/horizontal que deja respirar
                // la portada a la izquierda y garantiza alto contraste sobre el panel de letras a la derecha.
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to baseDark.copy(alpha = 0.70f),
                        0.44f to tintedMid.copy(alpha = 0.82f),
                        1.0f to baseDark.copy(alpha = 0.94f),
                    ),
                )
            }
            isLyricsMode -> {
                // En modo letra vertical oscurecemos algo más el centro para máxima legibilidad al cantar
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to baseDark.copy(alpha = 0.78f),
                        0.45f to tintedMid.copy(alpha = 0.84f),
                        1.0f to baseDark.copy(alpha = 0.95f),
                    ),
                )
            }
            else -> {
                // En modo reproductor vertical dejamos respirar la portada arriba y aseguramos alto contraste abajo
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to baseDark.copy(alpha = 0.42f),
                        0.38f to tintedMid.copy(alpha = 0.34f),
                        0.68f to tintedMid.copy(alpha = 0.78f),
                        1.0f to baseDark.copy(alpha = 0.96f),
                    ),
                )
            }
        }
    }

    val radialVignette = remember(accentColor) {
        Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF07070A).copy(alpha = 0.45f),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = baseFallbackBrush),
    ) {
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Viñeta lateral + degradado vertical de alto contraste
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = radialVignette),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = scrimBrush),
        )
    }
}
