package com.imarixu.arixumusic.domain.mood

import com.imarixu.arixumusic.core.DayPeriod
import com.imarixu.arixumusic.core.dayPeriodForHour
import com.imarixu.arixumusic.core.timeOfDayPillLabel
import com.imarixu.arixumusic.data.local.InMemoryKeyValueStorage
import com.imarixu.arixumusic.data.local.LocalDailyMoodCheckIn
import com.imarixu.arixumusic.data.local.StorageIntegrityEnvelope
import com.imarixu.arixumusic.data.repository.GeneratedCommunityCatalog
import com.imarixu.arixumusic.ui.navigation.ArixuNavigationTarget
import com.imarixu.arixumusic.ui.navigation.ArixuRouter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DailyMoodCheckInTest {

    @Test
    fun storageKeyPassesIntegrityNamespaceRules() {
        assertTrue(StorageIntegrityEnvelope.isAllowedKey(LocalDailyMoodCheckIn.KEY_DAILY_MOOD_CHECKIN))
    }

    @Test
    fun appearsOncePerDayAndStaysHiddenAfterMoodSelectionUntilNextDay() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val rawStorage = InMemoryKeyValueStorage()
        val localStore = LocalDailyMoodCheckIn(rawStorage)
        var fakeToday = "2026-12-20"

        // 1. Primera apertura del día -> debe mostrarse tras hidratar
        val firstSession = DailyMoodManager(
            localStorage = localStore,
            ioDispatcher = dispatcher,
            dateProvider = { fakeToday },
            autoHydrateSync = false,
        )
        assertFalse(firstSession.state.value.isVisible)
        firstSession.hydrate()
        assertTrue(firstSession.state.value.isHydrated)
        assertTrue(firstSession.state.value.isVisible)

        // Usuario elige emoción hoy y luego entra en la app
        firstSession.recordMoodSelection(MoodEmotion.HYPE_STREAM, recommendedTrackId = "trk-ot-arixu-en-la-casa")
        assertTrue(firstSession.state.value.isCompletedToday)
        assertTrue(firstSession.state.value.isVisible, "Debe permanecer visible mientras ve su recomendación")
        firstSession.closeOverlay()
        assertFalse(firstSession.state.value.isVisible)

        // 2. Segunda apertura el mismo día -> NO vuelve a mostrarse
        val sameDayReopen = DailyMoodManager(
            localStorage = localStore,
            ioDispatcher = dispatcher,
            dateProvider = { fakeToday },
            autoHydrateSync = false,
        )
        sameDayReopen.hydrate()
        assertFalse(sameDayReopen.state.value.isVisible)
        assertEquals(DailyMoodStatus.COMPLETED, sameDayReopen.state.value.todayRecord?.status)
        assertEquals(MoodEmotion.HYPE_STREAM, sameDayReopen.state.value.todayRecord?.selectedMood)

        // 3. Apertura al día siguiente -> vuelve a aparecer automáticamente
        fakeToday = "2026-12-21"
        val nextDaySession = DailyMoodManager(
            localStorage = localStore,
            ioDispatcher = dispatcher,
            dateProvider = { fakeToday },
            autoHydrateSync = false,
        )
        nextDaySession.hydrate()
        assertTrue(nextDaySession.state.value.isVisible)
        assertNull(nextDaySession.state.value.todayRecord)
    }

    @Test
    fun dismissNotInterestedHidesImmediatelyAndPersistsForToday() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val localStore = LocalDailyMoodCheckIn(InMemoryKeyValueStorage())
        var fakeToday = "2026-12-20"

        val manager = DailyMoodManager(
            localStorage = localStore,
            ioDispatcher = dispatcher,
            dateProvider = { fakeToday },
            autoHydrateSync = false,
        )
        manager.hydrate()
        assertTrue(manager.state.value.isVisible)

        manager.dismissNotInterested()
        assertFalse(manager.state.value.isVisible)
        assertTrue(manager.state.value.isDismissedToday)

        // Reapertura el mismo día mantiene descartado
        val reopen = DailyMoodManager(
            localStorage = localStore,
            ioDispatcher = dispatcher,
            dateProvider = { fakeToday },
            autoHydrateSync = false,
        )
        reopen.hydrate()
        assertFalse(reopen.state.value.isVisible)
        assertTrue(reopen.state.value.isDismissedToday)

        // Reapertura manual desde Configuración funciona y el reinicio limpia el día
        reopen.openManually()
        assertTrue(reopen.state.value.isVisible)
        assertTrue(reopen.state.value.isManualOpen)

        reopen.resetTodayState(reopenImmediately = false)
        assertNull(localStore.load())
        assertFalse(reopen.state.value.isVisible)

        // Tras reiniciar hoy, la siguiente apertura vuelve a mostrarlo
        val afterReset = DailyMoodManager(
            localStorage = localStore,
            ioDispatcher = dispatcher,
            dateProvider = { fakeToday },
            autoHydrateSync = false,
        )
        afterReset.hydrate()
        assertTrue(afterReset.state.value.isVisible)
    }

    @Test
    fun corruptedStoredRecordIsPurgedSafely() {
        val rawStorage = InMemoryKeyValueStorage()
        rawStorage.putString(LocalDailyMoodCheckIn.KEY_DAILY_MOOD_CHECKIN, "{bad-json")
        val localStore = LocalDailyMoodCheckIn(rawStorage)

        assertNull(localStore.load())
        assertNull(rawStorage.getString(LocalDailyMoodCheckIn.KEY_DAILY_MOOD_CHECKIN))

        // Fecha malformada también se descarta de forma segura
        rawStorage.putString(
            LocalDailyMoodCheckIn.KEY_DAILY_MOOD_CHECKIN,
            """{"dateIso":"20-12-2026","status":"DISMISSED"}""",
        )
        assertNull(localStore.load())
    }

    @Test
    fun everyEmotionRecommendsRealCatalogTrackAndRotatesOptions() {
        val catalog = GeneratedCommunityCatalog.catalog
        val erasById = catalog.eras.associateBy { it.id }

        MoodEmotion.entries.forEach { mood ->
            val phrases = DailyMoodCatalog.phrasesFor(mood)
            assertTrue(phrases.size >= 5, "Mood $mood debe tener al menos 5 frases motivadoras")

            val first = DailyMoodCatalog.recommendForMood(
                mood = mood,
                availableTracks = catalog.tracks,
                erasById = erasById,
                random = Random(42),
            )
            assertNotNull(first.track, "Mood $mood debe recomendar una canción real del catálogo")
            assertFalse(first.isFallbackTrack, "Mood $mood debe coincidir con canciones reales del catálogo")
            assertTrue(first.phrase.isNotBlank())

            val second = DailyMoodCatalog.recommendForMood(
                mood = mood,
                availableTracks = catalog.tracks,
                erasById = erasById,
                excludeTrackId = first.track?.id,
                excludePhrase = first.phrase,
                random = Random(99),
            )
            assertNotNull(second.track)
            assertNotEquals(first.track?.id, second.track?.id, "Otra recomendación debe evitar repetir la misma pista")
            assertNotEquals(first.phrase, second.phrase, "Otra recomendación debe evitar repetir la misma frase")
        }
    }

    @Test
    fun recommendationHandlesLoadingOrEmptyCatalogSafely() {
        val rec = DailyMoodCatalog.recommendForMood(
            mood = MoodEmotion.RELAXED,
            availableTracks = emptyList(),
            erasById = emptyMap(),
        )
        assertNull(rec.track)
        assertTrue(rec.phrase.isNotBlank())
        assertFalse(rec.isFallbackTrack)
    }

    @Test
    fun dayPeriodAndPillLabelsCoverAllHours() {
        assertEquals(DayPeriod.MORNING, dayPeriodForHour(8))
        assertEquals("Buenos días", timeOfDayPillLabel(8))

        assertEquals(DayPeriod.AFTERNOON, dayPeriodForHour(15))
        assertEquals("Buenas tardes", timeOfDayPillLabel(15))

        assertEquals(DayPeriod.NIGHT, dayPeriodForHour(23))
        assertEquals("Buenas noches", timeOfDayPillLabel(2))
    }

    @Test
    fun routerResolvesMoodShortcutRoutes() {
        assertEquals(ArixuNavigationTarget.OpenDailyMoodCheckIn, ArixuRouter.resolveRoute("#/mood"))
        assertEquals(ArixuNavigationTarget.OpenDailyMoodCheckIn, ArixuRouter.resolveRoute("/animo"))
        assertEquals(ArixuNavigationTarget.OpenDailyMoodCheckIn, ArixuRouter.resolveRoute("checkin"))
    }
}
