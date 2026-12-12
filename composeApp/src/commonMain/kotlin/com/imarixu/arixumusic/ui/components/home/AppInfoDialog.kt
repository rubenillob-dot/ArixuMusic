package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.state.CatalogUiModel
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Diálogo discreto de ajustes e información del catálogo accesible desde la cabecera de Inicio.
 */
@Composable
fun AppInfoDialog(
    catalogUi: CatalogUiModel,
    onRefreshCatalog: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ArixuColors.SurfaceElevated,
            border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "ArixuMusic",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ArixuColors.TextPrimary,
                        )
                        Text(
                            text = "Comunidad oficial de ImArixu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextSecondary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = ArixuIcons.Close,
                            contentDescription = "Cerrar",
                            tint = ArixuColors.TextSecondary,
                        )
                    }
                }

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatBadge(label = "Temazos", value = "${catalogUi.catalog.tracks.size}")
                    StatBadge(label = "Playlists", value = "${catalogUi.catalog.playlists.size}")
                    StatBadge(label = "Eras", value = "${catalogUi.catalog.eras.size}")
                    StatBadge(label = "Versión", value = "v${catalogUi.catalog.version}")
                }

                Text(
                    text = "Streaming directo desde Supabase Storage y sincronización automática con el catálogo comunitario.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            onRefreshCatalog()
                            onDismiss()
                        },
                    shape = RoundedCornerShape(999.dp),
                    color = ArixuColors.AccentDefault,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Refresh,
                            contentDescription = null,
                            tint = Color(0xFF07170C),
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Actualizar catálogo ahora",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF07170C),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ArixuColors.SurfaceHighlight)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = ArixuColors.TextPrimary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = ArixuColors.TextSecondary,
        )
    }
}
