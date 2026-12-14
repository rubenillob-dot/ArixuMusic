package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import arixumusic.composeapp.generated.resources.Res
import arixumusic.composeapp.generated.resources.arixu_mascot
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.PlaybackContinuityChip
import com.imarixu.arixumusic.ui.components.SecondaryRecoveryPill
import com.imarixu.arixumusic.ui.navigation.ArixuRouter
import com.imarixu.arixumusic.ui.navigation.NotFoundReason
import com.imarixu.arixumusic.ui.theme.ArixuColors
import org.jetbrains.compose.resources.painterResource

private val NotFoundCardShape = RoundedCornerShape(24.dp)
private val NotFoundPillShape = RoundedCornerShape(999.dp)

/**
 * Pantalla dedicada de **Error 404** de ArixuMusic para rutas desconocidas,
 * playlists/canciones inexistentes o fallos de navegación seguros.
 *
 * Mantiene el tema activo (oscuro/claro) y nunca interrumpe la reproducción en curso.
 */
@Composable
fun NotFound404Screen(
    reason: NotFoundReason = NotFoundReason.ROUTE_NOT_FOUND,
    requestedContext: String? = null,
    canGoBack: Boolean = false,
    hasActivePlayback: Boolean = false,
    onGoHome: () -> Unit,
    onGoBack: () -> Unit,
    onGoExplore: () -> Unit,
    onGoAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val bgColor = ArixuColors.Background
    val accent = ArixuColors.AccentActive
    val ambientBrush = remember(isDark, bgColor, accent) {
        Brush.verticalGradient(
            colors = listOf(
                accent.copy(alpha = if (isDark) 0.20f else 0.12f),
                accent.copy(alpha = if (isDark) 0.06f else 0.04f),
                bgColor,
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(brush = ambientBrush),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (canGoBack) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onGoBack) {
                        Icon(
                            imageVector = ArixuIcons.ArrowBack,
                            contentDescription = "Volver atrás",
                            tint = ArixuColors.TextPrimary,
                        )
                    }
                    Text(
                        text = "Error 404",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArixuColors.TextPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (canGoBack) 18.dp else 44.dp))

            Error404View(
                reason = reason,
                requestedContext = requestedContext,
                canGoBack = canGoBack,
                hasActivePlayback = hasActivePlayback,
                onGoHome = onGoHome,
                onGoBack = onGoBack,
                onGoExplore = onGoExplore,
                onGoAbout = onGoAbout,
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Vista reutilizable de Error 404 con estética propia de ArixuMusic,
 * contexto opcional sanitizado y accesos seguros de recuperación.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Error404View(
    reason: NotFoundReason = NotFoundReason.ROUTE_NOT_FOUND,
    requestedContext: String? = null,
    canGoBack: Boolean = false,
    hasActivePlayback: Boolean = false,
    onGoHome: () -> Unit,
    onGoBack: () -> Unit,
    onGoExplore: () -> Unit,
    onGoAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ArixuColors.IsDark
    val safeContext = remember(requestedContext) {
        ArixuRouter.sanitizeDisplayContext(requestedContext)
    }

    val (title, description) = when (reason) {
        NotFoundReason.ROUTE_NOT_FOUND ->
            "Esta sección no aparece en el directo" to
                "La ruta o pantalla que intentaste abrir no existe en ArixuMusic o ya no está disponible."
        NotFoundReason.PLAYLIST_NOT_FOUND ->
            "No encontramos esta playlist" to
                "Es posible que la lista haya cambiado de nombre o ya no forme parte del catálogo actual."
        NotFoundReason.TRACK_NOT_FOUND ->
            "Este temazo no está disponible" to
                "La canción solicitada no aparece en el catálogo cargado ahora mismo."
        NotFoundReason.RESOURCE_NOT_FOUND ->
            "Contenido no encontrado" to
                "El recurso solicitado no existe o ya no está disponible en ArixuMusic."
    }

    Surface(
        modifier = modifier
            .widthIn(max = 500.dp)
            .fillMaxWidth(),
        shape = NotFoundCardShape,
        color = ArixuColors.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = ArixuColors.AccentActive.copy(alpha = if (isDark) 0.42f else 0.34f),
        ),
        shadowElevation = if (isDark) 0.dp else 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Distintivo visual 404 + toque cercano de la comunidad de ImArixu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ArixuColors.AccentActive.copy(alpha = if (isDark) 0.16f else 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(Res.drawable.arixu_mascot),
                        contentDescription = "Mascota de ArixuMusic",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(50.dp)
                            .padding(2.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "404",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 44.sp,
                            lineHeight = 46.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.5).sp,
                        ),
                        color = ArixuColors.AccentActive,
                    )
                    Text(
                        text = "NO ENCONTRADO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = ArixuColors.TextPrimary,
                textAlign = TextAlign.Center,
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = ArixuColors.TextSecondary,
                textAlign = TextAlign.Center,
            )

            // Detalle contextual sanitizado opcional (nunca expone rutas internas sensibles ni trazas)
            if (safeContext != null) {
                Surface(
                    shape = NotFoundPillShape,
                    color = ArixuColors.SurfaceElevated,
                    border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Compass,
                            contentDescription = null,
                            tint = ArixuColors.TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Destino: $safeContext",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArixuColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (hasActivePlayback) {
                PlaybackContinuityChip()
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Acción principal: Volver a Inicio
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NotFoundPillShape)
                    .clickable(onClick = onGoHome),
                shape = NotFoundPillShape,
                color = ArixuColors.AccentActive,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 13.dp, horizontal = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ArixuIcons.Home,
                        contentDescription = null,
                        tint = ArixuColors.OnAccentActive,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Volver a Inicio",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.OnAccentActive,
                    )
                }
            }

            // Accesos rápidos seguros: Volver atrás, Explorar, Acerca de ImArixu
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (canGoBack) {
                    SecondaryRecoveryPill(
                        label = "Volver atrás",
                        icon = ArixuIcons.ArrowBack,
                        onClick = onGoBack,
                    )
                }
                SecondaryRecoveryPill(
                    label = "Explorar",
                    icon = ArixuIcons.Search,
                    onClick = onGoExplore,
                )
                SecondaryRecoveryPill(
                    label = "Acerca de ImArixu",
                    icon = ArixuIcons.Sparkles,
                    onClick = onGoAbout,
                )
            }
        }
    }
}
