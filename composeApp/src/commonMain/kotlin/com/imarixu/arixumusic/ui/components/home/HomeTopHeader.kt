package com.imarixu.arixumusic.ui.components.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.about.TwitchPurple
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Cabecera superior de Inicio:
 * - Saludo dinámico grande y negrita a la izquierda.
 * - Botón rápido de alternancia Modo Oscuro / Modo Claro.
 * - Menú desplegable (`DropdownMenu`) con Recientes, Modo claro/oscuro, Configuración y privacidad y Actualizar catálogo.
 */
@Composable
fun HomeTopHeader(
    greeting: String,
    isDarkTheme: Boolean,
    recentsCount: Int,
    onToggleTheme: () -> Unit,
    onOpenRecents: () -> Unit,
    onOpenAboutImArixu: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onRefreshCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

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

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Botón rápido para alternar entre modo oscuro y modo claro en 1 toque
            Surface(
                shape = CircleShape,
                color = ArixuColors.SurfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                modifier = Modifier.size(38.dp),
            ) {
                IconButton(onClick = onToggleTheme) {
                    Icon(
                        imageVector = if (isDarkTheme) ArixuIcons.Sun else ArixuIcons.Moon,
                        contentDescription = if (isDarkTheme) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                        tint = ArixuColors.TextPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            // Botón de menú desplegable
            Box {
                Surface(
                    shape = CircleShape,
                    color = ArixuColors.SurfaceElevated.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                    modifier = Modifier.size(38.dp),
                ) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = ArixuIcons.Settings,
                            contentDescription = "Abrir menú de ArixuMusic",
                            tint = ArixuColors.TextPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = ArixuColors.SurfaceElevated,
                ) {
                    DropdownMenuItem(
                        text = {
                            val label = if (recentsCount > 0) "Recientes ($recentsCount)" else "Recientes"
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = ArixuColors.TextPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ArixuIcons.History,
                                contentDescription = null,
                                tint = ArixuColors.TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenRecents()
                        },
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isDarkTheme) "Modo claro" else "Modo oscuro",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ArixuColors.TextPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isDarkTheme) ArixuIcons.Sun else ArixuIcons.Moon,
                                contentDescription = null,
                                tint = ArixuColors.AccentActive,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleTheme()
                        },
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Acerca de",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ArixuColors.TextPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ArixuIcons.Sparkles,
                                contentDescription = null,
                                tint = TwitchPurple,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenAboutImArixu()
                        },
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Configuración y privacidad",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ArixuColors.TextPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ArixuIcons.Shield,
                                contentDescription = null,
                                tint = ArixuColors.TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenSettings()
                        },
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Información y legal",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ArixuColors.TextPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ArixuIcons.Info,
                                contentDescription = null,
                                tint = ArixuColors.TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenInfo()
                        },
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Desarrollador",
                                style = MaterialTheme.typography.bodyLarge,
                                color = ArixuColors.TextPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ArixuIcons.Code,
                                contentDescription = null,
                                tint = ArixuColors.TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenDeveloper()
                        },
                    )

                    HorizontalDivider(color = ArixuColors.BorderSubtle)

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Actualizar catálogo",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArixuColors.TextSecondary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ArixuIcons.Refresh,
                                contentDescription = null,
                                tint = ArixuColors.TextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRefreshCatalog()
                        },
                    )
                }
            }
        }
    }
}
