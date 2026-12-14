package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.ConnectionErrorCard
import com.imarixu.arixumusic.ui.state.ConnectionErrorState
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Pantalla dedicada de error de conexión o carga remota para ArixuMusic.
 *
 * Se renderiza dentro del `Scaffold` principal para mantener el `MiniPlayerBar`,
 * la barra de navegación y la reproducción de audio completamente intactos.
 */
@Composable
fun LoadErrorScreen(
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
    val bgColor = ArixuColors.Background
    val accentInfo = ArixuColors.AccentInfo
    val ambientBrush = remember(isDark, bgColor, accentInfo) {
        Brush.verticalGradient(
            colors = listOf(
                accentInfo.copy(alpha = if (isDark) 0.16f else 0.10f),
                accentInfo.copy(alpha = if (isDark) 0.05f else 0.03f),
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
                .height(220.dp)
                .background(brush = ambientBrush),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (onGoBack != null) {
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
                        text = "Estado de conexión",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArixuColors.TextPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            ConnectionErrorCard(
                errorState = errorState,
                hasActivePlayback = hasActivePlayback,
                onRetry = onRetry,
                onOpenOfflineCatalog = onOpenOfflineCatalog,
                onGoHome = onGoHome,
                onGoBack = onGoBack,
                onOpenLibrary = onOpenLibrary,
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
