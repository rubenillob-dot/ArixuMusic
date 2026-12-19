package com.imarixu.arixumusic.domain.settings

import com.imarixu.arixumusic.core.AppIoDispatcher
import com.imarixu.arixumusic.data.local.LocalAppSettings
import com.imarixu.arixumusic.domain.model.RepeatMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Gestor reactivo de preferencias, apariencia y privacidad de ArixuMusic.
 * Mantiene persistencia asíncrona fuera del hilo principal sin interrumpir la reproducción.
 */
class AppSettingsManager(
    initialState: AppSettingsState = AppSettingsState.Default,
    private val localSettings: LocalAppSettings? = null,
    private val persistenceScope: CoroutineScope? = null,
    private val ioDispatcher: CoroutineDispatcher = AppIoDispatcher,
    autoHydrateSync: Boolean = true,
) {
    private val _state: MutableStateFlow<AppSettingsState>
    val state: StateFlow<AppSettingsState>
    private val persistenceMutex = Mutex()
    private var isHydrated: Boolean = false
    private var hasLocalMutation: Boolean = false

    init {
        val persisted = if (autoHydrateSync) {
            isHydrated = true
            localSettings?.load()
        } else {
            null
        }
        _state = MutableStateFlow(persisted ?: initialState)
        state = _state.asStateFlow()
    }

    suspend fun hydrate() {
        if (isHydrated || localSettings == null) return
        val persisted = persistenceMutex.withLock {
            withContext(ioDispatcher) {
                localSettings.load()
            }
        }
        isHydrated = true
        if (persisted != null && !hasLocalMutation) {
            _state.value = persisted
        }
    }

    fun setThemeMode(mode: ThemeModeOption) {
        updateAndPersist { current ->
            val safeDarkPreset = if (current.lastDarkThemePreset.isDarkPreset) {
                current.lastDarkThemePreset
            } else {
                ThemePresetOption.CLASSIC_PURPLE
            }
            when (mode) {
                ThemeModeOption.DARK -> current.copy(
                    themeMode = ThemeModeOption.DARK,
                    themePreset = safeDarkPreset,
                    lastDarkThemePreset = safeDarkPreset,
                )
                ThemeModeOption.LIGHT -> current.copy(
                    themeMode = ThemeModeOption.LIGHT,
                    themePreset = ThemePresetOption.LIGHT_EDITORIAL,
                    lastDarkThemePreset = safeDarkPreset,
                )
                ThemeModeOption.SYSTEM -> current.copy(
                    themeMode = ThemeModeOption.SYSTEM,
                    lastDarkThemePreset = safeDarkPreset,
                )
            }
        }
    }

    /** Selecciona un preset visual (vibe) y sincroniza automáticamente el modo claro/oscuro sin cortar el audio. */
    fun setThemePreset(preset: ThemePresetOption) {
        updateAndPersist { current ->
            if (preset.isDarkPreset) {
                current.copy(
                    themeMode = ThemeModeOption.DARK,
                    themePreset = preset,
                    lastDarkThemePreset = preset,
                )
            } else {
                val rememberedDark = if (current.lastDarkThemePreset.isDarkPreset) {
                    current.lastDarkThemePreset
                } else {
                    ThemePresetOption.CLASSIC_PURPLE
                }
                current.copy(
                    themeMode = ThemeModeOption.LIGHT,
                    themePreset = preset,
                    lastDarkThemePreset = rememberedDark,
                )
            }
        }
    }

    /** Cambia la familia tipográfica activa en toda la aplicación sin interrumpir la reproducción. */
    fun setFontPreset(preset: FontPresetOption) {
        updateAndPersist { it.copy(fontPreset = preset) }
    }

    fun setAppLanguage(language: AppLanguage) {
        updateAndPersist { it.copy(appLanguage = language) }
    }

    /** Alterna al instante entre modo oscuro (recuperando el último vibe oscuro) y modo claro. */
    fun toggleDarkLight(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemeModeOption.LIGHT else ThemeModeOption.DARK
        setThemeMode(next)
    }

    fun setAutoplayNext(enabled: Boolean) {
        updateAndPersist { it.copy(autoplayNext = enabled) }
    }

    fun setDefaultRepeatMode(mode: RepeatMode) {
        updateAndPersist { it.copy(defaultRepeatMode = mode) }
    }

    fun setShowLyricsAndLoreByDefault(enabled: Boolean) {
        updateAndPersist { it.copy(showLyricsAndLoreByDefault = enabled) }
    }

    fun setLyricOffsetMs(offsetMs: Long) {
        val clamped = AppSettingsState.clampLyricOffsetMs(offsetMs)
        updateAndPersist { it.copy(lyricOffsetMs = clamped) }
    }

    fun adjustLyricOffsetMs(deltaMs: Long) {
        updateAndPersist { current ->
            current.copy(lyricOffsetMs = AppSettingsState.clampLyricOffsetMs(current.lyricOffsetMs + deltaMs))
        }
    }

    fun setStreamingQuality(quality: StreamingQualityOption) {
        updateAndPersist { it.copy(streamingQuality = quality) }
    }

    fun setDataSaverMode(enabled: Boolean) {
        setStreamingQuality(
            if (enabled) StreamingQualityOption.DATA_SAVER else StreamingQualityOption.NORMAL,
        )
    }

    fun setConfirmBeforeClearingData(enabled: Boolean) {
        updateAndPersist { it.copy(confirmBeforeClearingData = enabled) }
    }

    fun setSaveRecentHistory(enabled: Boolean) {
        updateAndPersist { it.copy(saveRecentHistory = enabled) }
    }

    fun setPersistFavoritesLocally(enabled: Boolean) {
        updateAndPersist { it.copy(persistFavoritesLocally = enabled) }
    }

    fun resetToDefaults() {
        updateAndPersist { AppSettingsState.Default }
    }

    private fun updateAndPersist(transform: (AppSettingsState) -> AppSettingsState) {
        hasLocalMutation = true
        var nextState: AppSettingsState? = null
        _state.update { current ->
            transform(current).also { nextState = it }
        }
        val toSave = nextState ?: return
        val store = localSettings ?: return
        val scope = persistenceScope
        if (scope != null) {
            scope.launch(ioDispatcher) {
                persistenceMutex.withLock { store.save(toSave) }
            }
        } else {
            store.save(toSave)
        }
    }
}
