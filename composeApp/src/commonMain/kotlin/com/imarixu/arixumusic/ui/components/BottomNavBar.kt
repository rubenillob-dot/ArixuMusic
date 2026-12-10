package com.imarixu.arixumusic.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.navigation.MainTab
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val NavItemShape = RoundedCornerShape(12.dp)
private val NavIndicatorShape = RoundedCornerShape(999.dp)

/**
 * Barra de navegación inferior minimalista con las 3 pestañas principales.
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
        color = ArixuColors.Surface,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = ArixuColors.BorderSubtle.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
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
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(NavIndicatorShape)
                                    .background(
                                        if (isSelected) accentColor.copy(alpha = 0.16f) else Color.Transparent,
                                    )
                                    .padding(horizontal = 14.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}
