package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Cabecera editorial superior de Inicio:
 * combina una etiqueta comunitaria sobria con el saludo dinámico, reservando espacio
 * a la derecha para la cápsula fija de tema y ajustes (`FloatingTopActions`).
 */
@Composable
fun HomeTopHeader(
    greeting: String,
    totalTracksCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    val kicker = if (totalTracksCount > 0) {
        "ARIXUMUSIC · ARCHIVO DEL DIRECTO ($totalTracksCount)"
    } else {
        "ARIXUMUSIC · ARCHIVO DEL DIRECTO"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .padding(end = 108.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(ArixuColors.AccentActive),
                )
                Text(
                    text = kicker,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.TextMuted,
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
