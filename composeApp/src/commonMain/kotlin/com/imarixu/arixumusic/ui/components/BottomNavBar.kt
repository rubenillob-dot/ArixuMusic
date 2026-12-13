package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val NavItemShape = RoundedCornerShape(10.dp)
private val NavActiveIndicatorShape = RoundedCornerShape(999.dp)

/**
 * Barra de navegación inferior de ArixuMusic con 3 pestañas (`Inicio`, `Explorar`, `Biblioteca`)
 * e indicador activo en morado claro.
 */
@Composable
fun BottomNavBar(
    selectedTab: MainTab,
    accentColor: Color,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArixuColors.Background.copy(alpha = 0.96f),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = ArixuColors.BorderSubtle.copy(alpha = 0.55f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val isDark = ArixuColors.IsDark
                    val icon = when (tab) {
                        MainTab.HOME -> ArixuIcons.Home
                        MainTab.EXPLORE -> ArixuIcons.Search
                        MainTab.LIBRARY -> ArixuIcons.Library
                    }
                    val contentColor = if (isSelected) accentColor else ArixuColors.TextMuted

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(NavItemShape)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                onClick = { onSelectTab(tab) },
                            )
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(NavActiveIndicatorShape)
                                    .background(
                                        if (isSelected) {
                                            accentColor.copy(alpha = if (isDark) 0.18f else 0.14f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .padding(horizontal = 14.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}
