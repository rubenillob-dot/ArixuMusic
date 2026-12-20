package com.imarixu.arixumusic.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.shape.CircleShape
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
import com.imarixu.arixumusic.core.PlatformBackHandler
import com.imarixu.arixumusic.domain.i18n.AppStrings
import com.imarixu.arixumusic.domain.i18n.LocalAppStrings
import com.imarixu.arixumusic.domain.lyrics.LyricsSyncClock
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.settings.AppLanguage
import com.imarixu.arixumusic.domain.settings.AppSettingsState
import com.imarixu.arixumusic.domain.settings.FontPresetOption
import com.imarixu.arixumusic.domain.settings.LanguageGroup
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.domain.settings.ThemePresetOption
import com.imarixu.arixumusic.ui.components.ArixuBrandLogo
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.LanguageFlagIcon
import com.imarixu.arixumusic.ui.components.settings.ThemeVibePresetGrid
import com.imarixu.arixumusic.ui.components.settings.TypographyPresetSelector
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.LocalArixuThemePreset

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
    onSetThemePreset: (ThemePresetOption) -> Unit = {},
    onSetFontPreset: (FontPresetOption) -> Unit = {},
    onToggleDarkLight: () -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit = {},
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
    dailyMoodStatusSummary: String? = null,
    onOpenDailyMoodCheckIn: (() -> Unit)? = null,
    onResetDailyMoodCheckIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var pendingConfirm by remember { mutableStateOf<PendingConfirmation?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var isLanguageMenuOpen by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current

    PlatformBackHandler(enabled = isLanguageMenuOpen) {
        isLanguageMenuOpen = false
    }

    Crossfade(
        targetState = isLanguageMenuOpen,
        animationSpec = tween(durationMillis = 180),
        label = "SettingsOrLanguageSubMenu",
        modifier = modifier.fillMaxSize(),
    ) { showingLanguageMenu ->
        if (showingLanguageMenu) {
            LanguageSelectionSubScreen(
                selectedLanguage = settings.appLanguage,
                strings = strings,
                onBack = { isLanguageMenuOpen = false },
                onSelectLanguage = { language ->
                    onSetAppLanguage(language)
                },
            )
            return@Crossfade
        }

    LazyColumn(
        modifier = Modifier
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
                        contentDescription = strings.actionBack,
                        tint = ArixuColors.TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = strings.settingsSubtitle,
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

        // 1. APARIENCIA Y TEMAS / VIBES
        item(key = "section-appearance") {
            val activePreset = LocalArixuThemePreset.current
            SettingsSectionCard(
                title = strings.settingsAppearance,
                icon = ArixuIcons.Palette,
            ) {
                ThemeVibePresetGrid(
                    activePreset = activePreset,
                    title = strings.settingsThemeVibesTitle,
                    subtitle = strings.settingsThemeVibesSubtitle,
                    activeBadgeLabel = strings.languageActiveBadge,
                    onSelectPreset = onSetThemePreset,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.settingsVisualTheme,
                        style = MaterialTheme.typography.titleSmall,
                        color = ArixuColors.TextPrimary,
                    )
                    SegmentedSelectorRow(
                        options = ThemeModeOption.entries,
                        selected = settings.themeMode,
                        labelOf = { mode ->
                            when (mode) {
                                ThemeModeOption.DARK -> strings.settingsThemeDark
                                ThemeModeOption.LIGHT -> strings.settingsThemeLight
                                ThemeModeOption.SYSTEM -> strings.settingsThemeSystem
                            }
                        },
                        onSelect = onSetThemeMode,
                    )
                }

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsSwitchRow(
                    title = strings.settingsDarkModeTitle,
                    subtitle = if (isDarkTheme) {
                        "Activo · ${activePreset.displayName}"
                    } else {
                        "Desactivado · ${activePreset.displayName}"
                    },
                    checked = isDarkTheme,
                    onCheckedChange = { onToggleDarkLight() },
                )
            }
        }

        // 2. TIPOGRAFÍA
        item(key = "section-typography") {
            SettingsSectionCard(
                title = strings.settingsTypographySection,
                icon = ArixuIcons.Typography,
            ) {
                TypographyPresetSelector(
                    selectedFontPreset = settings.fontPreset,
                    subtitle = strings.settingsTypographySubtitle,
                    previewTag = strings.settingsTypographyPreviewTag,
                    activeBadgeLabel = strings.languageActiveBadge,
                    onSelectFontPreset = onSetFontPreset,
                )
            }
        }

        // 2. IDIOMA
        item(key = "section-language") {
            SettingsSectionCard(
                title = strings.settingsLanguageSection,
                icon = ArixuIcons.Language,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { isLanguageMenuOpen = true }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LanguageFlagIcon(
                            language = settings.appLanguage,
                            width = 36.dp,
                            height = 24.dp,
                            cornerRadius = 6.dp,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = settings.appLanguage.displayNameWithRegion,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ArixuColors.TextPrimary,
                            )
                            Text(
                                text = strings.settingsLanguageSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArixuColors.TextSecondary,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ArixuColors.SurfaceElevated,
                        border = BorderStroke(1.dp, ArixuColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.settingsLanguageChangeAction,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ArixuColors.AccentActive,
                            )
                            Icon(
                                imageVector = ArixuIcons.ChevronRight,
                                contentDescription = null,
                                tint = ArixuColors.AccentActive,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. REPRODUCCIÓN Y AUDIO
        item(key = "section-playback") {
            SettingsSectionCard(
                title = strings.settingsPlaybackSection,
                icon = ArixuIcons.MusicNote,
            ) {
                SettingsSwitchRow(
                    title = strings.settingsAutoplayTitle,
                    subtitle = "Avanza automáticamente al siguiente temazo al terminar la canción actual.",
                    checked = settings.autoplayNext,
                    onCheckedChange = onSetAutoplayNext,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.settingsRepeatDefault,
                        style = MaterialTheme.typography.titleSmall,
                        color = ArixuColors.TextPrimary,
                    )
                    SegmentedSelectorRow(
                        options = RepeatMode.entries,
                        selected = settings.defaultRepeatMode,
                        labelOf = { mode ->
                            when (mode) {
                                RepeatMode.OFF -> strings.settingsRepeatOff
                                RepeatMode.ALL -> strings.settingsRepeatAll
                                RepeatMode.ONE -> strings.settingsRepeatOne
                            }
                        },
                        onSelect = onSetDefaultRepeatMode,
                    )
                }

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsSwitchRow(
                    title = strings.settingsShowLyricsTitle,
                    subtitle = "Muestra las notas de lore del directo y abre la experiencia de letras al expandir el reproductor.",
                    checked = settings.showLyricsAndLoreByDefault,
                    onCheckedChange = onSetShowLyricsAndLoreByDefault,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                LyricOffsetSettingsRow(
                    title = strings.settingsLyricOffsetTitle,
                    offsetMs = settings.lyricOffsetMs,
                    onSetOffsetMs = onSetLyricOffsetMs,
                )
            }
        }

        // 4. DATOS Y ALMACENAMIENTO
        item(key = "section-data") {
            SettingsSectionCard(
                title = strings.settingsDataSection,
                icon = ArixuIcons.Refresh,
            ) {
                SettingsSwitchRow(
                    title = strings.settingsDataSaverTitle,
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
                    title = strings.settingsConfirmClearTitle,
                    subtitle = "Muestra un aviso antes de borrar tu historial reciente o datos locales.",
                    checked = settings.confirmBeforeClearingData,
                    onCheckedChange = onSetConfirmBeforeClearingData,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsActionRow(
                    title = strings.settingsClearRecentsTitle,
                    subtitle = if (recentsCount == 0) {
                        "Tu historial reciente ya está vacío."
                    } else {
                        "$recentsCount elementos recientes guardados."
                    },
                    actionLabel = strings.actionClear,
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
                    title = strings.settingsClearCacheTitle,
                    subtitle = "Fuerza una descarga limpia desde el servidor (v$catalogVersion · $totalTracksCount temazos).",
                    actionLabel = strings.actionUpdate,
                    onClick = {
                        onClearCatalogCacheAndRefresh()
                        feedbackBanner = "Caché limpiada y catálogo actualizado."
                    },
                )
            }
        }

        // 5. PRIVACIDAD
        item(key = "section-privacy") {
            SettingsSectionCard(
                title = strings.settingsPrivacySection,
                icon = ArixuIcons.Shield,
            ) {
                SettingsSwitchRow(
                    title = strings.settingsSaveRecentsTitle,
                    subtitle = "Registra localmente las canciones reproducidas y playlists visitadas.",
                    checked = settings.saveRecentHistory,
                    onCheckedChange = onSetSaveRecentHistory,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsSwitchRow(
                    title = strings.settingsSaveFavoritesTitle,
                    subtitle = "Conserva tus $favoritesCount favoritos y listas guardadas al cerrar la app.",
                    checked = settings.persistFavoritesLocally,
                    onCheckedChange = onSetPersistFavoritesLocally,
                )

                HorizontalDivider(color = ArixuColors.BorderSubtle)

                SettingsActionRow(
                    title = strings.settingsClearAllTitle,
                    subtitle = "Elimina favoritos, listas guardadas, historial reciente y caché de catálogo en este dispositivo.",
                    actionLabel = strings.actionClear,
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

        // 5b. CHECK-IN DIARIO DE ESTADO DE ÁNIMO (acceso discreto para reabrir o reiniciar el día)
        if (onOpenDailyMoodCheckIn != null || onResetDailyMoodCheckIn != null) {
            item(key = "section-daily-mood") {
                SettingsSectionCard(
                    title = "Check-in diario de ánimo",
                    icon = ArixuIcons.Sparkles,
                ) {
                    onOpenDailyMoodCheckIn?.let { openCheckIn ->
                        SettingsActionRow(
                            title = "Reabrir vista diaria de estado de ánimo",
                            subtitle = dailyMoodStatusSummary
                                ?: "Se muestra automáticamente una vez al día al abrir ArixuMusic sin cortar tu música.",
                            actionLabel = strings.actionOpen,
                            onClick = openCheckIn,
                        )
                    }

                    if (onOpenDailyMoodCheckIn != null && onResetDailyMoodCheckIn != null) {
                        HorizontalDivider(color = ArixuColors.BorderSubtle)
                    }

                    onResetDailyMoodCheckIn?.let { resetToday ->
                        SettingsActionRow(
                            title = "Reiniciar check-in de hoy",
                            subtitle = "Limpia el estado guardado de hoy para volver a probar la aparición diaria.",
                            actionLabel = "Reiniciar",
                            onClick = {
                                resetToday()
                                feedbackBanner = "Check-in diario de hoy reiniciado."
                            },
                        )
                    }
                }
            }
        }

        // 6. INFORMACIÓN Y LEGAL
        item(key = "section-about") {
            SettingsSectionCard(
                title = strings.settingsAboutSection,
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
                        title = strings.settingsLegalInfoTitle,
                        subtitle = "Créditos de desarrollo, política frente al plagio y reporte de bugs por GitHub.",
                        actionLabel = strings.actionOpen,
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
                        text = strings.settingsResetDefaults,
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
                "Volverán el tema Clásico Arixu Morado, la tipografía Editorial, autoplay activo, calidad normal, letras/lore activos y ajustes de privacidad de serie.",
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
                    Text(strings.actionCancel, color = ArixuColors.TextSecondary)
                }
            },
        )
    }
}

/**
 * Menú dedicado de selección de idioma dentro de Ajustes, agrupado por familia lingüística
 * y con bandera vectorial nítida al lado de cada opción.
 */
@Composable
private fun LanguageSelectionSubScreen(
    selectedLanguage: AppLanguage,
    strings: AppStrings,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ArixuColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "language-top-bar") {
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
                        contentDescription = strings.actionBack,
                        tint = ArixuColors.TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.languageScreenTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArixuColors.TextPrimary,
                    )
                    Text(
                        text = strings.languageScreenSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArixuColors.TextSecondary,
                    )
                }
            }
        }

        LanguageGroup.entries.forEach { group ->
            val groupLanguages = AppLanguage.byGroup(group)
            item(key = "language-group-${group.name}") {
                SettingsSectionCard(
                    title = strings.groupLabel(group),
                    icon = ArixuIcons.Language,
                ) {
                    groupLanguages.forEachIndexed { idx, language ->
                        if (idx > 0) {
                            HorizontalDivider(color = ArixuColors.BorderSubtle)
                        }
                        LanguageOptionRow(
                            language = language,
                            selected = language == selectedLanguage,
                            activeLabel = strings.languageActiveBadge,
                            onSelect = { onSelectLanguage(language) },
                        )
                    }
                }
            }
        }

        item(key = "language-bottom-spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LanguageOptionRow(
    language: AppLanguage,
    selected: Boolean,
    activeLabel: String,
    onSelect: () -> Unit,
) {
    val rowShape = RoundedCornerShape(12.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            ),
        shape = rowShape,
        color = if (selected) {
            ArixuColors.AccentActive.copy(alpha = if (ArixuColors.IsDark) 0.14f else 0.10f)
        } else {
            Color.Transparent
        },
        border = if (selected) {
            BorderStroke(1.dp, ArixuColors.AccentActive.copy(alpha = 0.55f))
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LanguageFlagIcon(
                language = language,
                width = 36.dp,
                height = 24.dp,
                cornerRadius = 5.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = language.displayNameWithRegion,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = ArixuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = language.regionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArixuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (selected) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ArixuColors.AccentActive,
                    )
                    Surface(
                        shape = CircleShape,
                        color = ArixuColors.AccentActive,
                        modifier = Modifier.size(22.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ArixuIcons.Check,
                                contentDescription = activeLabel,
                                tint = ArixuColors.OnAccentActive,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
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
    title: String,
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
                    text = title,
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
