package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.ui.components.ArixuBrandLogo
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Cabecera editorial superior de Inicio:
 * combina el logotipo oficial de ArixuMusic a la izquierda de la marca con el saludo dinámico,
 * reservando espacio a la derecha para la cápsula fija de tema y ajustes (`FloatingTopActions`).
 */
@Composable
fun HomeTopHeader(
    greeting: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(end = 108.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ArixuBrandLogo(
                    size = 24.dp,
                    cornerRadius = 7.dp,
                    accentBorder = true,
                    contentDescription = "ArixuMusic",
                )
                Text(
                    text = "ARIXUMUSIC",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                )
            }
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineLarge.copy(
                    letterSpacing = (-0.6).sp,
                ),
                color = ArixuColors.TextPrimary,
            )
        }
    }
}
