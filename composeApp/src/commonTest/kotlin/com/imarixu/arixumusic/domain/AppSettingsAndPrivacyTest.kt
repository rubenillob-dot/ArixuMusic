package com.imarixu.arixumusic.domain

import com.imarixu.arixumusic.data.local.InMemoryKeyValueStorage
import com.imarixu.arixumusic.data.local.LocalAppSettings
import com.imarixu.arixumusic.data.local.LocalUserPreferences
import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.domain.i18n.AppStrings
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.model.RepeatMode
import com.imarixu.arixumusic.domain.player.FakeAudioPlayerController
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.domain.settings.AppLanguage
import com.imarixu.arixumusic.domain.settings.AppSettingsManager
import com.imarixu.arixumusic.domain.settings.AppSettingsState
import com.imarixu.arixumusic.domain.settings.FontPresetOption
import com.imarixu.arixumusic.domain.settings.LanguageGroup
import com.imarixu.arixumusic.domain.settings.StreamingQualityOption
import com.imarixu.arixumusic.domain.settings.ThemeModeOption
import com.imarixu.arixumusic.domain.settings.ThemePresetOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppSettingsAndPrivacyTest {

    @Test
    fun defaultSettingsPersistChangesAndResetToDefaults() {
        val storage = InMemoryKeyValueStorage()
        val store = LocalAppSettings(storage)
        val manager = AppSettingsManager(localSettings = store)

        // Valores predeterminados de serie
        assertEquals(ThemeModeOption.DARK, manager.state.value.themeMode)
        assertTrue(manager.state.value.autoplayNext)
        assertEquals(RepeatMode.OFF, manager.state.value.defaultRepeatMode)
        assertTrue(manager.state.value.showLyricsAndLoreByDefault)
        assertEquals(StreamingQualityOption.NORMAL, manager.state.value.streamingQuality)
        assertFalse(manager.state.value.dataSaverMode)
        assertTrue(manager.state.value.confirmBeforeClearingData)
        assertTrue(manager.state.value.saveRecentHistory)
        assertTrue(manager.state.value.persistFavoritesLocally)

        // Alternancia de tema y modificación de ajustes
        manager.toggleDarkLight(currentlyDark = true)
        manager.setAppLanguage(AppLanguage.CA_VAL)
        manager.setAutoplayNext(false)
        manager.setDefaultRepeatMode(RepeatMode.ALL)
        manager.setDataSaverMode(true)
        manager.setShowLyricsAndLoreByDefault(false)
        manager.setLyricOffsetMs(750L)
        manager.setSaveRecentHistory(false)

        // Nueva instancia restaura los valores persistidos
        val restored = AppSettingsManager(localSettings = store)
        assertEquals(ThemeModeOption.LIGHT, restored.state.value.themeMode)
        assertEquals(AppLanguage.CA_VAL, restored.state.value.appLanguage)
        assertFalse(restored.state.value.autoplayNext)
        assertEquals(RepeatMode.ALL, restored.state.value.defaultRepeatMode)
        assertTrue(restored.state.value.dataSaverMode)
        assertFalse(restored.state.value.showLyricsAndLoreByDefault)
        assertEquals(750L, restored.state.value.lyricOffsetMs)
        assertFalse(restored.state.value.saveRecentHistory)

        // Limita el offset dentro del rango seguro
        restored.setLyricOffsetMs(99_000L)
        assertEquals(AppSettingsState.MAX_LYRIC_OFFSET_MS, restored.state.value.lyricOffsetMs)
        restored.setLyricOffsetMs(-99_000L)
        assertEquals(AppSettingsState.MIN_LYRIC_OFFSET_MS, restored.state.value.lyricOffsetMs)

        // Restauración a predeterminados
        restored.resetToDefaults()
        assertEquals(AppSettingsState.Default, restored.state.value)
    }

    @Test
    fun libraryTracksRecentPlaylistsRespectsPrivacyAndClearsData() {
        val storage = InMemoryKeyValueStorage()
        val prefs = LocalUserPreferences(storage)
        val manager = LibraryManager(
            initialFavoriteTrackIds = setOf("trk-1"),
            initialSavedPlaylistIds = setOf("pl-1"),
            localPreferences = prefs,
        )

        manager.recordPlayedTrack("trk-1")
        manager.recordVisitedPlaylist("pl-1")
        assertEquals(listOf("trk-1"), manager.state.value.recentTrackIds)
        assertEquals(listOf("pl-1"), manager.state.value.recentPlaylistIds)

        // Si el usuario desactiva guardar historial, no registra nuevos elementos
        manager.configurePrivacy(saveRecentHistory = false, persistFavoritesLocally = true)
        manager.recordPlayedTrack("trk-2")
        manager.recordVisitedPlaylist("pl-2")
        assertEquals(listOf("trk-1"), manager.state.value.recentTrackIds)
        assertEquals(listOf("pl-1"), manager.state.value.recentPlaylistIds)

        // Limpiar recientes mantiene favoritos y listas guardadas
        manager.clearRecentHistory()
        assertTrue(manager.state.value.recentTrackIds.isEmpty())
        assertTrue(manager.state.value.recentPlaylistIds.isEmpty())
        assertEquals(setOf("trk-1"), manager.state.value.favoriteTrackIds)

        // Borrar todos los datos locales limpia también favoritos y snapshot persistido
        manager.clearAllLocalData()
        assertTrue(manager.state.value.favoriteTrackIds.isEmpty())
        assertTrue(manager.state.value.savedPlaylistIds.isEmpty())
        assertEquals(null, prefs.loadSnapshot())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun playerManagerRespectsAutoplayNextPreferenceOnTrackEnd() = runTest {
        val tracks = MockCatalogRepository().getCatalog().tracks.take(3)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(
            controller = controller,
            scope = backgroundScope,
        )
        manager.setAutoplayNext(false)
        manager.playQueue(tracks, startIndex = 0)
        runCurrent()
        assertEquals(tracks[0].id, manager.state.value.currentTrack?.id)
        assertTrue(manager.state.value.isPlaying)

        // Al terminar la pista con autoplay desactivado, se pausa en vez de saltar a la siguiente
        controller.simulateTrackEnded()
        runCurrent()
        assertEquals(tracks[0].id, manager.state.value.currentTrack?.id)
        assertFalse(manager.state.value.isPlaying)

        // Al reactivar autoplay, sí avanza automáticamente a la siguiente pista
        manager.setAutoplayNext(true)
        manager.play()
        runCurrent()
        controller.simulateTrackEnded()
        runCurrent()
        assertEquals(tracks[1].id, manager.state.value.currentTrack?.id)
        assertTrue(manager.state.value.isPlaying)
    }

    @Test
    fun supportsAllRequestedLanguageVariantsAndTranslations() {
        assertEquals(9, AppLanguage.entries.size)
        assertEquals(2, AppLanguage.byGroup(LanguageGroup.SPANISH).size)
        assertEquals(3, AppLanguage.byGroup(LanguageGroup.ENGLISH).size)
        assertEquals(4, AppLanguage.byGroup(LanguageGroup.OTHER).size)

        AppLanguage.entries.forEach { language ->
            val strings = AppStrings.forLanguage(language)
            assertTrue(strings.tabHome.isNotBlank(), "tabHome vacío para $language")
            assertTrue(strings.settingsLanguageSection.isNotBlank(), "settingsLanguageSection vacío para $language")
            assertTrue(strings.greetingForHour(10).isNotBlank(), "Saludo vacío para $language")
            assertTrue(language.displayNameWithRegion.isNotBlank(), "Nombre vacío para $language")
        }

        // Comprueba variantes regionales diferenciadas
        assertEquals("Favorites", AppStrings.forLanguage(AppLanguage.EN_US).libraryFilterFavorites)
        assertEquals("Favourites", AppStrings.forLanguage(AppLanguage.EN_GB).libraryFilterFavorites)
        assertEquals("G'day, Arixulito", AppStrings.forLanguage(AppLanguage.EN_AU).greetingForHour(9))
        assertEquals("Bon dia, Arixulito", AppStrings.forLanguage(AppLanguage.CA_VAL).greetingForHour(9))
    }

    @Test
    fun themeVibesAndTypographyPersistRememberLastDarkAndDecodeLegacySettings() {
        val storage = InMemoryKeyValueStorage()
        val store = LocalAppSettings(storage)
        val manager = AppSettingsManager(localSettings = store)

        // Predeterminados iniciales
        assertEquals(ThemePresetOption.CLASSIC_PURPLE, manager.state.value.themePreset)
        assertEquals(ThemePresetOption.CLASSIC_PURPLE, manager.state.value.lastDarkThemePreset)
        assertEquals(FontPresetOption.EDITORIAL_SANS, manager.state.value.fontPreset)

        // Seleccionar vibe Esmeralda y tipografía Display
        manager.setThemePreset(ThemePresetOption.EMERALD)
        manager.setFontPreset(FontPresetOption.DISPLAY_BOLD)
        assertEquals(ThemeModeOption.DARK, manager.state.value.themeMode)
        assertEquals(ThemePresetOption.EMERALD, manager.state.value.themePreset)
        assertEquals(ThemePresetOption.EMERALD, manager.state.value.lastDarkThemePreset)
        assertEquals(FontPresetOption.DISPLAY_BOLD, manager.state.value.fontPreset)

        // Alternar a modo claro conserva el último vibe oscuro (Esmeralda) y la tipografía
        manager.toggleDarkLight(currentlyDark = true)
        assertEquals(ThemeModeOption.LIGHT, manager.state.value.themeMode)
        assertEquals(ThemePresetOption.LIGHT_EDITORIAL, manager.state.value.themePreset)
        assertEquals(ThemePresetOption.EMERALD, manager.state.value.lastDarkThemePreset)
        assertEquals(FontPresetOption.DISPLAY_BOLD, manager.state.value.fontPreset)

        // Al volver a modo oscuro, recupera automáticamente Esmeralda
        manager.toggleDarkLight(currentlyDark = false)
        assertEquals(ThemeModeOption.DARK, manager.state.value.themeMode)
        assertEquals(ThemePresetOption.EMERALD, manager.state.value.themePreset)

        // Persistencia tras reinicio
        manager.setThemePreset(ThemePresetOption.METEOR_SHOWER)
        manager.setFontPreset(FontPresetOption.COMPACT_TECH)
        val restored = AppSettingsManager(localSettings = store)
        assertEquals(ThemePresetOption.METEOR_SHOWER, restored.state.value.themePreset)
        assertEquals(ThemePresetOption.METEOR_SHOWER, restored.state.value.lastDarkThemePreset)
        assertEquals(FontPresetOption.COMPACT_TECH, restored.state.value.fontPreset)

        // Compatibilidad hacia atrás con JSON v1 antiguo sin las nuevas claves
        storage.putString(
            "arixumusic.app_settings_v1",
            """{"themeMode":"LIGHT","autoplayNext":false}""",
        )
        val legacyRestored = AppSettingsManager(localSettings = store)
        assertEquals(ThemeModeOption.LIGHT, legacyRestored.state.value.themeMode)
        assertEquals(ThemePresetOption.CLASSIC_PURPLE, legacyRestored.state.value.themePreset)
        assertEquals(FontPresetOption.EDITORIAL_SANS, legacyRestored.state.value.fontPreset)
        assertFalse(legacyRestored.state.value.autoplayNext)
    }
}
