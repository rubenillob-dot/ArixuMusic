package com.imarixu.arixumusic.ui.components.developer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.core.AppLinks
import com.imarixu.arixumusic.core.DeveloperSocialLink
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.about.SocialPlatformLogoBadge
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex

private val HeroCardShape = RoundedCornerShape(22.dp)
private val LinkCardShape = RoundedCornerShape(18.dp)
private val ActionPillShape = RoundedCornerShape(12.dp)
private val TagPillShape = RoundedCornerShape(999.dp)

/**
 * Tarjeta principal de presentación de **Rubén** como desarrollador y creador técnico
 * de ArixuMusic, adaptada automáticamente al modo oscuro y claro.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperProfileHeroCard(
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val accent = ArixuColors.AccentActive
    val infoAccent = ArixuColors.AccentInfo
    val surfaceColor = ArixuColors.Surface

    val heroBrush = remember(isDark, accent, infoAccent, surfaceColor) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                infoAccent.copy(alpha = if (isDark) 0.10f else 0.08f),
                surfaceColor,
            ),
        )
    }
    val avatarBrush = remember(isDark, accent) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0xFF7C3AED), Color(0xFFA855F7), Color(0xFF38BDF8))
            } else {
                listOf(Color(0xFF6D28D9), Color(0xFF8B5CF6), Color(0xFF0284C7))
            },
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = HeroCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.36f else 0.28f)),
        shadowElevation = if (isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = heroBrush)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Monograma limpio con insignia de código
                Box(modifier = Modifier.size(60.dp)) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(brush = avatarBrush)
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(16.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "R",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp,
                            ),
                            color = Color.White,
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp),
                        shape = CircleShape,
                        color = ArixuColors.SurfaceElevated,
                        border = BorderStroke(1.5.dp, ArixuColors.Surface),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ArixuIcons.Code,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = TagPillShape,
                        color = accent.copy(alpha = if (isDark) 0.20f else 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    ) {
                        Text(
                            text = AppLinks.DEVELOPER_ROLE.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                            ),
                            color = if (isDark) accent else Color(0xFF6D28D9),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = AppLinks.DEVELOPER_NAME,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = ArixuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = "Creador técnico de ${AppLinks.APP_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = "Diseño, arquitectura multiplataforma y desarrollo de ${AppLinks.APP_NAME}, una app comunitaria creada con cariño para reunir, escuchar y disfrutar los temazos del canal de ${AppLinks.COMMUNITY_NAME} en Android y Web con una experiencia rápida, cuidada y privada.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = ArixuColors.TextSecondary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeveloperTechChip(label = "Kotlin Multiplatform")
                DeveloperTechChip(label = "Compose UI")
                DeveloperTechChip(label = "Android & Web")
                DeveloperTechChip(label = "Proyecto comunitario")
            }
        }
    }
}

/**
 * Tarjeta estructurada de perfil oficial del desarrollador (GitHub o Instagram) con su
 * logotipo vectorial nítido, nombre de plataforma, usuario, apertura HTTPS segura y copia al portapapeles.
 */
@Composable
fun DeveloperSocialLinkCard(
    link: DeveloperSocialLink,
    isCopied: Boolean,
    onOpenUrl: () -> Unit,
    onCopyUrl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val platformAccent = remember(link.accentHex) { parseAccentHex(link.accentHex) }
    val displayUrl = remember(link.url) {
        link.url.removePrefix("https://").removePrefix("www.")
    }
    val copiedColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(LinkCardShape)
            .clickable(
                role = Role.Button,
                onClickLabel = link.actionLabel,
                onClick = onOpenUrl,
            ),
        shape = LinkCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) {
                platformAccent.copy(alpha = 0.28f)
            } else {
                ArixuColors.BorderSubtle
            },
        ),
        shadowElevation = if (isDark) 0.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SocialPlatformLogoBadge(
                    platform = link.platformType,
                    contentLabel = "Logo de ${link.platform}",
                    badgeSize = 48.dp,
                    iconSize = 27.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = link.platform,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ArixuColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Surface(
                            shape = TagPillShape,
                            color = ArixuColors.SurfaceElevated,
                            border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                        ) {
                            Text(
                                text = link.handle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = ArixuColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = link.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = displayUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArixuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Acción principal: abrir enlace validado por HTTPS
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(ActionPillShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = link.actionLabel,
                            onClick = onOpenUrl,
                        ),
                    shape = ActionPillShape,
                    color = if (isDark) {
                        platformAccent.copy(alpha = 0.22f)
                    } else {
                        platformAccent.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = platformAccent.copy(alpha = if (isDark) 0.58f else 0.44f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = link.actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isDark) Color.White else ArixuColors.TextPrimary,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Icon(
                            imageVector = ArixuIcons.OpenInNew,
                            contentDescription = null,
                            tint = if (isDark) Color.White else ArixuColors.TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                // Acción secundaria: copiar enlace seguro al portapapeles
                Surface(
                    modifier = Modifier
                        .clip(ActionPillShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Copiar enlace de ${link.platform}",
                            onClick = onCopyUrl,
                        ),
                    shape = ActionPillShape,
                    color = if (isCopied) {
                        copiedColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                    } else {
                        ArixuColors.SurfaceElevated
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isCopied) {
                            copiedColor.copy(alpha = 0.65f)
                        } else {
                            ArixuColors.BorderSubtle
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Copy,
                            contentDescription = null,
                            tint = if (isCopied) copiedColor else ArixuColors.TextSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isCopied) "¡Copiado!" else "Copiar",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isCopied) copiedColor else ArixuColors.TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bloque discreto de contexto técnico y acceso rápido a la pantalla de Información y legal.
 */
@Composable
fun DeveloperProjectNoteCard(
    onOpenLegalInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = LinkCardShape,
        color = ArixuColors.SurfaceElevated.copy(alpha = if (ArixuColors.IsDark) 0.72f else 0.90f),
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = ArixuIcons.Shield,
                    contentDescription = null,
                    tint = ArixuColors.AccentActive,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Desarrollo independiente y comunitario",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.TextPrimary,
                )
            }

            Text(
                text = "Si encuentras algún fallo, tienes una sugerencia o quieres proponer una mejora para el reproductor, puedes contactar a través de GitHub o seguir las novedades desde los enlaces oficiales.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )

            if (onOpenLegalInfo != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    modifier = Modifier
                        .clip(ActionPillShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onOpenLegalInfo,
                        ),
                    shape = ActionPillShape,
                    color = ArixuColors.Surface,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Info,
                            contentDescription = null,
                            tint = ArixuColors.TextSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Ver información legal y créditos",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = ArixuColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperTechChip(
    label: String,
) {
    Surface(
        shape = TagPillShape,
        color = ArixuColors.SurfaceElevated.copy(alpha = if (ArixuColors.IsDark) 0.85f else 0.95f),
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = ArixuColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1,
        )
    }
}
