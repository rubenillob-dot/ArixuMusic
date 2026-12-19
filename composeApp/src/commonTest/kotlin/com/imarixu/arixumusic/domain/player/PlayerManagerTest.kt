package com.imarixu.arixumusic.domain.player

import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.domain.model.RepeatMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerManagerTest {

    private val repository = MockCatalogRepository()

    @Test
    fun nextAdvancesSequentiallyAndStopsAtEndWhenRepeatOff() = runTest {
        val tracks = repository.getCatalog().tracks.take(3)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(controller = controller, scope = backgroundScope)

        manager.playQueue(tracks, startIndex = 0)
        runCurrent()

        assertEquals(tracks[0].id, manager.state.value.currentTrack?.id)
        assertEquals(0, manager.state.value.currentIndex)
        assertTrue(manager.state.value.isPlaying)

        manager.next()
        runCurrent()
        assertEquals(tracks[1].id, manager.state.value.currentTrack?.id)
        assertEquals(1, manager.state.value.currentIndex)

        manager.next()
        runCurrent()
        assertEquals(tracks[2].id, manager.state.value.currentTrack?.id)
        assertEquals(2, manager.state.value.currentIndex)

        // Al llegar al final con RepeatMode.OFF no vuelve al principio y pausa
        manager.next()
        runCurrent()
        assertEquals(tracks[2].id, manager.state.value.currentTrack?.id)
        assertFalse(manager.state.value.isPlaying)
    }

    @Test
    fun nextWrapsAroundWhenRepeatAllIsEnabled() = runTest {
        val tracks = repository.getCatalog().tracks.take(3)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(controller = controller, scope = backgroundScope)

        manager.setRepeatMode(RepeatMode.ALL)
        manager.playQueue(tracks, startIndex = 2)
        runCurrent()

        assertEquals(RepeatMode.ALL, controller.lastRepeatMode)
        assertEquals(tracks[2].id, manager.state.value.currentTrack?.id)

        manager.next()
        runCurrent()
        assertEquals(tracks[0].id, manager.state.value.currentTrack?.id)
        assertEquals(0, manager.state.value.currentIndex)
        assertTrue(manager.state.value.isPlaying)
    }

    @Test
    fun naturalTrackCompletionReplaysCurrentTrackWhenRepeatOne() = runTest {
        val tracks = repository.getCatalog().tracks.take(3)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(controller = controller, scope = backgroundScope)

        manager.setRepeatMode(RepeatMode.ONE)
        manager.playQueue(tracks, startIndex = 1)
        runCurrent()

        controller.emitProgress(90_000L)
        runCurrent()
        assertEquals(90_000L, manager.state.value.progressMs)

        // Cuando la pista termina naturalmente con RepeatMode.ONE, reinicia la misma pista
        controller.simulateTrackEnded()
        runCurrent()

        assertEquals(tracks[1].id, manager.state.value.currentTrack?.id)
        assertEquals(1, manager.state.value.currentIndex)
        assertEquals(0L, manager.state.value.progressMs)
        assertTrue(manager.state.value.isPlaying)
        assertEquals(listOf(tracks[1].id, tracks[1].id), controller.playedTrackIds)
    }

    @Test
    fun previousRestartsCurrentTrackAfterThresholdOtherwiseGoesBack() = runTest {
        val tracks = repository.getCatalog().tracks.take(3)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(
            controller = controller,
            scope = backgroundScope,
            restartTrackThresholdMs = 3_000L,
        )

        manager.playQueue(tracks, startIndex = 1)
        runCurrent()

        // Superado el umbral (> 3s): previous() reinicia la pista actual en 0ms
        controller.emitProgress(8_500L)
        runCurrent()
        manager.previous()
        runCurrent()

        assertEquals(tracks[1].id, manager.state.value.currentTrack?.id)
        assertEquals(0L, manager.state.value.progressMs)

        // Dentro del umbral (<= 3s): previous() retrocede a la pista anterior
        controller.emitProgress(1_200L)
        runCurrent()
        manager.previous()
        runCurrent()

        assertEquals(tracks[0].id, manager.state.value.currentTrack?.id)
        assertEquals(0, manager.state.value.currentIndex)

        // En la primera pista con RepeatMode.ALL: previous() salta a la última
        manager.setRepeatMode(RepeatMode.ALL)
        controller.emitProgress(500L)
        runCurrent()
        manager.previous()
        runCurrent()

        assertEquals(tracks[2].id, manager.state.value.currentTrack?.id)
        assertEquals(2, manager.state.value.currentIndex)
    }

    @Test
    fun shuffleKeepsCurrentTrackFirstVisitsAllTracksAndRestoresOriginalOrder() = runTest {
        val tracks = repository.getCatalog().tracks
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(
            controller = controller,
            scope = backgroundScope,
            random = Random(seed = 42),
        )

        manager.playQueue(tracks, startIndex = 2)
        runCurrent()
        val anchorId = tracks[2].id

        manager.toggleShuffle()
        runCurrent()

        val shuffleState = manager.state.value.shuffleState
        assertTrue(shuffleState.isEnabled)
        assertEquals(tracks.size, shuffleState.shuffledTrackIds.size)
        assertEquals(anchorId, shuffleState.shuffledTrackIds.first())
        assertEquals(tracks.map { it.id }.toSet(), shuffleState.shuffledTrackIds.toSet())

        // Recorrer la cola completa en modo aleatorio debe seguir exactamente shuffledTrackIds
        val visited = mutableListOf(manager.state.value.currentTrack!!.id)
        repeat(tracks.size - 1) {
            manager.next()
            runCurrent()
            visited += manager.state.value.currentTrack!!.id
        }
        assertEquals(shuffleState.shuffledTrackIds, visited)

        // Al desactivar aleatorio se mantiene la pista actual y su índice real en la cola original
        val currentIdBeforeDisable = manager.state.value.currentTrack!!.id
        val expectedOriginalIndex = tracks.indexOfFirst { it.id == currentIdBeforeDisable }
        manager.toggleShuffle()
        runCurrent()

        assertFalse(manager.state.value.shuffleState.isEnabled)
        assertEquals(currentIdBeforeDisable, manager.state.value.currentTrack?.id)
        assertEquals(expectedOriginalIndex, manager.state.value.currentIndex)
        assertEquals(tracks.map { it.id }, controller.lastQueuedTrackIds)
    }

    @Test
    fun cycleRepeatModeProgressErrorsAndDisposeWorkProperly() = runTest {
        val tracks = repository.getCatalog().tracks.take(2)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(controller = controller, scope = backgroundScope)

        assertEquals(RepeatMode.OFF, manager.state.value.repeatMode)
        manager.cycleRepeatMode()
        assertEquals(RepeatMode.ALL, manager.state.value.repeatMode)
        manager.cycleRepeatMode()
        assertEquals(RepeatMode.ONE, manager.state.value.repeatMode)
        manager.cycleRepeatMode()
        assertEquals(RepeatMode.OFF, manager.state.value.repeatMode)

        manager.playQueue(tracks, startIndex = 0)
        runCurrent()

        // Seek acotado a rango válido
        manager.seekTo(-500L)
        runCurrent()
        assertEquals(0L, manager.state.value.progressMs)

        manager.seekTo(tracks[0].durationSec * 1_000L + 10_000L)
        runCurrent()
        assertEquals(tracks[0].durationSec * 1_000L, manager.state.value.progressMs)

        // Propagación y limpieza de errores desde el controlador
        controller.emitError("Sin conexión al servidor de audio")
        runCurrent()
        assertEquals("Sin conexión al servidor de audio", manager.state.value.errorMessage)
        assertFalse(manager.state.value.isPlaying)

        manager.play()
        runCurrent()
        assertNull(manager.state.value.errorMessage)
        assertTrue(manager.state.value.isPlaying)

        // Transición externa desde notificación/pantalla de bloqueo
        controller.simulateExternalTrackTransition(tracks[1])
        runCurrent()
        assertEquals(tracks[1].id, manager.state.value.currentTrack?.id)
        assertEquals(1, manager.state.value.currentIndex)

        manager.dispose()
        assertTrue(controller.isDisposed)
    }

    @Test
    fun progressTicksUpdateProgressStateWithoutReEmittingMetaState() = runTest {
        val tracks = repository.getCatalog().tracks.take(2)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(controller = controller, scope = backgroundScope)

        manager.playQueue(tracks, startIndex = 0)
        runCurrent()

        var metaEmissions = 0
        var progressEmissions = 0

        val metaJob = backgroundScope.launch {
            manager.metaState.collect { metaEmissions++ }
        }
        val progressJob = backgroundScope.launch {
            manager.progressState.collect { progressEmissions++ }
        }
        runCurrent()

        val initialMetaEmissions = metaEmissions
        val initialProgressEmissions = progressEmissions

        listOf(1_000L, 2_000L, 3_000L, 4_000L, 5_000L).forEach { position ->
            controller.emitProgress(position)
            runCurrent()
        }

        // Los ticks de tiempo solo deben actualizar progressState, nunca metaState
        assertEquals(initialMetaEmissions, metaEmissions)
        assertEquals(initialProgressEmissions + 5, progressEmissions)
        assertEquals(5_000L, manager.progressState.value.progressMs)

        // Un seek explícito incrementa seekGeneration y conserva el trackId activo
        val seekGenBefore = manager.progressState.value.seekGeneration
        manager.seekTo(25_000L)
        runCurrent()
        assertTrue(manager.progressState.value.seekGeneration > seekGenBefore)
        assertEquals(25_000L, manager.progressState.value.progressMs)
        assertEquals(tracks[0].id, manager.progressState.value.trackId)

        // Al cambiar de pista se reinicia el progreso a 0ms y se actualiza el trackId del progreso
        val seekGenBeforeNext = manager.progressState.value.seekGeneration
        manager.next()
        runCurrent()
        assertEquals(tracks[1].id, manager.progressState.value.trackId)
        assertEquals(0L, manager.progressState.value.progressMs)
        assertTrue(manager.progressState.value.seekGeneration > seekGenBeforeNext)

        metaJob.cancel()
        progressJob.cancel()
    }

    @Test
    fun volumeControlClampsRangeAndDoesNotInterruptPlayback() = runTest {
        val tracks = repository.getCatalog().tracks.take(2)
        val controller = FakeAudioPlayerController()
        val manager = PlayerManager(controller = controller, scope = backgroundScope)

        manager.playQueue(tracks, startIndex = 0)
        runCurrent()
        assertTrue(manager.state.value.isPlaying)
        assertEquals(1f, manager.volumeState.value)

        manager.setVolume(0.45f)
        assertEquals(0.45f, manager.volumeState.value, absoluteTolerance = 0.001f)
        assertTrue(manager.state.value.isPlaying)

        manager.adjustVolume(-0.20f)
        assertEquals(0.25f, manager.volumeState.value, absoluteTolerance = 0.001f)

        manager.setVolume(2.5f)
        assertEquals(1f, manager.volumeState.value, absoluteTolerance = 0.001f)

        manager.setVolume(-0.4f)
        assertEquals(0f, manager.volumeState.value, absoluteTolerance = 0.001f)
        assertTrue(manager.state.value.isPlaying)
    }
}
