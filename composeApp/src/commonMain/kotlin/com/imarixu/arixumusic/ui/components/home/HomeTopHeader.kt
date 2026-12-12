package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Cabecera superior de Inicio estilo Spotify Dark:
 * saludo dinámico en tipografía grande y negrita a la izquierda + icono discreto de ajustes/info a la derecha.
 */
@Composable
fun HomeTopHeader(
    greeting: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineLarge,
                color = ArixuColors.TextPrimary,
            )
        }

        Surface(
            shape = CircleShape,
            color = ArixuColors.SurfaceElevated.copy(alpha = 0.72f),
            modifier = Modifier.size(38.dp),
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = ArixuIcons.Settings,
                    contentDescription = "Ajustes e información de ArixuMusic",
                    tint = ArixuColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
