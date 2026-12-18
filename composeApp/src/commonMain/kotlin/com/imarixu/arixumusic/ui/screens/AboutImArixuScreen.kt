package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.ImArixuLinks
import com.imarixu.arixumusic.ui.components.ArixuBrandLogo
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.copySafeTextToClipboard
import com.imarixu.arixumusic.ui.components.openSafeExternalUrl
import com.imarixu.arixumusic.ui.components.about.AboutStreamerBioCard
import com.imarixu.arixumusic.ui.components.about.CreatorCodePromoCard
import com.imarixu.arixumusic.ui.components.about.ImArixuTwitchHeroCard
import com.imarixu.arixumusic.ui.components.about.SocialLinksGrid
import com.imarixu.arixumusic.ui.components.about.TwitchPurple
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Pantalla dedicada **"Acerca de"** ambientada en el canal de Twitch de **ImArixu**:
 * - Presentación del canal, Ariadna («Ari») y la comunidad Arixulitos.
 * - Tarjeta promocional destacada del código `ARIXU` en la tienda de Fortnite / Epic Games
 *   con botón de copiado rápido y acceso directo a Epic Games.
 * - Cuadrícula completa de redes sociales y enlaces oficiales de ImArixu.
 */
@Composable
fun AboutImArixuScreen(
    onBack: () -> Unit,
    onOpenLegalInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var codeCopied by remember { mutableStateOf(false) }
    LaunchedEffect(codeCopied) {
        if (codeCopied) {
            delay(2_500L)
            codeCopied = false
        }
    }

    val isDark = ArixuColors.IsDark
    val bgColor = ArixuColors.Background
    val topAmbientBrush = remember(isDark, bgColor) {
        Brush.verticalGradient(
            colors = listOf(
                TwitchPurple.copy(alpha = if (isDark) 0.24f else 0.14f),
                TwitchPurple.copy(alpha = if (isDark) 0.08f else 0.04f),
                bgColor,
            ),
        )
    }

    val openUrlSafely: (String) -> Unit = remember(uriHandler) {
        { url -> openSafeExternalUrl(uriHandler, url) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(brush = topAmbientBrush),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "about-top-bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 60.dp),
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
                            text = "Acerca de",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ArixuColors.TextPrimary,
                        )
                        Text(
                            text = "Canal de ImArixu · Código ${ImArixuLinks.CREATOR_CODE} y redes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArixuColors.TextSecondary,
                        )
                    }
                }
            }

            item(key = "about-twitch-hero") {
                ImArixuTwitchHeroCard(
                    onOpenTwitch = { openUrlSafely(ImArixuLinks.TWITCH_URL) },
                )
            }

            item(key = "about-creator-code") {
                CreatorCodePromoCard(
                    codeCopiedFeedback = codeCopied,
                    onCopyCode = {
                        if (copySafeTextToClipboard(clipboardManager, ImArixuLinks.CREATOR_CODE)) {
                            codeCopied = true
                        }
                    },
                    onOpenEpicGames = { openUrlSafely(ImArixuLinks.EPIC_GAMES_STORE_URL) },
                )
            }

            item(key = "about-streamer-bio") {
                AboutStreamerBioCard()
            }

            item(key = "about-social-links") {
                SocialLinksGrid(
                    links = ImArixuLinks.OFFICIAL_SOCIAL_LINKS,
                    onOpenUrl = openUrlSafely,
                )
            }

            if (onOpenLegalInfo != null) {
                item(key = "about-legal-shortcut") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenLegalInfo),
                        shape = RoundedCornerShape(14.dp),
                        color = ArixuColors.SurfaceElevated,
                        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = ArixuIcons.Info,
                                    contentDescription = null,
                                    tint = ArixuColors.TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column {
                                    Text(
                                        text = "Información legal, autoría y reporte de bugs",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ArixuColors.TextPrimary,
                                    )
                                    Text(
                                        text = "Desarrollo de la app, política frente al plagio y GitHub",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ArixuColors.TextSecondary,
                                    )
                                }
                            }
                            Text(
                                text = "Ver",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArixuColors.AccentActive,
                            )
                        }
                    }
                }
            }

            item(key = "about-brand-footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArixuBrandLogo(
                        size = 24.dp,
                        cornerRadius = 7.dp,
                        contentDescription = "Logo de ArixuMusic",
                    )
                    Text(
                        text = "ArixuMusic · Comunidad ${ImArixuLinks.COMMUNITY_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextMuted,
                    )
                }
            }

            item(key = "about-bottom-spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
