package com.imarixu.arixumusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imarixu.arixumusic.domain.lyrics.LyricsSyncClock
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.settings.AppSettingsState
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.ui.components.ArixuBrandLogo
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.theme.ArixuColors

private enum class PendingConfirmation {
    CLEAR_RECENTS,
    CLEAR_ALL_DATA,
    RESET_DEFAULTS,
}

/**
 * Pantalla completa y operativa de **Configuración y privacidad** de ArixuMusic:
 * - Apariencia (Oscuro / Claro / Sistema + interruptor rápido)
 * - Reproducción y audio (Autoplay, repetición predeterminada, letras y lore por defecto)
 * - Datos y almacenamiento (Modo ahorro de datos, confirmación al limpiar, limpieza de recientes y caché)
 * - Privacidad (Registro de recientes, persistencia local de favoritos y borrado total de datos locales)
 */
@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    isDarkTheme: Boolean,
    recentsCount: Int,
    favoritesCount: Int,
    catalogVersion: Int,
    totalTracksCount: Int,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeModeOption) -> Unit,
    onToggleDarkLight: () -> Unit,
    onSetAutoplayNext: (Boolean) -> Unit,
    onSetDefaultRepeatMode: (RepeatMode) -> Unit,
    onSetShowLyricsAndLoreByDefault: (Boolean) -> Unit,
    onSetLyricOffsetMs: (Long) -> Unit = {},
    onSetDataSaverMode: (Boolean) -> Unit,
    onSetConfirmBeforeClearingData: (Boolean) -> Unit,
    onSetSaveRecentHistory: (Boolean) -> Unit,
    onSetPersistFavoritesLocally: (Boolean) -> Unit,
    onClearRecents: () -> Unit,
    onClearCatalogCacheAndRefresh: () -> Unit,
    onClearAllLocalData: () -> Unit,
    onResetDefaults: () -> Unit,
    onOpenInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingConfirm by remember { mutableStateOf<PendingConfirmation?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "settings-top-bar") {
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
                        text = "Configuración y privacidad",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = "Todos los cambios se aplican al instante sin cortar la música",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }
        }

        feedbackBanner?.let { message ->
            item(key = "settings-feedback") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ArixuColors.AccentActive.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ArixuColors.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { feedbackBanner = null },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = ArixuIcons.Close,
                                contentDescription = "Cerrar aviso",
                                tint = ArixuColors.TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 1. APARIENCIA
        item(key = "section-appearance") {
            SettingsSectionCard(
                title = "Apariencia",
                icon = if (isDarkTheme) ArixuIcons.Moon else ArixuIcons.Sun,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Tema visual",
                        style = MaterialTheme.typography.titleSmall,
                        color = ArixuColors.TextPrimary,
                    )
                    SegmentedSelectorRow(
                        options = ThemeModeOption.entries,
                        selected = settings.themeMode,
                        labelOf = { it.label },
                        onSelect = onSetThemeMode,
                    )
                }

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsSwitchRow(
                    title = "Modo oscuro",
                    subtitle = if (isDarkTheme) "Activo · Morado oscuro estilo Twitch" else "Desactivado · Modo claro activo",
                    checked = isDarkTheme,
                    onCheckedChange = { onToggleDarkLight() },
                )
            }
        }

        // 2. REPRODUCCIÓN Y AUDIO
        item(key = "section-playback") {
            SettingsSectionCard(
                title = "Reproducción y audio",
                icon = ArixuIcons.MusicNote,
            ) {
                SettingsSwitchRow(
                    title = "Reproducción continua (Autoplay)",
                    subtitle = "Avanza automáticamente al siguiente temazo al terminar la canción actual.",
                    checked = settings.autoplayNext,
                    onCheckedChange = onSetAutoplayNext,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Repetición predeterminada",
                        style = MaterialTheme.typography.titleSmall,
                        color = ArixuColors.TextPrimary,
                    )
                    SegmentedSelectorRow(
                        options = RepeatMode.entries,
                        selected = settings.defaultRepeatMode,
                        labelOf = { mode ->
                            when (mode) {
                                RepeatMode.OFF -> "Desactivada"
                                RepeatMode.ALL -> "Toda la cola"
                                RepeatMode.ONE -> "Una canción"
                            }
                        },
                        onSelect = onSetDefaultRepeatMode,
                    )
                }

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsSwitchRow(
                    title = "Mostrar letras y lore por defecto",
                    subtitle = "Muestra las notas de lore del directo y abre la experiencia de letras al expandir el reproductor.",
                    checked = settings.showLyricsAndLoreByDefault,
                    onCheckedChange = onSetShowLyricsAndLoreByDefault,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                LyricOffsetSettingsRow(
                    offsetMs = settings.lyricOffsetMs,
                    onSetOffsetMs = onSetLyricOffsetMs,
                )
            }
        }

        // 3. DATOS Y ALMACENAMIENTO
        item(key = "section-data") {
            SettingsSectionCard(
                title = "Datos y almacenamiento",
                icon = ArixuIcons.Refresh,
            ) {
                SettingsSwitchRow(
                    title = "Modo ahorro de datos",
                    subtitle = if (settings.dataSaverMode) {
                        "Activo: reduce resolución de portadas y animaciones de carga."
                    } else {
                        "Calidad normal de portadas y streaming sin restricciones."
                    },
                    checked = settings.dataSaverMode,
                    onCheckedChange = onSetDataSaverMode,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsSwitchRow(
                    title = "Confirmar antes de limpiar",
                    subtitle = "Muestra un aviso antes de borrar tu historial reciente o datos locales.",
                    checked = settings.confirmBeforeClearingData,
                    onCheckedChange = onSetConfirmBeforeClearingData,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsActionRow(
                    title = "Limpiar historial reciente",
                    subtitle = if (recentsCount == 0) {
                        "Tu historial reciente ya está vacío."
                    } else {
                        "$recentsCount elementos recientes guardados."
                    },
                    actionLabel = "Limpiar",
                    enabled = recentsCount > 0,
                    onClick = {
                        if (settings.confirmBeforeClearingData) {
                            pendingConfirm = PendingConfirmation.CLEAR_RECENTS
                        } else {
                            onClearRecents()
                            feedbackBanner = "Historial reciente limpiado."
                        }
                    },
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsActionRow(
                    title = "Limpiar caché del catálogo",
                    subtitle = "Fuerza una descarga limpia desde el servidor (v$catalogVersion · $totalTracksCount temazos).",
                    actionLabel = "Actualizar",
                    onClick = {
                        onClearCatalogCacheAndRefresh()
                        feedbackBanner = "Caché limpiada y catálogo actualizado."
                    },
                )
            }
        }

        // 4. PRIVACIDAD
        item(key = "section-privacy") {
            SettingsSectionCard(
                title = "Privacidad",
                icon = ArixuIcons.Shield,
            ) {
                SettingsSwitchRow(
                    title = "Guardar historial de recientes",
                    subtitle = "Registra localmente las canciones reproducidas y playlists visitadas.",
                    checked = settings.saveRecentHistory,
                    onCheckedChange = onSetSaveRecentHistory,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsSwitchRow(
                    title = "Guardar favoritos localmente",
                    subtitle = "Conserva tus $favoritesCount favoritos y listas guardadas al cerrar la app.",
                    checked = settings.persistFavoritesLocally,
                    onCheckedChange = onSetPersistFavoritesLocally,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsActionRow(
                    title = "Borrar todos los datos locales",
                    subtitle = "Elimina favoritos, listas guardadas, historial reciente y caché de catálogo en este dispositivo.",
                    actionLabel = "Borrar todo",
                    isDestructive = true,
                    onClick = {
                        if (settings.confirmBeforeClearingData) {
                            pendingConfirm = PendingConfirmation.CLEAR_ALL_DATA
                        } else {
                            onClearAllLocalData()
                            feedbackBanner = "Datos locales eliminados."
                        }
                    },
                )
            }
        }

        // 5. INFORMACIÓN Y LEGAL
        item(key = "section-about") {
            SettingsSectionCard(
                title = "Acerca de",
                icon = ArixuIcons.Info,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ArixuBrandLogo(
                        size = 42.dp,
                        cornerRadius = 11.dp,
                        elevated = true,
                        accentBorder = true,
                        contentDescription = "Logo de ArixuMusic",
                    )
                    SettingsActionRow(
                        title = "Información, autoría y aviso legal",
                        subtitle = "Créditos de desarrollo, política frente al plagio y reporte de bugs por GitHub.",
                        actionLabel = "Abrir",
                        onClick = onOpenInfo,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // RESTAURAR PREDETERMINADOS
        item(key = "section-reset") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (settings.confirmBeforeClearingData) {
                            pendingConfirm = PendingConfirmation.RESET_DEFAULTS
                        } else {
                            onResetDefaults()
                            feedbackBanner = "Ajustes restaurados a valores predeterminados."
                        }
                    },
                shape = RoundedCornerShape(14.dp),
                color = ArixuColors.SurfaceElevated,
                border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ArixuIcons.Refresh,
                        contentDescription = null,
                        tint = ArixuColors.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Restaurar valores predeterminados",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArixuColors.TextPrimary,
                    )
                }
            }
        }

        item(key = "settings-footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ArixuBrandLogo(
                    size = 34.dp,
                    cornerRadius = 10.dp,
                    elevated = true,
                    contentDescription = "Logo de ArixuMusic",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "ArixuMusic · Comunidad ImArixu",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ArixuColors.TextSecondary,
                    )
                    Text(
                        text = "Catálogo v$catalogVersion · $totalTracksCount pistas disponibles",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArixuColors.TextMuted,
                    )
                }
            }
        }

        item(key = "settings-bottom-spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    pendingConfirm?.let { action ->
        val (title, body, confirmLabel, destructive) = when (action) {
            PendingConfirmation.CLEAR_RECENTS -> Quad(
                "¿Limpiar historial reciente?",
                "Se borrarán las pistas y playlists recientes. Tus favoritos seguirán intactos.",
                "Limpiar",
                true,
            )
            PendingConfirmation.CLEAR_ALL_DATA -> Quad(
                "¿Borrar todos los datos locales?",
                "Se eliminarán favoritos, listas guardadas, historial reciente y la caché local del catálogo.",
                "Borrar todo",
                true,
            )
            PendingConfirmation.RESET_DEFAULTS -> Quad(
                "¿Restaurar ajustes predeterminados?",
                "Volverán el tema oscuro, autoplay activo, calidad normal, letras/lore activos y ajustes de privacidad de serie.",
                "Restaurar",
                false,
            )
        }

        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = ArixuColors.SurfaceElevated,
            title = { Text(text = title, color = ArixuColors.TextPrimary) },
            text = { Text(text = body, color = ArixuColors.TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingConfirm = null
                        when (action) {
                            PendingConfirmation.CLEAR_RECENTS -> {
                                onClearRecents()
                                feedbackBanner = "Historial reciente limpiado."
                            }
                            PendingConfirmation.CLEAR_ALL_DATA -> {
                                onClearAllLocalData()
                                feedbackBanner = "Todos los datos locales fueron borrados."
                            }
                            PendingConfirmation.RESET_DEFAULTS -> {
                                onResetDefaults()
                                feedbackBanner = "Ajustes restaurados a valores predeterminados."
                            }
                        }
                    },
                ) {
                    Text(
                        text = confirmLabel,
                        color = if (destructive) ArixuColors.Error else ArixuColors.AccentActive,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Cancelar", color = ArixuColors.TextSecondary)
                }
            },
        )
    }
}

