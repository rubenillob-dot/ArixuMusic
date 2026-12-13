package com.imarixu.arixumusic.ui.components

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.state.ConnectionErrorKind
import com.imarixu.arixumusic.ui.state.ConnectionErrorState
import com.imarixu.arixumusic.ui.theme.ArixuColors

private val ErrorCardShape = RoundedCornerShape(24.dp)
private val ActionPillShape = RoundedCornerShape(999.dp)
private val BannerShape = RoundedCornerShape(14.dp)

/**
 * Tarjeta reutilizable de error de conexión o carga remota.
 *
 * - Respeta el tema activo (oscuro y claro) con contraste WCAG.
 * - Controla el estado de reintento (`isRetrying`) para evitar pulsaciones repetidas o bucles.
 * - Muestra acciones seguras de recuperación (catálogo local, inicio, volver atrás o favoritos/recientes).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectionErrorCard(
    errorState: ConnectionErrorState,
    hasActivePlayback: Boolean,
    onRetry: () -> Unit,
    onOpenOfflineCatalog: (() -> Unit)? = null,
    onGoHome: (() -> Unit)? = null,
    onGoBack: (() -> Unit)? = null,
    onOpenLibrary: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val badgeColor = when (errorState.kind) {
        ConnectionErrorKind.NO_CONNECTION,
        ConnectionErrorKind.TIMEOUT,
        -> ArixuColors.AccentInfo
        ConnectionErrorKind.CATALOG_LOAD,
        ConnectionErrorKind.RESOURCE_LOAD,
        -> ArixuColors.AccentActive
    }
    val badgeLabel = when (errorState.kind) {
        ConnectionErrorKind.NO_CONNECTION -> "SIN CONEXIÓN"
        ConnectionErrorKind.TIMEOUT -> "TIEMPO AGOTADO"
        ConnectionErrorKind.CATALOG_LOAD -> "ERROR DE CARGA"
        ConnectionErrorKind.RESOURCE_LOAD -> "RECURSO NO DISPONIBLE"
    }

    Surface(
        modifier = modifier
            .widthIn(max = 500.dp)
            .fillMaxWidth(),
        shape = ErrorCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = badgeColor.copy(alpha = if (isDark) 0.42f else 0.34f),
        ),
        shadowElevation = if (isDark) 0.dp else 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Indicador visual de conexión o carga interrumpida
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = if (isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ArixuIcons.WifiOff,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(34.dp),
                )
            }

            Surface(
                shape = ActionPillShape,
                color = badgeColor.copy(alpha = if (isDark) 0.16f else 0.12f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }

            Text(
                text = errorState.title,
                style = MaterialTheme.typography.headlineMedium,
                color = ArixuColors.TextPrimary,
                textAlign = TextAlign.Center,
            )

            Text(
                text = errorState.message,
                style = MaterialTheme.typography.bodyLarge,
                color = ArixuColors.TextSecondary,
                textAlign = TextAlign.Center,
            )

            errorState.helperTip?.takeIf { it.isNotBlank() }?.let { tip ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BannerShape,
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            if (hasActivePlayback) {
                PlaybackContinuityChip()
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Botón principal: Reintentar controlado (deshabilitado mientras reintenta)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ActionPillShape)
                    .clickable(enabled = !errorState.isRetrying, onClick = onRetry),
                shape = ActionPillShape,
                color = if (errorState.isRetrying) {
                    ArixuColors.AccentActive.copy(alpha = 0.65f)
                } else {
                    ArixuColors.AccentActive
                },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 13.dp, horizontal = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (errorState.isRetrying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = ArixuColors.OnAccentActive,
                        )
                    } else {
                        Icon(
                            imageVector = ArixuIcons.Refresh,
                            contentDescription = null,
                            tint = ArixuColors.OnAccentActive,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (errorState.isRetrying) "Reintentando conexión..." else "Reintentar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.OnAccentActive,
                    )
                }
            }

            // Opción secundaria destacada: catálogo local integrado / caché disponible
            if (errorState.hasOfflineCatalogOption && onOpenOfflineCatalog != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ActionPillShape)
                        .clickable(onClick = onOpenOfflineCatalog),
                    shape = ActionPillShape,
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = ArixuIcons.MusicNote,
                            contentDescription = null,
                            tint = ArixuColors.AccentActive,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Escuchar con catálogo local integrado",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArixuColors.TextPrimary,
                        )
                    }
                }
            }

            // Accesos seguros de navegación (Inicio, Volver atrás, Biblioteca/Favoritos)
            val hasSecondaryNav = onGoHome != null || onGoBack != null || (errorState.hasLocalLibraryContent && onOpenLibrary != null)
            if (hasSecondaryNav) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onGoBack != null) {
                        SecondaryRecoveryPill(
                            label = "Volver atrás",
                            icon = ArixuIcons.ArrowBack,
                            onClick = onGoBack,
                        )
                    }
                    if (onGoHome != null) {
                        SecondaryRecoveryPill(
                            label = "Ir a Inicio",
                            icon = ArixuIcons.Home,
                            onClick = onGoHome,
                        )
                    }
                    if (errorState.hasLocalLibraryContent && onOpenLibrary != null) {
                        SecondaryRecoveryPill(
                            label = "Tus Favoritos y Recientes",
                            icon = ArixuIcons.Library,
                            onClick = onOpenLibrary,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Banner compacto y no bloqueante para avisar de modo sin conexión o fallo de actualización
 * mientras el usuario sigue navegando con la caché local y sin cortar la música.
 */
@Composable
fun CompactConnectionErrorBanner(
    message: String,
    isRetrying: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = BannerShape,
        color = ArixuColors.SurfaceElevated,
        border = BorderStroke(1.dp, ArixuColors.AccentInfo.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ArixuIcons.WifiOff,
                contentDescription = null,
                tint = ArixuColors.AccentInfo,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextSecondary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                modifier = Modifier
                    .clip(ActionPillShape)
                    .clickable(enabled = !isRetrying, onClick = onRetry),
                shape = ActionPillShape,
                color = ArixuColors.AccentInfo.copy(alpha = 0.14f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isRetrying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = ArixuColors.AccentInfo,
                        )
                    }
                    Text(
                        text = if (isRetrying) "Sincronizando" else "Reintentar",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.AccentInfo,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlaybackContinuityChip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = ActionPillShape,
        color = ArixuColors.AccentActive.copy(alpha = if (ArixuColors.IsDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ArixuIcons.MusicNote,
                contentDescription = null,
                tint = ArixuColors.AccentActive,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "Tu música sigue sonando sin cortes",
                style = MaterialTheme.typography.labelMedium,
                color = ArixuColors.TextPrimary,
            )
        }
    }
}

@Composable
internal fun SecondaryRecoveryPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(ActionPillShape)
            .clickable(onClick = onClick),
        shape = ActionPillShape,
        color = ArixuColors.SurfaceElevated,
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ArixuColors.TextPrimary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = ArixuColors.TextPrimary,
            )
        }
    }
}
