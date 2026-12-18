package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import arixumusic.composeapp.generated.resources.Res
import arixumusic.composeapp.generated.resources.arixumusic_logo_dark
import arixumusic.composeapp.generated.resources.arixumusic_logo_light
import com.imarixu.arixumusic.ui.theme.ArixuColors
import org.jetbrains.compose.resources.painterResource

/**
 * Insignia oficial del logotipo de **ArixuMusic** adaptada automáticamente al tema oscuro o claro,
 * enmarcada con esquinas suaves, borde fino de 1 dp y elevación sutil opcional.
 */
@Composable
fun ArixuBrandLogo(
    size: Dp,
    cornerRadius: Dp = (size * 0.28f),
    elevated: Boolean = false,
    accentBorder: Boolean = false,
    forceDark: Boolean? = null,
    contentDescription: String? = "Logo de ArixuMusic",
    modifier: Modifier = Modifier,
) {
    val isDark = forceDark ?: ArixuColors.IsDark
    val logoDrawable = if (isDark) Res.drawable.arixumusic_logo_dark else Res.drawable.arixumusic_logo_light
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = when {
        accentBorder -> ArixuColors.AccentActive.copy(alpha = if (isDark) 0.42f else 0.28f)
        isDark -> Color.White.copy(alpha = 0.14f)
        else -> ArixuColors.BorderSubtle
    }

    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = if (isDark) Color(0xFF14151B) else Color(0xFFF3F4F8),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = when {
            !elevated -> 0.dp
            isDark -> 6.dp
            else -> 3.dp
        },
    ) {
        Image(
            painter = painterResource(logoDrawable),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