private data class Quad(
    val first: String,
    val second: String,
    val third: String,
    val fourth: Boolean,
)

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ArixuColors.AccentActive,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ArixuColors.TextPrimary,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ArixuColors.Surface,
            border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun <T> SegmentedSelectorRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(option) },
                shape = RoundedCornerShape(10.dp),
                color = if (active) ArixuColors.AccentActive else ArixuColors.SurfaceElevated,
                border = if (active) null else BorderStroke(1.dp, ArixuColors.BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) ArixuColors.OnAccentActive else ArixuColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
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

        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ArixuColors.OnAccentActive,
                checkedTrackColor = ArixuColors.AccentActive,
                uncheckedThumbColor = ArixuColors.TextSecondary,
                uncheckedTrackColor = ArixuColors.SurfaceElevated,
                uncheckedBorderColor = ArixuColors.BorderSubtle,
            ),
        )
    }
}

@Composable
private fun LyricOffsetSettingsRow(
    offsetMs: Long,
    onSetOffsetMs: (Long) -> Unit,
) {
    val label = LyricsSyncClock.formatOffsetLabel(offsetMs)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Ajuste fino de letras (offset)",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArixuColors.TextPrimary,
                )
                Text(
                    text = "Adelanta (+) o atrasa (−) el resaltado sincronizado de la letra respecto al audio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArixuColors.TextSecondary,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (offsetMs == 0L) ArixuColors.TextSecondary else ArixuColors.AccentActive,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val step = AppSettingsState.LYRIC_OFFSET_STEP_MS
            SettingsOffsetButton(
                label = "−0.25s",
                enabled = offsetMs > AppSettingsState.MIN_LYRIC_OFFSET_MS,
                onClick = { onSetOffsetMs(AppSettingsState.clampLyricOffsetMs(offsetMs - step)) },
                modifier = Modifier.weight(1f),
            )
            SettingsOffsetButton(
                label = "Centrar (0.0s)",
                enabled = offsetMs != 0L,
                onClick = { onSetOffsetMs(0L) },
                modifier = Modifier.weight(1.2f),
            )
            SettingsOffsetButton(
                label = "+0.25s",
                enabled = offsetMs < AppSettingsState.MAX_LYRIC_OFFSET_MS,
                onClick = { onSetOffsetMs(AppSettingsState.clampLyricOffsetMs(offsetMs + step)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SettingsOffsetButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) ArixuColors.SurfaceElevated else ArixuColors.SurfaceElevated.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) ArixuColors.TextPrimary else ArixuColors.TextMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isDestructive) ArixuColors.Error else ArixuColors.TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ArixuColors.TextSecondary,
            )
        }

        val pillBg = when {
            !enabled -> ArixuColors.SurfaceElevated.copy(alpha = 0.5f)
            isDestructive -> ArixuColors.Error.copy(alpha = 0.16f)
            else -> ArixuColors.SurfaceElevated
        }
        val pillText = when {
            !enabled -> ArixuColors.TextMuted
            isDestructive -> ArixuColors.Error
            else -> ArixuColors.AccentActive
        }

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(enabled = enabled, onClick = onClick),
            shape = RoundedCornerShape(999.dp),
            color = pillBg,
            border = BorderStroke(
                1.dp,
                if (isDestructive && enabled) ArixuColors.Error.copy(alpha = 0.45f) else ArixuColors.BorderSubtle,
            ),
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = pillText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}
