package com.rusevluka.nightlog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rusevluka.nightlog.NightLogApp
import com.rusevluka.nightlog.data.SleepPreferences
import com.rusevluka.nightlog.data.SleepRepository
import com.rusevluka.nightlog.data.SleepSessionEntity
import com.rusevluka.nightlog.domain.SleepStats
import com.rusevluka.nightlog.domain.SleepStatsCalculator
import com.rusevluka.nightlog.domain.SleepTag
import com.rusevluka.nightlog.domain.StatsRange
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
    ALL("All"),
    GREAT("Good (4–5★)"),
    LOW("Low (1–2★)")
}

sealed interface SleepEditorMode {
    data class CompletingActive(
        val startMillis: Long,
        val endMillis: Long
    ) : SleepEditorMode

    data class CreatingManual(
        val defaultStartMillis: Long,
        val defaultEndMillis: Long
    ) : SleepEditorMode

    data class EditingExisting(
        val session: SleepSessionEntity
    ) : SleepEditorMode
}

data class NightLogUiState(
    val isLoading: Boolean = true,
    val sessions: List<SleepSessionEntity> = emptyList(),
    val activeSleepStartMillis: Long? = null,
    val sleepGoalMinutes: Int = SleepPreferences.DEFAULT_SLEEP_GOAL_MINUTES,
    val selectedStatsRange: StatsRange = StatsRange.WEEK,
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val editorMode: SleepEditorMode? = null,
    val weeklyStats: SleepStats = SleepStats(),
    val selectedRangeStats: SleepStats = SleepStats(),
    val currentStreakDays: Int = 0
) {
    val lastSession: SleepSessionEntity?
        get() = sessions.firstOrNull()

    val filteredHistory: List<SleepSessionEntity>
        get() = when (historyFilter) {
            HistoryFilter.ALL -> sessions
            HistoryFilter.GREAT -> sessions.filter { it.quality >= 4 }
            HistoryFilter.LOW -> sessions.filter { it.quality <= 2 }
        }
}

class SleepViewModel(
    private val repository: SleepRepository
) : ViewModel() {

    private val selectedStatsRange = MutableStateFlow(StatsRange.WEEK)
    private val historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val editorMode = MutableStateFlow<SleepEditorMode?>(null)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val persistedFlow = combine(
        repository.observeSessions(),
        repository.observeActiveSleepStart(),
        repository.observeSleepGoalMinutes()
    ) { sessions, activeStart, goalMinutes ->
        Triple(sessions, activeStart, goalMinutes)
    }

    private val controlsFlow = combine(
        selectedStatsRange,
        historyFilter,
        editorMode
    ) { range, filter, editor ->
        Triple(range, filter, editor)
    }

    val uiState: StateFlow<NightLogUiState> = combine(
        persistedFlow,
        controlsFlow
    ) { (sessions, activeStart, goalMinutes), (range, filter, editor) ->
        val now = System.currentTimeMillis()
        val weekFiltered = SleepStatsCalculator.filterByRange(sessions, StatsRange.WEEK, now)
        val rangeFiltered = SleepStatsCalculator.filterByRange(sessions, range, now)

        NightLogUiState(
            isLoading = false,
            sessions = sessions,
            activeSleepStartMillis = activeStart,
            sleepGoalMinutes = goalMinutes,
            selectedStatsRange = range,
            historyFilter = filter,
            editorMode = editor,
            weeklyStats = SleepStatsCalculator.calculate(weekFiltered, goalMinutes),
            selectedRangeStats = SleepStatsCalculator.calculate(rangeFiltered, goalMinutes),
            currentStreakDays = SleepStatsCalculator.calculateLoggingStreakDays(sessions, now)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NightLogUiState()
    )

    fun startSleepTimer() {
        viewModelScope.launch {
            repository.startSleep(System.currentTimeMillis())
            _snackbarMessage.tryEmit("Sleep timer started. Sleep well!")
        }
    }

    fun requestWakeUpCheckIn() {
        val activeStart = uiState.value.activeSleepStartMillis ?: return
        val now = System.currentTimeMillis()
        val adjustedEnd = if (now <= activeStart) activeStart + 60_000L else now
        editorMode.value = SleepEditorMode.CompletingActive(
            startMillis = activeStart,
            endMillis = adjustedEnd
        )
    }

    fun cancelActiveSleep() {
        viewModelScope.launch {
            repository.cancelActiveSleep()
            _snackbarMessage.tryEmit("Active sleep session cancelled")
        }
    }

    fun openManualEntry() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val defaultEnd = today.atTime(LocalTime.of(7, 0)).atZone(zone).toInstant().toEpochMilli()
        val now = System.currentTimeMillis()
        val wakeMillis = minOf(defaultEnd, now)
        val startMillis = wakeMillis - (8L * 60L * 60L * 1_000L)
        editorMode.value = SleepEditorMode.CreatingManual(
            defaultStartMillis = startMillis,
            defaultEndMillis = wakeMillis
        )
    }

    fun openEditSession(session: SleepSessionEntity) {
        editorMode.value = SleepEditorMode.EditingExisting(session)
    }

    fun dismissEditor() {
        editorMode.value = null
    }

    fun saveFromEditor(
        sleepStartEpochMillis: Long,
        wakeEndEpochMillis: Long,
        quality: Int,
        tags: Set<SleepTag>,
        notes: String
    ) {
        val mode = editorMode.value ?: return
        viewModelScope.launch {
            when (mode) {
                is SleepEditorMode.CompletingActive -> {
                    repository.saveSession(
                        sleepStartEpochMillis = sleepStartEpochMillis,
                        wakeEndEpochMillis = wakeEndEpochMillis,
                        quality = quality,
                        tags = tags,
                        notes = notes,
                        clearActiveTimer = true
                    )
                    _snackbarMessage.tryEmit("Sleep logged — good morning!")
                }
                is SleepEditorMode.CreatingManual -> {
                    repository.saveSession(
                        sleepStartEpochMillis = sleepStartEpochMillis,
                        wakeEndEpochMillis = wakeEndEpochMillis,
                        quality = quality,
                        tags = tags,
                        notes = notes,
                        clearActiveTimer = false
                    )
                    _snackbarMessage.tryEmit("Sleep entry added")
                }
                is SleepEditorMode.EditingExisting -> {
                    repository.saveSession(
                        id = mode.session.id,
                        sleepStartEpochMillis = sleepStartEpochMillis,
                        wakeEndEpochMillis = wakeEndEpochMillis,
                        quality = quality,
                        tags = tags,
                        notes = notes,
                        clearActiveTimer = false
                    )
                    _snackbarMessage.tryEmit("Sleep entry updated")
                }
            }
            editorMode.value = null
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if ((editorMode.value as? SleepEditorMode.EditingExisting)?.session?.id == sessionId) {
                editorMode.value = null
            }
            _snackbarMessage.tryEmit("Sleep entry deleted")
        }
    }

    fun setStatsRange(range: StatsRange) {
        selectedStatsRange.value = range
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        historyFilter.value = filter
    }

    fun updateSleepGoal(minutes: Int) {
        viewModelScope.launch {
            repository.updateSleepGoal(minutes)
        }
    }

    fun buildCsvExport(): String {
        return SleepStatsCalculator.exportToCsv(uiState.value.sessions)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as NightLogApp
                SleepViewModel(app.repository)
            }
        }
    }
}
