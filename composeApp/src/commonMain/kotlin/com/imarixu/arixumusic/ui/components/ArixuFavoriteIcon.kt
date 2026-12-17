package com.imarixu.arixumusic.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import arixumusic.composeapp.generated.resources.Res
import arixumusic.composeapp.generated.resources.arixu_mascot
import com.imarixu.arixumusic.ui.theme.ArixuColors
import org.jetbrains.compose.resources.painterResource

private val InactiveMascotColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0.08f)
    },
)

private val FavoriteScaleSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium,
)

private val FavoritesSoftGlowBrush: Brush = Brush.radialGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.24f),
        Color.Transparent,
    ),
)

/**
 * Imagen compartida multiplataforma del recorte limpio de Arixu (sin fondo negro),
 * servida desde Compose Multiplatform Resources (`Res.drawable.arixu_mascot`) para
 * Android, Android Studio Previews y Web (JS / WasmJS).
 */
@Composable
fun ArixuMascotImage(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    Image(
        painter = painterResource(Res.drawable.arixu_mascot),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        alpha = alpha,
        colorFilter = colorFilter,
        modifier = modifier,
    )
}

/**
 * Icono de acción Favoritos con la figura recortada de Arixu:
 * - **Activo (`isFavorite = true`):** Arixu a todo color con sutil halo y anillo de acento + ligera escala.
 * - **Inactivo (`isFavorite = false`):** Arixu desaturada y atenuada para distinguir el estado al instante
 *   tanto en modo oscuro como en modo claro.
 */
@Composable
fun ArixuFavoriteIcon(
    isFavorite: Boolean,
    size: Dp = 28.dp,
    activeAccentColor: Color = ArixuColors.AccentActive,
    contentDescription: String = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.06f else 1f,
        animationSpec = FavoriteScaleSpring,
        label = "ArixuFavoriteScale",
    )

    val containerBg = if (isFavorite) {
        activeAccentColor.copy(alpha = if (isDark) 0.24f else 0.16f)
    } else {
        Color.Transparent
    }
    val containerBorder = if (isFavorite) {
        BorderStroke(1.25.dp, activeAccentColor.copy(alpha = if (isDark) 0.88f else 0.80f))
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (scale != 1f) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                },
            )
            .clip(CircleShape)
            .background(containerBg)
            .then(
                if (containerBorder != null) {
                    Modifier.border(border = containerBorder, shape = CircleShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        ArixuMascotImage(
            contentDescription = contentDescription,
            alpha = if (isFavorite) 1f else if (isDark) 0.50f else 0.44f,
            colorFilter = if (isFavorite) null else InactiveMascotColorFilter,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFavorite) 2.dp else 2.5.dp),
        )
    }
}

/**
 * Portada/insignia reutilizable de "Tus Favoritos" que enmarca el recorte limpio de Arixu
 * sobre un degradado comunitario de alto contraste (válido en modo oscuro y claro), usada
 * en la cuadrícula rápida de Inicio y en la tarjeta destacada de Biblioteca.
 */
@Composable
fun ArixuFavoritesArtworkBox(
    size: Dp,
    cornerRadius: Dp = 0.dp,
    contentDescription: String? = "Tus Favoritos",
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val backgroundBrush = remember(isDark) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0xFF4222B8),
                    Color(0xFF7D3FF2),
                    Color(0xFFC084FC),
                )
            } else {
                listOf(
                    Color(0xFF5634D9),
                    Color(0xFF8B5CF6),
                    Color(0xFFC084FC),
                )
            },
        )
    }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush = backgroundBrush),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = FavoritesSoftGlowBrush),
        )
        ArixuMascotImage(
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 3.dp),
        )
    }
}
