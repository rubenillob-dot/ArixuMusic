package com.imarixu.arixumusic.ui.components.info

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.AppLinks
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val CardShape = RoundedCornerShape(16.dp)
private val PillShape = RoundedCornerShape(999.dp)

/**
 * Cabecera visual de presentación de ArixuMusic en la pantalla de Información y Legal.
 */
@Composable
fun InfoHeroCard(
    catalogVersion: Int,
    totalTracksCount: Int,
    totalPlaylistsCount: Int,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val surface = ArixuColors.Surface
    val accent = ArixuColors.AccentSecondary
    val infoAccent = ArixuColors.AccentInfo
    val heroBrush = remember(isDark, surface, accent, infoAccent) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = if (isDark) 0.28f else 0.14f),
                infoAccent.copy(alpha = if (isDark) 0.14f else 0.08f),
                surface,
            ),
        )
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
                .background(brush = heroBrush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArixuColors.AccentActive.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.45f)),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ArixuIcons.MusicNote,
                            contentDescription = null,
                            tint = ArixuColors.AccentActive,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = AppLinks.APP_NAME,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "Reproductor comunitario · Entorno ${AppLinks.COMMUNITY_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InfoMetaPill(label = "Catálogo v$catalogVersion")
                InfoMetaPill(label = "$totalTracksCount temazos")
                InfoMetaPill(label = "$totalPlaylistsCount playlists")
            }
        }
    }
}

@Composable
private fun InfoMetaPill(label: String) {
    Surface(
        shape = PillShape,
        color = ArixuColors.SurfaceElevated,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = ArixuColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * Tarjeta reutilizable para cada bloque informativo o legal, con encabezado claro y espaciado cómodo.
 */
@Composable
fun InfoBlockCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = ArixuColors.AccentActive,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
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
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }

            content()
        }
    }
}

/**
 * Fila con viñeta visual limpia para estructurar puntos clave sin crear muros de texto.
 */
@Composable
fun InfoBulletPoint(
    lead: String,
    body: String,
    accentColor: Color = ArixuColors.AccentActive,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = lead,
                style = MaterialTheme.typography.titleSmall,
                color = ArixuColors.TextPrimary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )
        }
    }
}

/**
 * Tarjeta destacada de soporte, reporte de bugs y contacto oficial por GitHub.
 */
@Composable
fun GithubContactCard(
    githubUrl: String,
    copiedFeedbackVisible: Boolean,
    onOpenGithub: () -> Unit,
    onCopyGithubUrl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.45f)),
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
                        .background(ArixuColors.AccentActive.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ArixuIcons.Code,
                        contentDescription = null,
                        tint = ArixuColors.AccentActive,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Soporte, reporte de bugs y contacto",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "Canal único y oficial en GitHub",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }

            Text(
                text = "Esta aplicación no utiliza un correo electrónico público de soporte. Para reportar fallos o bugs, incidencias técnicas, avisos sobre créditos/retiradas o cualquier consulta relacionada con el proyecto, utiliza directamente el perfil de GitHub:",
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenGithub),
                shape = RoundedCornerShape(10.dp),
                color = ArixuColors.SurfaceElevated,
                border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = githubUrl,
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.AccentActive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = ArixuIcons.OpenInNew,
                        contentDescription = "Abrir GitHub",
                        tint = ArixuColors.AccentActive,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(PillShape)
                        .clickable(onClick = onOpenGithub),
                    shape = PillShape,
                    color = ArixuColors.AccentActive,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = ArixuIcons.OpenInNew,
                            contentDescription = null,
                            tint = ArixuColors.OnAccentActive,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Abrir GitHub",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArixuColors.OnAccentActive,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(PillShape)
                        .clickable(onClick = onCopyGithubUrl),
                    shape = PillShape,
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Copy,
                            contentDescription = null,
                            tint = ArixuColors.TextPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copiedFeedbackVisible) "¡Copiado!" else "Copiar enlace",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (copiedFeedbackVisible) ArixuColors.AccentActive else ArixuColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}
