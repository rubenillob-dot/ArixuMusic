package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.AppLinks
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.copySafeTextToClipboard
import com.imarixu.arixumusic.ui.components.developer.DeveloperProfileHeroCard
import com.imarixu.arixumusic.ui.components.developer.DeveloperProjectNoteCard
import com.imarixu.arixumusic.ui.components.developer.DeveloperSocialLinkCard
import com.imarixu.arixumusic.ui.components.openSafeExternalUrl
import com.imarixu.arixumusic.ui.theme.ArixuColors
import kotlinx.coroutines.delay

/**
 * Pantalla dedicada de **Desarrollador** de ArixuMusic:
 * - Presenta de forma sobria y profesional a **Rubén** como desarrollador y creador técnico de la app.
 * - Ofrece accesos directos seguros (`https://`) y copia al portapapeles para **GitHub** (`@rubenillob-dot`)
 *   e **Instagram** (`@rubencillo.04`) con sus logotipos vectoriales nítidos en modo oscuro y modo claro.
 * - Se muestra dentro del `Scaffold` principal sin interrumpir la reproducción activa ni desmontar `MiniPlayerBar`.
 */
@Composable
fun DeveloperScreen(
    onBack: () -> Unit,
    onOpenLegalInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var copiedLinkId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedLinkId) {
        if (copiedLinkId != null) {
            delay(2_200L)
            copiedLinkId = null
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "developer-top-bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = ArixuIcons.ArrowBack,
                        contentDescription = "Volver",
                        tint = ArixuColors.TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Desarrollador",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "Autoría técnica y perfiles oficiales",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }
        }

        item(key = "developer-hero") {
            DeveloperProfileHeroCard()
        }

        item(key = "developer-links-header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Perfiles oficiales",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.TextPrimary,
                )
                Text(
                    text = "Enlaces verificados HTTPS · abre en tu navegador o copia la dirección",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
            }
        }

        items(
            items = AppLinks.DEVELOPER_SOCIAL_LINKS,
            key = { it.id },
        ) { link ->
            DeveloperSocialLinkCard(
                link = link,
                isCopied = copiedLinkId == link.id,
                onOpenUrl = {
                    openSafeExternalUrl(uriHandler, link.url)
                },
                onCopyUrl = {
                    if (copySafeTextToClipboard(clipboardManager, link.url)) {
                        copiedLinkId = link.id
                    }
                },
            )
        }

        item(key = "developer-project-note") {
            DeveloperProjectNoteCard(
                onOpenLegalInfo = onOpenLegalInfo,
            )
        }

        item(key = "developer-footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${AppLinks.APP_NAME} · Desarrollada por ${AppLinks.DEVELOPER_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextMuted,
                )
                Text(
                    text = "Para la comunidad de ${AppLinks.COMMUNITY_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArixuColors.TextMuted,
                )
            }
        }

        item(key = "developer-bottom-spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
