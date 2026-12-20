package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
import com.imarixu.arixumusic.ui.components.about.TwitchPurple
import com.imarixu.arixumusic.ui.navigation.ArixuOverlayRoute
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Visibilidad de las acciones superiores fijas según la vista activa:
 * - En la vista principal (`MainTab.HOME` sin overlay): botón de tema claro/oscuro + botón de ajustes.
 * - En el resto de vistas con catálogo cargado: únicamente el botón de ajustes.
 */
@Immutable
data class FloatingTopActionsVisibility(
    val showSettingsButton: Boolean,
    val showThemeToggle: Boolean,
)

enum class ThemeToggleIconKind {
    MOON,
    SUN,
}

@Immutable
data class ThemeTogglePresentation(
    val iconKind: ThemeToggleIconKind,
    val tooltipText: String,
    val contentDescription: String,
)

fun resolveFloatingTopActionsVisibility(
    isCatalogReady: Boolean,
    selectedTab: MainTab,
    activeOverlay: ArixuOverlayRoute?,
): FloatingTopActionsVisibility {
    if (!isCatalogReady) {
        return FloatingTopActionsVisibility(
            showSettingsButton = false,
            showThemeToggle = false,
        )
    }
    val isHomeMainView = activeOverlay == null && selectedTab == MainTab.HOME
    return FloatingTopActionsVisibility(
        showSettingsButton = true,
        showThemeToggle = isHomeMainView,
    )
}

/**
 * Resuelve el icono, tooltip y `contentDescription` del botón rápido de tema:
 * - En tema oscuro (`isDarkTheme = true`): muestra **luna** (estado oscuro activo) indicando el cambio a modo claro.
 * - En tema claro (`isDarkTheme = false`): muestra **sol** (estado claro activo) indicando el cambio a modo oscuro.
 */
fun resolveThemeTogglePresentation(isDarkTheme: Boolean): ThemeTogglePresentation =
    if (isDarkTheme) {
        ThemeTogglePresentation(
            iconKind = ThemeToggleIconKind.MOON,
            tooltipText = "Tema oscuro activo · Cambiar a claro",
            contentDescription = "Tema oscuro activo. Pulsar para cambiar a modo claro",
        )
    } else {
        ThemeTogglePresentation(
            iconKind = ThemeToggleIconKind.SUN,
            tooltipText = "Tema claro activo · Cambiar a oscuro",
            contentDescription = "Tema claro activo. Pulsar para cambiar a modo oscuro",
        )
    }

/**
 * Cápsula fija de acciones superiores anclada en la esquina superior derecha sobre el contenido desplazable:
 * - Botón rápido de modo claro/oscuro (visible únicamente en la pantalla principal).
 * - Botón de ajustes con menú desplegable persistente (visible en la principal y en el resto de vistas).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingTopActions(
    showThemeToggle: Boolean,
    isDarkTheme: Boolean,
    recentsCount: Int,
    onToggleTheme: () -> Unit,
    onOpenRecents: () -> Unit,
    onOpenAboutImArixu: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onOpenDailyMoodCheckIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val themePresentation = remember(isDarkTheme) {
        resolveThemeTogglePresentation(isDarkTheme = isDarkTheme)
    }
    val themeIcon = when (themePresentation.iconKind) {
        ThemeToggleIconKind.MOON -> ArixuIcons.Moon
        ThemeToggleIconKind.SUN -> ArixuIcons.Sun
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = ArixuColors.SurfaceElevated.copy(alpha = if (isDarkTheme) 0.94f else 0.96f),
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
        shadowElevation = if (isDarkTheme) 6.dp else 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showThemeToggle) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Below,
                    ),
                    tooltip = {
                        PlainTooltip(
                            containerColor = ArixuColors.SurfaceHighlight,
                            contentColor = ArixuColors.TextPrimary,
                        ) {
                            Text(
                                text = themePresentation.tooltipText,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = themeIcon,
                            contentDescription = themePresentation.contentDescription,
                            tint = ArixuColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(ArixuColors.BorderSubtle.copy(alpha = 0.85f)),
                )
            }

            Box {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Below,
                    ),
                    tooltip = {
                        PlainTooltip(
                            containerColor = ArixuColors.SurfaceHighlight,
                            contentColor = ArixuColors.TextPrimary,
                        ) {
                            Text(
                                text = "Menú y ajustes",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Settings,
                            contentDescription = "Abrir menú y ajustes de ArixuMusic",
                            tint = ArixuColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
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
                            val label = if (recentsCount > 0) "${strings.menuRecents} ($recentsCount)" else strings.menuRecents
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
                                text = if (isDarkTheme) strings.menuSwitchToLight else strings.menuSwitchToDark,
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

                    onOpenDailyMoodCheckIn?.let { openMood ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Check-in de ánimo",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ArixuColors.TextPrimary,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = ArixuIcons.Sparkles,
                                    contentDescription = null,
                                    tint = ArixuColors.AccentActive,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                openMood()
                            },
                        )
                    }

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = strings.menuAbout,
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
                                text = strings.menuSettings,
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
                                text = strings.menuInfoLegal,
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
                                text = strings.menuDeveloper,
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
                                text = strings.menuRefreshCatalog,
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
