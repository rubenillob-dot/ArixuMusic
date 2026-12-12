package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val NavItemShape = RoundedCornerShape(10.dp)

/**
 * Barra de navegación inferior oscura estilo Spotify con 3 pestañas (`Inicio`, `Explorar`, `Biblioteca`).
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
                    val icon = when (tab) {
                        MainTab.HOME -> ArixuIcons.Home
                        MainTab.EXPLORE -> ArixuIcons.Search
                        MainTab.LIBRARY -> ArixuIcons.Library
                    }
                    val contentColor = if (isSelected) ArixuColors.TextPrimary else ArixuColors.TextMuted

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(NavItemShape)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) accentColor else contentColor,
                                modifier = Modifier.size(22.dp),
                            )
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
