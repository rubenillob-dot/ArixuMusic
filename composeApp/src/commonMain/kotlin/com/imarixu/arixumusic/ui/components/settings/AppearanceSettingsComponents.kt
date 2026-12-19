package com.imarixu.arixumusic.ui.components.settings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.domain.settings.FontPresetOption
import com.imarixu.arixumusic.domain.settings.ThemePresetOption
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.ArixuPalette
import com.imarixu.arixumusic.ui.theme.paletteForPreset
import com.imarixu.arixumusic.ui.theme.rememberArixuFontPair

/**
 * Selector editorial de **Temas / Vibes** con tarjetas de previsualización real de cada paleta:
 * - Cuadrícula 2×2 para los 4 vibes oscuros (Arixu Morado, Negro Puro, Esmeralda, Lluvia de Meteoros).
 * - Tarjeta panorámica horizontal para *Claro Editorial*, manteniendo simetría visual sin huecos.
 */
@Composable
fun ThemeVibePresetGrid(
    activePreset: ThemePresetOption,
    title: String,
    subtitle: String,
    activeBadgeLabel: String,
    onSelectPreset: (ThemePresetOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val darkPresets = ThemePresetOption.entries.filter { it.isDarkPreset }
    val lightPresets = ThemePresetOption.entries.filterNot { it.isDarkPreset }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArixuColors.TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ArixuColors.AccentActive.copy(alpha = if (ArixuColors.IsDark) 0.16f else 0.12f),
                border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = activePreset.shortName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ArixuColors.AccentActive,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // 2×2 cuadrícula equilibrada para los 4 vibes oscuros
        darkPresets.chunked(2).forEach { rowPresets ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPresets.forEach { preset ->
                    ThemeVibeCard(
                        preset = preset,
                        selected = preset == activePreset,
                        activeBadgeLabel = activeBadgeLabel,
                        onSelect = { onSelectPreset(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        // Tarjeta horizontal destacada para Claro Editorial (evita filas huérfanas)
        lightPresets.forEach { preset ->
            ThemeVibeHorizontalCard(
                preset = preset,
                selected = preset == activePreset,
                activeBadgeLabel = activeBadgeLabel,
                onSelect = { onSelectPreset(preset) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ThemeVibeCard(
    preset: ThemePresetOption,
    selected: Boolean,
    activeBadgeLabel: String,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPalette = paletteForPreset(preset)
    val cardShape = RoundedCornerShape(14.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) ArixuColors.AccentActive else ArixuColors.BorderSubtle,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "VibeBorder_${preset.name}",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            ArixuColors.AccentActive.copy(alpha = if (ArixuColors.IsDark) 0.13f else 0.09f)
        } else {
            ArixuColors.SurfaceElevated.copy(alpha = if (ArixuColors.IsDark) 0.70f else 0.72f)
        },
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "VibeContainer_${preset.name}",
    )

    Surface(
        modifier = modifier
            .clip(cardShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            ),
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            // Miniatura editorial real de la paleta
            ThemeVibeMiniCanvas(
                preset = preset,
                palette = previewPalette,
                selected = selected,
                activeBadgeLabel = activeBadgeLabel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = preset.shortName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = ArixuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(previewPalette.accentActive)
                            .border(1.dp, previewPalette.borderSubtle, CircleShape),
                    )
                }

                Text(
                    text = preset.tagline,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ThemeVibeHorizontalCard(
    preset: ThemePresetOption,
    selected: Boolean,
    activeBadgeLabel: String,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPalette = paletteForPreset(preset)
    val cardShape = RoundedCornerShape(14.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) ArixuColors.AccentActive else ArixuColors.BorderSubtle,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "VibeHBorder_${preset.name}",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            ArixuColors.AccentActive.copy(alpha = if (ArixuColors.IsDark) 0.13f else 0.09f)
        } else {
            ArixuColors.SurfaceElevated.copy(alpha = if (ArixuColors.IsDark) 0.70f else 0.72f)
        },
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "VibeHContainer_${preset.name}",
    )

    Surface(
        modifier = modifier
            .clip(cardShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            ),
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeVibeMiniCanvas(
                preset = preset,
                palette = previewPalette,
                selected = selected,
                activeBadgeLabel = activeBadgeLabel,
                modifier = Modifier
                    .width(106.dp)
                    .height(58.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = ArixuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(previewPalette.accentActive),
                    )
                }
                Text(
                    text = preset.tagline,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (selected) {
                SelectedCheckBadge(
                    contentDescription = activeBadgeLabel,
                    containerColor = ArixuColors.AccentActive,
                    iconTint = ArixuColors.OnAccentActive,
                )
            }
        }
    }
}

/**
 * Lienzo miniatura que reproduce el fondo, tarjeta, barras de texto y píldora de reproducción
 * de cada paleta para previsualizar el vibe con fidelidad antes de pulsarlo.
 */
@Composable
private fun ThemeVibeMiniCanvas(
    preset: ThemePresetOption,
    palette: ArixuPalette,
    selected: Boolean,
    activeBadgeLabel: String,
    modifier: Modifier = Modifier,
) {
    val canvasShape = RoundedCornerShape(10.dp)
    val bgBrush = when (preset) {
        ThemePresetOption.METEOR_SHOWER -> Brush.linearGradient(
            colors = listOf(
                palette.background,
                palette.surfaceElevated,
                palette.accentActive.copy(alpha = 0.22f),
            ),
        )
        ThemePresetOption.EMERALD -> Brush.linearGradient(
            colors = listOf(
                palette.background,
                palette.surface,
                palette.accentActive.copy(alpha = 0.16f),
            ),
        )
        else -> Brush.verticalGradient(
            colors = listOf(palette.background, palette.surface),
        )
    }

    Box(
        modifier = modifier
            .clip(canvasShape)
            .background(brush = bgBrush)
            .border(1.dp, palette.borderSubtle, canvasShape)
            .padding(7.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Cabecera mini (punto de marca + líneas editoriales)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.accentActive),
                    )
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.textPrimary.copy(alpha = 0.85f)),
                    )
                }

                if (selected) {
                    SelectedCheckBadge(
                        contentDescription = activeBadgeLabel,
                        containerColor = palette.accentActive,
                        iconTint = palette.onAccentActive,
                        size = 18.dp,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.borderSubtle, CircleShape),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Mini tarjeta de reproductor con barra de progreso en el acento del tema
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(0.75.dp, palette.borderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(palette.textPrimary.copy(alpha = 0.78f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.accentActive),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(palette.borderSubtle),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.58f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(palette.accentActive),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Selector completo de **Tipografía** con:
 * - Previsualización editorial en vivo (título, verso de letra y metadatos) con transición suave (`Crossfade`).
 * - Cuadrícula 2×2 de presets donde cada opción muestra su propia familia real en el espécimen `"Aa"` y nombre.
 */
@Composable
fun TypographyPresetSelector(
    selectedFontPreset: FontPresetOption,
    subtitle: String,
    previewTag: String,
    activeBadgeLabel: String,
    onSelectFontPreset: (FontPresetOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = ArixuColors.TextSecondary,
        )

        // Previsualización en vivo con transición suave al cambiar de fuente
        TypographyLivePreviewCard(
            selectedFontPreset = selectedFontPreset,
            previewTag = previewTag,
        )

        // Cuadrícula 2×2 de familias tipográficas
        FontPresetOption.entries.chunked(2).forEach { rowOptions ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowOptions.forEach { preset ->
                    TypographyOptionCard(
                        preset = preset,
                        selected = preset == selectedFontPreset,
                        activeBadgeLabel = activeBadgeLabel,
                        onSelect = { onSelectFontPreset(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TypographyLivePreviewCard(
    selectedFontPreset: FontPresetOption,
    previewTag: String,
) {
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = ArixuColors.SurfaceElevated,
        border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.34f)),
    ) {
        Crossfade(
            targetState = selectedFontPreset,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "TypographyLivePreviewCrossfade",
        ) { preset ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ArixuColors.AccentActive),
                        )
                        Text(
                            text = previewTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = ArixuColors.AccentActive,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = preset.specimenTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArixuColors.TextMuted,
                        maxLines = 1,
                    )
                }

                Text(
                    text = "Operación Temazo · En Directo",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArixuColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "«Sube el volumen, la comunidad no duerme esta noche.»",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = ArixuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "02:41 · LETRAS SINCRONIZADAS",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArixuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = preset.shortName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArixuColors.AccentInfo,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TypographyOptionCard(
    preset: FontPresetOption,
    selected: Boolean,
    activeBadgeLabel: String,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val specimenFonts = rememberArixuFontPair(preset)
    val cardShape = RoundedCornerShape(14.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) ArixuColors.AccentActive else ArixuColors.BorderSubtle,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "FontBorder_${preset.name}",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            ArixuColors.AccentActive.copy(alpha = if (ArixuColors.IsDark) 0.13f else 0.09f)
        } else {
            ArixuColors.SurfaceElevated.copy(alpha = if (ArixuColors.IsDark) 0.70f else 0.72f)
        },
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "FontContainer_${preset.name}",
    )
    val specimenBg by animateColorAsState(
        targetValue = if (selected) ArixuColors.AccentActive else ArixuColors.Surface,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "FontSpecimenBg_${preset.name}",
    )
    val specimenInk by animateColorAsState(
        targetValue = if (selected) ArixuColors.OnAccentActive else ArixuColors.TextPrimary,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "FontSpecimenInk_${preset.name}",
    )

    Surface(
        modifier = modifier
            .clip(cardShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            ),
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = specimenBg,
                    border = if (selected) null else BorderStroke(1.dp, ArixuColors.BorderSubtle),
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = specimenFonts.heading,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (preset == FontPresetOption.COMPACT_TECH) 17.sp else 19.sp,
                            ),
                            color = specimenInk,
                        )
                    }
                }

                if (selected) {
                    SelectedCheckBadge(
                        contentDescription = activeBadgeLabel,
                        containerColor = ArixuColors.AccentActive,
                        iconTint = ArixuColors.OnAccentActive,
                        size = 20.dp,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.shortName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = specimenFonts.heading,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = preset.tagline,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = specimenFonts.body,
                    ),
                    color = ArixuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = preset.specimenTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = specimenFonts.body,
                        letterSpacing = 0.3.sp,
                    ),
                    color = if (selected) ArixuColors.AccentActive else ArixuColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SelectedCheckBadge(
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    size: androidx.compose.ui.unit.Dp = 22.dp,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = ArixuIcons.Check,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(size * 0.64f),
            )
        }
    }
}
