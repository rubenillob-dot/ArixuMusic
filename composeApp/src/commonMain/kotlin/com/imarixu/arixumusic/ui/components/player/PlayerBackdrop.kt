package com.imarixu.arixumusic.ui.components.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.imarixu.arixumusic.core.security.UrlSecurityValidator
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.LocalDataSaverMode

/**
 * Fondo orgánico y reactivo a la portada del temazo:
 * - Usa la portada con desenfoque ambiental suave (y degradado multicapa inmediato como base)
 *   para bañar la pantalla en la atmósfera cromática de la canción sin ruido visual.
 * - Combina blooms radiales derivados de `accentColor` (Era) y del tema activo de ArixuMusic,
 *   junto con una viñeta de alto contraste para que títulos, cápsulas y letras se lean nítidos
 *   tanto en modo vertical (Portada/Vinilo/Letras) como en horizontal (Sideways).
 */
@Composable
fun PlayerBackdrop(
    coverUrl: String?,
    accentColor: Color,
    isLyricsMode: Boolean,
    appIsDarkTheme: Boolean,
    isSideways: Boolean = false,
    isVinylMode: Boolean = false,
    themeBaseBackground: Color = if (appIsDarkTheme) ArixuColors.Background else Color(0xFF12131A),
    modifier: Modifier = Modifier,
) {
    val platformContext = LocalPlatformContext.current
    val dataSaverMode = LocalDataSaverMode.current
    val themeAccent = ArixuColors.AccentActive
    val validUrl = remember(coverUrl) {
        UrlSecurityValidator.sanitizeMediaUrl(coverUrl)
    }
    val imageRequest = remember(validUrl, platformContext, dataSaverMode) {
        validUrl?.let { url ->
            val maxDim = if (dataSaverMode) 240 else 480
            ImageRequest.Builder(platformContext)
                .data(url)
                .size(maxDim, maxDim)
                .memoryCacheKey("$url#ambient-$maxDim")
                .diskCacheKey(url)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(!dataSaverMode)
                .build()
        }
    }

    val baseDark = remember(appIsDarkTheme, themeBaseBackground) {
        if (appIsDarkTheme) themeBaseBackground else Color(0xFF11121A)
    }

    val baseGradientBrush = remember(accentColor, themeAccent, baseDark) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(baseDark, accentColor, 0.34f),
                lerp(baseDark, lerp(accentColor, themeAccent, 0.35f), 0.18f),
                baseDark,
            ),
        )
    }

    val coverImageAlpha = when {
        isLyricsMode && !isSideways -> 0.28f
        isVinylMode -> 0.36f
        isSideways -> 0.34f
        else -> 0.44f
    }

    val scrimBrush = remember(accentColor, isLyricsMode, isVinylMode, isSideways, baseDark) {
        val tintedMid = lerp(baseDark, accentColor, 0.16f)
        when {
            isSideways -> {
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to baseDark.copy(alpha = 0.56f),
                        0.45f to tintedMid.copy(alpha = 0.72f),
                        1.0f to baseDark.copy(alpha = 0.90f),
                    ),
                )
            }
            isLyricsMode -> {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to baseDark.copy(alpha = 0.72f),
                        0.48f to tintedMid.copy(alpha = 0.80f),
                        1.0f to baseDark.copy(alpha = 0.94f),
                    ),
                )
            }
            isVinylMode -> {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to tintedMid.copy(alpha = 0.36f),
                        0.42f to tintedMid.copy(alpha = 0.56f),
                        0.76f to baseDark.copy(alpha = 0.84f),
                        1.0f to baseDark.copy(alpha = 0.95f),
                    ),
                )
            }
            else -> {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to baseDark.copy(alpha = 0.42f),
                        0.44f to tintedMid.copy(alpha = 0.54f),
                        0.76f to baseDark.copy(alpha = 0.84f),
                        1.0f to baseDark.copy(alpha = 0.95f),
                    ),
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = baseGradientBrush),
    ) {
        // Portada suavizada ambientalmente (reactiva al color real de cada carátula)
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (dataSaverMode) Modifier else Modifier.blur(42.dp))
                    .alpha(coverImageAlpha),
            )
        }

        // Blooms orgánicos suaves (cálido/Era en zona de portada + eco sutil del tema activo)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val primaryCenter = if (isSideways) {
                Offset(size.width * 0.24f, size.height * 0.45f)
            } else {
                Offset(size.width * 0.50f, size.height * 0.22f)
            }
            val secondaryCenter = if (isSideways) {
                Offset(size.width * 0.82f, size.height * 0.80f)
            } else {
                Offset(size.width * 0.16f, size.height * 0.72f)
            }
            val primaryRadius = size.maxDimension * 0.68f
            val secondaryRadius = size.maxDimension * 0.52f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.26f),
                        accentColor.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = primaryCenter,
                    radius = primaryRadius,
                ),
                radius = primaryRadius,
                center = primaryCenter,
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        themeAccent.copy(alpha = 0.15f),
                        Color.Transparent,
                    ),
                    center = secondaryCenter,
                    radius = secondaryRadius,
                ),
                radius = secondaryRadius,
                center = secondaryCenter,
            )
        }

        // Velo de legibilidad direccional + viñeta suave
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = scrimBrush),
        )
    }
}
