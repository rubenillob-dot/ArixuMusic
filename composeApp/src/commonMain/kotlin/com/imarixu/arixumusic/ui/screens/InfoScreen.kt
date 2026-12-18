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
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.core.AppLinks
import com.imarixu.arixumusic.ui.components.ArixuBrandLogo
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.copySafeTextToClipboard
import com.imarixu.arixumusic.ui.components.openSafeExternalUrl
import com.imarixu.arixumusic.ui.components.info.GithubContactCard
import com.imarixu.arixumusic.ui.components.info.InfoBlockCard
import com.imarixu.arixumusic.ui.components.info.InfoBulletPoint
import com.imarixu.arixumusic.ui.components.info.InfoHeroCard
import com.imarixu.arixumusic.ui.theme.ArixuColors

/**
 * Pantalla dedicada de **Información y Legal** de ArixuMusic:
 * - Sobre ArixuMusic y la comunidad de ImArixu
 * - Desarrollo y autoría técnica (Rubén)
 * - Derechos, autoría comunitaria y política frente al plagio
 * - Aviso legal y límites de responsabilidad
 * - Soporte, reporte de bugs y contacto oficial por GitHub (`AppLinks.DEVELOPER_GITHUB_URL`)
 */
@Composable
fun InfoScreen(
    catalogVersion: Int,
    totalTracksCount: Int,
    totalPlaylistsCount: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var copiedGithubUrl by remember { mutableStateOf(false) }
    LaunchedEffect(copiedGithubUrl) {
        if (copiedGithubUrl) {
            delay(2_500L)
            copiedGithubUrl = false
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "info-top-bar") {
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
                        text = "Información y legal",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "Autoría, uso comunitario y soporte",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }
        }

        item(key = "info-hero") {
            InfoHeroCard(
                catalogVersion = catalogVersion,
                totalTracksCount = totalTracksCount,
                totalPlaylistsCount = totalPlaylistsCount,
            )
        }

        // 1. Sobre ArixuMusic y la Comunidad
        item(key = "info-community") {
            InfoBlockCard(
                title = "Sobre ArixuMusic y la Comunidad",
                subtitle = "Espacio musical vinculado al canal de ${AppLinks.COMMUNITY_NAME}",
                icon = ArixuIcons.Sparkles,
                accentColor = ArixuColors.AccentCommunity,
            ) {
                Text(
                    text = "${AppLinks.APP_NAME} es una aplicación comunitaria creada en torno al canal y directos de ${AppLinks.COMMUNITY_NAME}. Su propósito es ofrecer un reproductor ordenado y accesible para reunir en un mismo lugar las canciones nacidas o impulsadas por la comunidad.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
                InfoBulletPoint(
                    lead = "Uso exclusivamente comunitario",
                    body = "Está pensada únicamente para escuchar, descubrir y conservar letras, ideas, especiales y dinámicas surgidas en directo (como Operación Temazo, Batalla de Arixulitos o Cumpleaños de Arixu).",
                    accentColor = ArixuColors.AccentCommunity,
                )
            }
        }

        // 2. Desarrollo y Autoría
        item(key = "info-developer") {
            InfoBlockCard(
                title = "Desarrollo y Autoría",
                subtitle = "Créditos de diseño y programación",
                icon = ArixuIcons.Code,
                accentColor = ArixuColors.AccentSecondary,
            ) {
                Text(
                    text = "Esta aplicación multiplataforma (Android y Web/PWA) ha sido diseñada y desarrollada por ${AppLinks.DEVELOPER_NAME} (${AppLinks.DEVELOPER_HANDLE}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextPrimary,
                )
                Text(
                    text = "Los créditos técnicos del software pertenecen a su desarrollador, mientras que la creatividad, letras y aportaciones artísticas de cada tema pertenecen a los miembros de la comunidad indicados en cada pista.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
            }
        }

        // 3. Derechos, Autoría y Política frente al Plagio
        item(key = "info-plagiarism") {
            InfoBlockCard(
                title = "Derechos, Autoría y Política frente al Plagio",
                subtitle = "Respeto a los creadores y gestión del catálogo",
                icon = ArixuIcons.Shield,
                accentColor = ArixuColors.AccentActive,
            ) {
                InfoBulletPoint(
                    lead = "Respeto a la autoría original",
                    body = "Cada pista del catálogo incluye sus créditos comunitarios correspondientes (letristas, colaboradores y contexto del directo).",
                )
                InfoBulletPoint(
                    lead = "Reproductor comunitario sin fines comerciales",
                    body = "El uso de ${AppLinks.APP_NAME} se limita estrictamente a la escucha recreativa de estas piezas dentro del entorno comunitario.",
                )
                InfoBulletPoint(
                    lead = "Actuación ante plagio o uso indebido",
                    body = "Si se detecta o comunica cualquier caso de plagio, atribución incorrecta o uso indebido de una obra dentro del catálogo, el caso se revisará para aplicar las medidas oportunas de corrección de créditos, gestión o retirada del contenido afectado.",
                )
            }
        }

        // 4. Aviso Legal y Responsabilidad
        item(key = "info-legal") {
            InfoBlockCard(
                title = "Aviso Legal y Responsabilidad",
                subtitle = "Términos de uso y alcance del proyecto",
                icon = ArixuIcons.Info,
                accentColor = ArixuColors.AccentInfo,
            ) {
                InfoBulletPoint(
                    lead = "Disponibilidad del servicio y catálogo",
                    body = "Al tratarse de un proyecto comunitario independiente ofrecido «tal cual», la disponibilidad del catálogo remoto, las portadas o el streaming puede variar por mantenimiento, cambios en el alojamiento o incidencias de red.",
                    accentColor = ArixuColors.AccentInfo,
                )
                InfoBulletPoint(
                    lead = "Contenido comunitario",
                    body = "Las letras, menciones y temáticas reflejan bromas internas, eventos y creaciones propias de los participantes de la comunidad; la responsabilidad sobre el contenido original corresponde a sus autores.",
                    accentColor = ArixuColors.AccentInfo,
                )
                InfoBulletPoint(
                    lead = "Privacidad local",
                    body = "La app no solicita registro ni envía datos personales a servidores propios: tus favoritos, recientes y ajustes se guardan únicamente en tu dispositivo.",
                    accentColor = ArixuColors.AccentInfo,
                )
            }
        }

        // 5. Soporte, Reporte de Bugs y Contacto (GitHub)
        item(key = "info-support") {
            GithubContactCard(
                githubUrl = AppLinks.DEVELOPER_GITHUB_URL,
                copiedFeedbackVisible = copiedGithubUrl,
                onOpenGithub = {
                    openSafeExternalUrl(uriHandler, AppLinks.DEVELOPER_GITHUB_URL)
                },
                onCopyGithubUrl = {
                    if (copySafeTextToClipboard(clipboardManager, AppLinks.DEVELOPER_GITHUB_URL)) {
                        copiedGithubUrl = true
                    }
                },
            )
        }

        item(key = "info-footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ArixuBrandLogo(
                    size = 28.dp,
                    cornerRadius = 8.dp,
                    elevated = true,
                    contentDescription = "Logo de ${AppLinks.APP_NAME}",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${AppLinks.APP_NAME} · Desarrollada por ${AppLinks.DEVELOPER_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextMuted,
                    )
                    Text(
                        text = AppLinks.DEVELOPER_GITHUB_URL,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArixuColors.TextMuted,
                    )
                }
            }
        }

        item(key = "info-bottom-spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
