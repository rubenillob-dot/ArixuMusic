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
import androidx.compose.foundation.layout.width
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
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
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
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArixuColors.Background.copy(alpha = 0.98f),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = ArixuColors.BorderSubtle)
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
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(2.dp)
                                    .clip(NavActiveIndicatorShape)
                                    .background(if (isSelected) accentColor else Color.Transparent),
                            )
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp),
                            )
                            val tabLabel = when (tab) {
                                MainTab.HOME -> strings.tabHome
                                MainTab.EXPLORE -> strings.tabExplore
                                MainTab.LIBRARY -> strings.tabLibrary
                            }
                            Text(
                                text = tabLabel,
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
