package com.imarixu.arixumusic.domain.mood

import com.imarixu.arixumusic.core.AppIoDispatcher
import com.imarixu.arixumusic.core.currentLocalDateIso
import com.imarixu.arixumusic.data.local.LocalDailyMoodCheckIn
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
 * Gestor reactivo del check-in diario de estado de ánimo de ArixuMusic.
 *
 * Reglas de aparición diaria:
 * - Evalúa la fecha local `YYYY-MM-DD` (sin red) al hidratar la app.
 * - Si no existe registro para el día actual, muestra la vista una sola vez automáticamente.
 * - Si el usuario elige una emoción hoy o pulsa **No me interesa**, persiste el estado del día
 *   y no vuelve a mostrarse hasta el día siguiente (salvo reapertura manual o reinicio).
 */
class DailyMoodManager(
    private val localStorage: LocalDailyMoodCheckIn? = null,
    private val persistenceScope: CoroutineScope? = null,
    private val ioDispatcher: CoroutineDispatcher = AppIoDispatcher,
    private val dateProvider: () -> String = ::currentLocalDateIso,
    autoHydrateSync: Boolean = true,
) {
    private val _state: MutableStateFlow<DailyMoodUiState>
    val state: StateFlow<DailyMoodUiState>
    private val persistenceMutex = Mutex()
    private var isHydrated: Boolean = false
    private var hasLocalMutation: Boolean = false

    init {
        val today = dateProvider()
        if (autoHydrateSync) {
            isHydrated = true
            val persisted = localStorage?.load()
            val todayRecord = persisted?.takeIf { it.dateIso == today }
            _state = MutableStateFlow(
                DailyMoodUiState(
                    isHydrated = true,
                    todayIso = today,
                    todayRecord = todayRecord,
                    isVisible = todayRecord == null,
                    isManualOpen = false,
                ),
            )
        } else {
            _state = MutableStateFlow(
                DailyMoodUiState(
                    isHydrated = false,
                    todayIso = today,
                    todayRecord = null,
                    isVisible = false,
                    isManualOpen = false,
                ),
            )
        }
        state = _state.asStateFlow()
    }

    /**
     * Hidrata la persistencia local fuera del hilo principal y decide si debe abrirse hoy.
     */
    suspend fun hydrate() {
        if (isHydrated) return
        val today = dateProvider()
        val persisted = if (localStorage != null) {
            persistenceMutex.withLock {
                withContext(ioDispatcher) {
                    localStorage.load()
                }
            }
        } else {
            null
        }
        isHydrated = true
        if (hasLocalMutation) {
            _state.update { it.copy(isHydrated = true, todayIso = today) }
            return
        }
        val todayRecord = persisted?.takeIf { it.dateIso == today }
        _state.value = DailyMoodUiState(
            isHydrated = true,
            todayIso = today,
            todayRecord = todayRecord,
            isVisible = todayRecord == null,
            isManualOpen = false,
        )
    }

    /**
     * Guarda que el usuario ya completó su emoción de hoy sin cerrar aún la tarjeta de recomendación.
     */
    fun recordMoodSelection(
        mood: MoodEmotion,
        recommendedTrackId: String? = null,
    ) {
        val today = dateProvider()
        val record = DailyMoodCheckInRecord(
            dateIso = today,
            status = DailyMoodStatus.COMPLETED,
            selectedMoodId = mood.id,
            recommendedTrackId = recommendedTrackId,
        )
        hasLocalMutation = true
        _state.update { current ->
            current.copy(
                isHydrated = true,
                todayIso = today,
                todayRecord = record,
            )
        }
        persistRecord(record)
    }

    /**
     * Marca el día como descartado ("No me interesa") y cierra la vista al instante.
     */
    fun dismissNotInterested() {
        val today = dateProvider()
        val record = DailyMoodCheckInRecord(
            dateIso = today,
            status = DailyMoodStatus.DISMISSED,
        )
        hasLocalMutation = true
        _state.update { current ->
            current.copy(
                isHydrated = true,
                todayIso = today,
                todayRecord = record,
                isVisible = false,
                isManualOpen = false,
            )
        }
        persistRecord(record)
    }

    /**
     * Cierra la capa visual para entrar en la app principal (manteniendo el estado ya guardado hoy;
     * si se abrió automáticamente y se cierra sin elegir emoción, lo marca como descartado hoy).
     */
    fun closeOverlay() {
        val current = _state.value
        val today = dateProvider()
        if (current.todayRecord == null || current.todayRecord.dateIso != today) {
            dismissNotInterested()
        } else {
            _state.update { it.copy(isVisible = false, isManualOpen = false) }
        }
    }

    /**
     * Permite reabrir la vista manualmente desde Configuración o Inicio para probarla o cambiar de mood.
     */
    fun openManually() {
        val today = dateProvider()
        hasLocalMutation = true
        _state.update { current ->
            val stillToday = current.todayRecord?.takeIf { it.dateIso == today }
            current.copy(
                isHydrated = true,
                todayIso = today,
                todayRecord = stillToday,
                isVisible = true,
                isManualOpen = true,
            )
        }
    }

    /**
     * Borra la persistencia del día actual (útil al borrar datos locales o para pruebas en Android Studio).
     */
    fun resetTodayState(reopenImmediately: Boolean = false) {
        val today = dateProvider()
        hasLocalMutation = true
        _state.update { current ->
            current.copy(
                isHydrated = true,
                todayIso = today,
                todayRecord = null,
                isVisible = reopenImmediately,
                isManualOpen = false,
            )
        }
        clearPersistedRecord()
    }

    private fun persistRecord(record: DailyMoodCheckInRecord) {
        val store = localStorage ?: return
        val scope = persistenceScope
        if (scope != null) {
            scope.launch(ioDispatcher) {
                persistenceMutex.withLock { store.save(record) }
            }
        } else {
            store.save(record)
        }
    }

    private fun clearPersistedRecord() {
        val store = localStorage ?: return
        val scope = persistenceScope
        if (scope != null) {
            scope.launch(ioDispatcher) {
                persistenceMutex.withLock { store.clear() }
            }
        } else {
            store.clear()
        }
    }
}
