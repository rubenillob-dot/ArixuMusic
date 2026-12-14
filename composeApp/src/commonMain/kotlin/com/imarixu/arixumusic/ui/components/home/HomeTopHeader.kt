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
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Cabecera superior de Inicio:
 * muestra el saludo dinámico a la izquierda reservando espacio a la derecha para los
 * botones fijos de tema claro/oscuro y ajustes (`FloatingTopActions`).
 */
@Composable
fun HomeTopHeader(
    greeting: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(end = 108.dp),
        horizontalArrangement = Arrangement.Start,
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
    }
}
