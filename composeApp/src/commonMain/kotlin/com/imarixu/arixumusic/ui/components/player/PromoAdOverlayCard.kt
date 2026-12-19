package com.imarixu.arixumusic.ui.components.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.CoverArtwork
import com.imarixu.arixumusic.ui.components.copySafeTextToClipboard
import com.imarixu.arixumusic.ui.components.openSafeExternalUrl
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.parseAccentHex
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

private const val PROMO_CARD_ASPECT_RATIO = 0.8f
private val PromoCardShape = RoundedCornerShape(22.dp)
private val PromoActionShape = RoundedCornerShape(12.dp)
private val CopiedSuccessColor = Color(0xFF4ADE80)

/**
 * Vista de mini-anuncio visual de la comunidad de ImArixu integrada dentro de `NowPlayingScreen`.
 *
 * - Sustituye temporalmente la vista de letra o portada sin pausar ni interrumpir la canción activa.
 * - Incluye un botón `X` claro y accesible en la esquina superior derecha de la tarjeta para cerrar
 *   y volver al instante a la letra o al reproductor.
 * - Permite copiar el código `ARIXU` (en tarjetas de Fortnite), abrir el enlace oficial validado
 *   por `UrlSecurityValidator` y rotar por el resto de tarjetas del pack.
 */
@Composable
fun CommunityPromoAdView(
    track: Track,
    promoAd: CommunityPromoAd,
    currentIndex: Int,
    totalCount: Int,
    isPlaying: Boolean,
    accentColor: Color,
    onClose: () -> Unit,
    onNextAd: () -> Unit,
    onCollapsePlayer: () -> Unit,
    onOpenQueue: (() -> Unit)? = null,
    showHeader: Boolean = true,
    headerModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val promoAccent = remember(promoAd.accentHex) { parseAccentHex(promoAd.accentHex) }
    var codeCopied by remember(promoAd.id) { mutableStateOf(false) }

    LaunchedEffect(codeCopied, promoAd.id) {
        if (codeCopied) {
            delay(2_200L)
            codeCopied = false
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Cabecera compacta (coherente con LyricsView y con soporte de gesto vertical para minimizar)
        if (showHeader) {
            Row(
                modifier = headerModifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArtwork(
                    title = track.title,
                    coverUrl = track.coverUrl,
                    accentColor = accentColor,
                    size = 44.dp,
                    cornerRadius = 8.dp,
                    isPlayingIndicator = isPlaying,
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        ),
                        color = ArixuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "APOYO COMUNITARIO · ${currentIndex + 1}/$totalCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = promoAccent.copy(alpha = 0.95f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (onOpenQueue != null) {
                    Surface(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Ver cola de reproducción",
                                onClick = onOpenQueue,
                            ),
                        shape = CircleShape,
                        color = ArixuColors.Surface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ArixuIcons.QueueMusic,
                                contentDescription = "Ver cola de reproducción",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                IconButton(onClick = onCollapsePlayer) {
                    Icon(
                        imageVector = ArixuIcons.ChevronDown,
                        contentDescription = "Minimizar reproductor",
                        tint = ArixuColors.TextPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        // Tarjeta visual responsive 4:5 con cierre `X` prominente y accesible en la esquina superior derecha
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val availableHeight = (maxHeight - 4.dp).coerceAtLeast(160.dp)
            val cardWidth = minOf(maxWidth, availableHeight * PROMO_CARD_ASPECT_RATIO, 376.dp)
            val cardHeight = cardWidth / PROMO_CARD_ASPECT_RATIO

            Surface(
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight),
                shape = PromoCardShape,
                color = Color(0xFF0E1019),
                border = BorderStroke(1.25.dp, promoAccent.copy(alpha = 0.44f)),
                shadowElevation = 14.dp,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = promoAd,
                        animationSpec = tween(durationMillis = 200),
                        label = "PromoAdCardCrossfade",
                        modifier = Modifier.fillMaxSize(),
                    ) { activeAd ->
                        Image(
                            painter = painterResource(activeAd.drawable),
                            contentDescription = activeAd.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = activeAd.actionLabel,
                                ) {
                                    openSafeExternalUrl(uriHandler, activeAd.targetUrl)
                                },
                        )
                    }

                    // Botón de cierre `X` en zona segura superior derecha (no interrumpe el audio)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(11.dp)
                            .size(38.dp),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.25.dp, Color.White.copy(alpha = 0.36f)),
                        shadowElevation = 6.dp,
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = ArixuIcons.Close,
                                contentDescription = "Cerrar mini-anuncio y volver",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }

        // Acciones rápidas debajo de la tarjeta (copiar código si aplica, abrir enlace oficial, siguiente tarjeta)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            promoAd.copyCode?.let { creatorCode ->
                Surface(
                    modifier = Modifier
                        .clip(PromoActionShape)
                        .clickable(role = Role.Button) {
                            if (copySafeTextToClipboard(clipboardManager, creatorCode)) {
                                codeCopied = true
                            }
                        },
                    shape = PromoActionShape,
                    color = if (codeCopied) {
                        CopiedSuccessColor.copy(alpha = 0.22f)
                    } else {
                        Color.White.copy(alpha = 0.12f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (codeCopied) {
                            CopiedSuccessColor.copy(alpha = 0.75f)
                        } else {
                            Color.White.copy(alpha = 0.24f)
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = ArixuIcons.Copy,
                            contentDescription = null,
                            tint = if (codeCopied) CopiedSuccessColor else Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (codeCopied) "¡Copiado!" else "Copiar $creatorCode",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (codeCopied) CopiedSuccessColor else Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .clip(PromoActionShape)
                    .clickable(role = Role.Button) {
                        openSafeExternalUrl(uriHandler, promoAd.targetUrl)
                    },
                shape = PromoActionShape,
                color = promoAccent.copy(alpha = 0.24f),
                border = BorderStroke(1.dp, promoAccent.copy(alpha = 0.68f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = promoAd.actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = ArixuIcons.OpenInNew,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .clip(PromoActionShape)
                    .clickable(role = Role.Button, onClick = onNextAd),
                shape = PromoActionShape,
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "Otra",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = ArixuIcons.Shuffle,
                        contentDescription = "Ver otra tarjeta promocional aleatoria",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
