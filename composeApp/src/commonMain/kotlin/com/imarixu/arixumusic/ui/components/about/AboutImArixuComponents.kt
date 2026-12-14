package com.imarixu.arixumusic.ui.components.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.core.ImArixuLinks
import com.imarixu.arixumusic.core.SocialLinkItem
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors

val TwitchPurple = Color(0xFF9146FF)
private val TwitchDeep = Color(0xFF6441A5)
private val CardShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(999.dp)

/**
 * Cabecera visual ambientada en el canal de Twitch de ImArixu con acentos morados,
 * etiquetas de identidad y acceso directo a los directos.
 */
@Composable
fun ImArixuTwitchHeroCard(
    onOpenTwitch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val surfaceColor = ArixuColors.Surface
    val heroBrush = remember(isDark, surfaceColor) {
        Brush.linearGradient(
            colors = listOf(
                TwitchPurple.copy(alpha = if (isDark) 0.42f else 0.18f),
                ArixuColors.AccentCommunity.copy(alpha = if (isDark) 0.22f else 0.10f),
                surfaceColor,
            ),
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, TwitchPurple.copy(alpha = if (isDark) 0.55f else 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = heroBrush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Emblema circular estilo Twitch
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(TwitchPurple, ArixuColors.AccentCommunity),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "IA",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = PillShape,
                            color = TwitchPurple,
                        ) {
                            Text(
                                text = "TWITCH",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = ImArixuLinks.STREAMER_LOCATION,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArixuColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = ImArixuLinks.STREAMER_HANDLE,
                        style = MaterialTheme.typography.headlineLarge,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "${ImArixuLinks.STREAMER_NAME} · Comunidad ${ImArixuLinks.COMMUNITY_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(PillShape)
                    .clickable(onClick = onOpenTwitch),
                shape = PillShape,
                color = TwitchPurple,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 11.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ArixuIcons.Play,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ver canal de Twitch (twitch.tv/imarixu)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

/**
 * Tarjeta editorial presentando a ImArixu, su comunidad Arixulitos y el origen de ArixuMusic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutStreamerBioCard(
    modifier: Modifier = Modifier,
) {
    val tags = remember {
        listOf("Fortnite", "Gaming", "Fitness", "Arixulitos", "Copas & Eventos", "Dinámicas del Chat")
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TwitchPurple.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ArixuIcons.Sparkles,
                        contentDescription = null,
                        tint = TwitchPurple,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column {
                    Text(
                        text = "Sobre ImArixu y el canal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "De los directos de Twitch a la música de la comunidad",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }

            Text(
                text = "ImArixu —Ariadna, «Ari» para su comunidad— es creadora de contenido desde Alicante (España). Apasionada del fitness y los videojuegos desde pequeña, ha construido en Twitch un espacio cercano, competitivo y lleno de humor junto a sus Arixulitos.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )

            Text(
                text = "Sus directos giran en torno al gaming —con especial protagonismo de Fortnite—, copas, especiales, torneos y dinámicas interactivas donde el chat es el verdadero protagonista. ArixuMusic nace precisamente para celebrar esa energía y reunir en un solo lugar los temazos, batallas, dedicatorias y el lore musical creados por la comunidad.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tags.forEach { tag ->
                    Surface(
                        shape = PillShape,
                        color = ArixuColors.SurfaceElevated,
                        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArixuColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta promocional destacada para apoyar al canal con el código `ARIXU`
 * en la tienda de Fortnite / Epic Games, con copiado rápido y enlace directo a Epic Games.
 */
@Composable
fun CreatorCodePromoCard(
    codeCopiedFeedback: Boolean,
    onCopyCode: () -> Unit,
    onOpenEpicGames: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val surfaceColor = ArixuColors.Surface
    val promoBrush = remember(isDark, surfaceColor) {
        Brush.linearGradient(
            colors = listOf(
                TwitchDeep.copy(alpha = if (isDark) 0.55f else 0.18f),
                ArixuColors.AccentCommunity.copy(alpha = if (isDark) 0.30f else 0.12f),
                surfaceColor,
            ),
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.5.dp, TwitchPurple.copy(alpha = if (isDark) 0.75f else 0.45f)),
        shadowElevation = if (isDark) 6.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = promoBrush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = PillShape,
                    color = ArixuColors.AccentActive.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "APOYA AL CANAL · FORTNITE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = ArixuColors.AccentActive,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Icon(
                    imageVector = ArixuIcons.HeartFilled,
                    contentDescription = null,
                    tint = ArixuColors.AccentCommunity,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = "Apoya al canal con el código ${ImArixuLinks.CREATOR_CODE}",
                style = MaterialTheme.typography.headlineMedium,
                color = ArixuColors.TextPrimary,
            )

            Text(
                text = "Usar el código ${ImArixuLinks.CREATOR_CODE} en la tienda de Fortnite o Epic Games ayuda directamente a impulsar los directos, nuevos eventos, copas y proyectos de la comunidad sin ningún coste adicional para ti.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )

            // Caja visual destacada con el código ARIXU
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCopyCode),
                shape = RoundedCornerShape(12.dp),
                color = ArixuColors.SurfaceElevated,
                border = BorderStroke(1.dp, TwitchPurple.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "CÓDIGO DE CREADOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArixuColors.TextSecondary,
                        )
                        Text(
                            text = ImArixuLinks.CREATOR_CODE,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 3.sp,
                                fontSize = 24.sp,
                            ),
                            color = ArixuColors.TextPrimary,
                        )
                    }

                    val copyPillBg = when {
                        !codeCopiedFeedback -> TwitchPurple
                        isDark -> ArixuColors.AccentActive
                        else -> ArixuColors.AccentActive.copy(alpha = 0.15f)
                    }
                    val copyPillInk = when {
                        !codeCopiedFeedback -> Color.White
                        isDark -> ArixuColors.OnAccentActive
                        else -> ArixuColors.AccentActive
                    }
                    val copyPillBorder = if (codeCopiedFeedback && !isDark) {
                        BorderStroke(1.25.dp, ArixuColors.AccentActive)
                    } else {
                        null
                    }

                    Surface(
                        shape = PillShape,
                        color = copyPillBg,
                        border = copyPillBorder,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Copy,
                                contentDescription = "Copiar código ARIXU",
                                tint = copyPillInk,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (codeCopiedFeedback) "¡Copiado!" else "Copiar",
                                style = MaterialTheme.typography.labelLarge,
                                color = copyPillInk,
                            )
                        }
                    }
                }
            }

            // Enlace directo a Apoya a un creador (tienda de Fortnite / Epic Games con código ARIXU)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(PillShape)
                    .clickable(onClick = onOpenEpicGames),
                shape = PillShape,
                color = ArixuColors.SurfaceElevated,
                border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 11.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ArixuIcons.OpenInNew,
                        contentDescription = null,
                        tint = ArixuColors.TextPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Apoya a un creador · Abrir tienda",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.TextPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Cuadrícula de 2 columnas con todas las redes sociales y enlaces oficiales de ImArixu.
 */
@Composable
fun SocialLinksGrid(
    links: List<SocialLinkItem>,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(links) { links.chunked(2) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Redes sociales y comunidad",
                style = MaterialTheme.typography.titleLarge,
                color = ArixuColors.TextPrimary,
            )
            Text(
                text = "Sigue los directos, clips, avisos y comunidad oficial de ImArixu",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { item ->
                        SocialLinkTile(
                            item = item,
                            onClick = { onOpenUrl(item.url) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialLinkTile(
    item: SocialLinkItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SocialPlatformLogoBadge(
                platform = item.platformType,
                contentLabel = "Logo de ${item.platform}",
                badgeSize = 38.dp,
                iconSize = 22.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = item.platform,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                imageVector = ArixuIcons.OpenInNew,
                contentDescription = "Abrir ${item.platform}",
                tint = ArixuColors.TextMuted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
