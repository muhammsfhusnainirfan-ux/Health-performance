package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RoutinePulseApp
import com.example.data.prefs.AppPreferences
import com.example.model.CheckInStatus
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.RoutineLog
import com.example.model.RoutinePreset
import com.example.model.RoutinePriority
import com.example.model.SkipReason
import com.example.model.ThemeMode
import com.example.model.TimelineEntry
import com.example.notifications.ReminderScheduler
import com.example.util.AnalyticsCalculator
import com.example.util.AnalyticsSnapshot
import com.example.util.DateUtils
import com.example.util.ExportUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusTimerState(
    val routineId: String? = null,
    val title: String = "",
    val plannedMinutes: Int = 30,
    val elapsedSeconds: Long = 0L,
    val isRunning: Boolean = false
)

sealed interface CloudSyncStatus {
    data object Idle : CloudSyncStatus
    data class Syncing(val label: String) : CloudSyncStatus
    data class Success(val message: String) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

data class MainUiState(
    val isInitialized: Boolean = false,
    val selectedDateIso: String = DateUtils.todayIso(),
    val timelineEntries: List<TimelineEntry> = emptyList(),
    val nextUpEntry: TimelineEntry? = null,
    val activeRoutines: List<RoutineBlock> = emptyList(),
    val presets: List<RoutinePreset> = emptyList(),
    val allLogs: List<RoutineLog> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val analyticsPeriodDays: Int = 7,
    val analytics: AnalyticsSnapshot = AnalyticsCalculator.compute(emptyList(), 7),
    val todayScore: Int = 0,
    val todayCompletedCount: Int = 0,
    val todayTotalCount: Int = 0
)

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val app = application as RoutinePulseApp
    private val repository = app.repository
    private val prefsRepo = app.preferencesRepository
    private val cloudRepo = app.cloudSyncRepository

    private val _selectedDateIso = MutableStateFlow(DateUtils.todayIso())
    private val _analyticsPeriodDays = MutableStateFlow(7)
    private val _isInitialized = MutableStateFlow(false)
    private val _timerState = MutableStateFlow(FocusTimerState())
    val timerState: StateFlow<FocusTimerState> = _timerState.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var timerJob: Job? = null

    val uiState: StateFlow<MainUiState> = combine(
        combine(repository.activeRoutines, repository.allLogs, repository.presets) { routines, logs, presets ->
            Triple(routines, logs, presets)
        },
        prefsRepo.preferences,
        _selectedDateIso,
        _analyticsPeriodDays,
        _isInitialized
    ) { (routines, logs, presets), prefs, dateIso, periodDays, initialized ->
        val entries = buildTimelineForDate(dateIso, routines, logs)
        val loggedToday = entries.filter { it.status.isLogged }
        val todayScore = if (loggedToday.isEmpty()) 0 else {
            loggedToday.sumOf { it.scorePercent } / loggedToday.size
        }
        val currentMin = DateUtils.currentMinuteOfDay()
        val isToday = dateIso == DateUtils.todayIso()
        val nextUp = if (isToday) {
            entries.firstOrNull { !it.status.isLogged && it.scheduledEndMinute >= currentMin }
                ?: entries.firstOrNull { !it.status.isLogged }
                ?: entries.firstOrNull()
        } else {
            entries.firstOrNull { !it.status.isLogged } ?: entries.firstOrNull()
        }
        val analytics = AnalyticsCalculator.compute(
            allLogs = logs,
            periodDays = periodDays,
            goalPercent = prefs.dailyGoalPercent,
            todayIso = DateUtils.todayIso()
        )
        MainUiState(
            isInitialized = initialized,
            selectedDateIso = dateIso,
            timelineEntries = entries,
            nextUpEntry = nextUp,
            activeRoutines = routines,
            presets = presets,
            allLogs = logs,
            preferences = prefs,
            analyticsPeriodDays = periodDays,
            analytics = analytics,
            todayScore = todayScore,
            todayCompletedCount = loggedToday.count { it.status != CheckInStatus.SKIPPED },
            todayTotalCount = entries.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isInitialized.value = true
            rescheduleLocalReminders()
        }
    }

    private fun buildTimelineForDate(
        dateIso: String,
        activeRoutines: List<RoutineBlock>,
        allLogs: List<RoutineLog>
    ): List<TimelineEntry> {
        val isoDay = DateUtils.isoDayOfWeek(dateIso)
        val logsByRoutineId = allLogs
            .filter { it.dateIso == dateIso }
            .associateBy { it.routineId }

        val activeForDay = activeRoutines.filter { isoDay in it.daysOfWeek }
        val activeIds = activeForDay.map { it.id }.toSet()

        val activeEntries = activeForDay.map { routine ->
            val log = logsByRoutineId[routine.id]
            TimelineEntry(
                routineId = routine.id,
                title = routine.title,
                category = routine.category,
                priority = routine.priority,
                scheduledStartMinute = log?.scheduledStartMinute ?: routine.startMinute,
                scheduledEndMinute = log?.scheduledEndMinute ?: routine.endMinute,
                reminderEnabled = routine.reminderEnabled,
                notes = routine.notes,
                status = log?.status ?: CheckInStatus.PENDING,
                partialPercent = log?.partialPercent ?: 0,
                actualMinutes = log?.actualMinutes ?: 0,
                skipReason = log?.skipReason,
                logNote = log?.note.orEmpty(),
                logId = log?.id ?: "${dateIso}_${routine.id}",
                isFromDeletedRoutine = false
            )
        }

        // Preserve historical logged entries even if a preset switch replaced or removed the template
        val historicalOnlyEntries = logsByRoutineId.values
            .filter { it.routineId !in activeIds && it.status.isLogged }
            .map { log ->
                TimelineEntry(
                    routineId = log.routineId,
                    title = log.routineTitle,
                    category = log.category,
                    priority = RoutinePriority.MEDIUM,
                    scheduledStartMinute = log.scheduledStartMinute,
                    scheduledEndMinute = log.scheduledEndMinute,
                    reminderEnabled = false,
                    notes = "",
                    status = log.status,
                    partialPercent = log.partialPercent,
                    actualMinutes = log.actualMinutes,
                    skipReason = log.skipReason,
                    logNote = log.note,
                    logId = log.id,
                    isFromDeletedRoutine = true
                )
            }

        return (activeEntries + historicalOnlyEntries).sortedBy { it.scheduledStartMinute }
    }

    fun selectDate(dateIso: String) {
        _selectedDateIso.value = dateIso
    }

    fun selectAnalyticsPeriod(days: Int) {
        _analyticsPeriodDays.value = days
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun logCheckIn(
        entry: TimelineEntry,
        status: CheckInStatus,
        partialPercent: Int = if (status == CheckInStatus.ON_TIME) 100 else 50,
        actualMinutes: Int? = null,
        skipReason: SkipReason? = null,
        note: String = ""
    ) {
        val dateIso = _selectedDateIso.value
        val activeRoutine = uiState.value.activeRoutines.firstOrNull { it.id == entry.routineId }
        val timerMins = if (_timerState.value.routineId == entry.routineId && _timerState.value.elapsedSeconds >= 60L) {
            (_timerState.value.elapsedSeconds / 60L).toInt().coerceAtLeast(1)
        } else null

        viewModelScope.launch {
            repository.logCheckIn(
                dateIso = dateIso,
                routine = activeRoutine,
                routineId = entry.routineId,
                fallbackTitle = entry.title,
                fallbackCategory = entry.category,
                scheduledStartMinute = entry.scheduledStartMinute,
                scheduledEndMinute = entry.scheduledEndMinute,
                status = status,
                partialPercent = partialPercent,
                actualMinutes = actualMinutes ?: timerMins,
                skipReason = skipReason,
                note = note
            )
            if (_timerState.value.routineId == entry.routineId) {
                resetTimer()
            }
            val msg = when (status) {
                CheckInStatus.ON_TIME -> "Marked On-Time (100%)"
                CheckInStatus.DELAYED -> "Marked Delayed (70%)"
                CheckInStatus.PARTIAL -> "Logged Partial (${(partialPercent * 0.6f).toInt()}%)"
                CheckInStatus.SKIPPED -> "Marked Skipped (0%)"
                CheckInStatus.PENDING -> "Reset to Scheduled"
            }
            _snackbarMessage.value = "${entry.title} · $msg"
        }
    }

    fun undoCheckIn(entry: TimelineEntry) {
        viewModelScope.launch {
            repository.clearCheckIn(_selectedDateIso.value, entry.routineId)
            _snackbarMessage.value = "Check-in cleared"
        }
    }

    fun shiftBlockMinutes(entry: TimelineEntry, deltaMinutes: Int) {
        val newStart = (entry.scheduledStartMinute + deltaMinutes)
            .coerceIn(0, 1440 - entry.plannedMinutes)
        rescheduleBlockTo(entry, newStart)
    }

    fun rescheduleBlockTo(entry: TimelineEntry, newStartMinute: Int) {
        val snapped = ((newStartMinute + 7) / 15) * 15
        val duration = entry.plannedMinutes
        val safeStart = snapped.coerceIn(0, 1440 - duration)
        viewModelScope.launch {
            repository.rescheduleDayBlock(
                dateIso = _selectedDateIso.value,
                routineId = entry.routineId,
                title = entry.title,
                category = entry.category,
                newStartMinute = safeStart,
                durationMinutes = duration
            )
            _snackbarMessage.value = "Moved to ${DateUtils.formatMinuteOfDay(safeStart)}"
        }
    }

    // Focus Timer
    fun toggleTimerFor(entry: TimelineEntry) {
        val current = _timerState.value
        if (current.routineId == entry.routineId) {
            if (current.isRunning) {
                pauseTimer()
            } else {
                resumeTimer()
            }
        } else {
            timerJob?.cancel()
            _timerState.value = FocusTimerState(
                routineId = entry.routineId,
                title = entry.title,
                plannedMinutes = entry.plannedMinutes,
                elapsedSeconds = 0L,
                isRunning = true
            )
            startTickLoop()
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _timerState.value = _timerState.value.copy(isRunning = false)
    }

    private fun resumeTimer() {
        timerJob?.cancel()
        _timerState.value = _timerState.value.copy(isRunning = true)
        startTickLoop()
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.value = FocusTimerState()
    }

    private fun startTickLoop() {
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _timerState.value
                if (!s.isRunning) break
                _timerState.value = s.copy(elapsedSeconds = s.elapsedSeconds + 1L)
            }
        }
    }

    // Routine CRUD
    fun saveRoutine(
        existingId: String?,
        title: String,
        category: RoutineCategory,
        startMinute: Int,
        endMinute: Int,
        daysOfWeek: List<Int>,
        priority: RoutinePriority,
        notes: String,
        reminderEnabled: Boolean
    ) {
        if (title.isBlank()) {
            _snackbarMessage.value = "Please enter a routine title."
            return
        }
        viewModelScope.launch {
            val existing = existingId?.let { id -> uiState.value.activeRoutines.firstOrNull { it.id == id } }
            val safeStart = startMinute.coerceIn(0, 1425)
            val safeEnd = endMinute.coerceIn(safeStart + 15, 1440)
            repository.saveRoutine(
                RoutineBlock(
                    id = existingId.orEmpty(),
                    title = title.trim(),
                    category = category,
                    startMinute = safeStart,
                    endMinute = safeEnd,
                    daysOfWeek = daysOfWeek.ifEmpty { listOf(1, 2, 3, 4, 5) },
                    priority = priority,
                    notes = notes.trim(),
                    reminderEnabled = reminderEnabled,
                    active = true,
                    presetId = existing?.presetId,
                    createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                )
            )
            rescheduleLocalReminders()
            _snackbarMessage.value = if (existingId.isNullOrBlank()) "Routine added" else "Routine updated"
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            repository.deleteRoutine(routineId)
            ReminderScheduler.cancelReminder(getApplication(), routineId)
            _snackbarMessage.value = "Routine removed (past logs kept)"
        }
    }

    fun toggleRoutineReminder(routineId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleRoutineReminder(routineId, enabled)
            rescheduleLocalReminders()
        }
    }

    // Presets
    fun applyPreset(preset: RoutinePreset) {
        viewModelScope.launch {
            repository.applyPreset(preset)
            rescheduleLocalReminders()
            _snackbarMessage.value = "Applied \"${preset.name}\" · past logs preserved"
        }
    }

    fun saveCurrentAsPreset(name: String, description: String, iconKey: String) {
        val current = uiState.value.activeRoutines
        if (name.isBlank() || current.isEmpty()) {
            _snackbarMessage.value = "Add a name and at least one routine first."
            return
        }
        viewModelScope.launch {
            repository.saveCustomPreset(name, description, iconKey, current)
            _snackbarMessage.value = "Saved preset \"$name\""
        }
    }

    fun deletePreset(presetId: String) {
        viewModelScope.launch {
            repository.deletePreset(presetId)
            _snackbarMessage.value = "Preset deleted"
        }
    }

    // Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setRemindersEnabled(enabled)
            rescheduleLocalReminders()
        }
    }

    fun setReminderLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setReminderLeadMinutes(minutes)
            rescheduleLocalReminders()
        }
    }

    fun setDailyGoalPercent(percent: Int) {
        viewModelScope.launch { prefsRepo.setDailyGoalPercent(percent) }
    }

    fun setAutoCloudSync(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoCloudSync(enabled) }
    }

    fun sendTestNotification() {
        val first = uiState.value.nextUpEntry
        val routine = first?.let { e -> uiState.value.activeRoutines.firstOrNull { it.id == e.routineId } }
        ReminderScheduler.sendTestNotification(getApplication(), routine)
        _snackbarMessage.value = "Test reminder sent"
    }

    fun rescheduleLocalReminders() {
        viewModelScope.launch {
            val routines = repository.getAllRoutinesOnce()
            val prefs = uiState.value.preferences
            ReminderScheduler.syncUpcomingReminders(
                context = getApplication(),
                routines = routines,
                remindersEnabled = prefs.remindersEnabled,
                leadMinutes = prefs.reminderLeadMinutes
            )
        }
    }

    // Cloud Sync (Optional, only called while authenticated)
    fun backupToCloud() {
        viewModelScope.launch {
            _cloudSyncStatus.value = CloudSyncStatus.Syncing("Backing up to cloud...")
            val routines = repository.getAllRoutinesOnce()
            val presets = repository.getAllPresetsOnce()
            val logs = repository.getAllLogsOnce()
            cloudRepo.backupToCloud(routines, presets, logs)
                .onSuccess { summary ->
                    prefsRepo.setLastCloudSyncMillis(summary.timestampMillis)
                    _cloudSyncStatus.value = CloudSyncStatus.Success(
                        "Backed up ${summary.routinesCount} routines, ${summary.presetsCount} presets, ${summary.logsCount} logs."
                    )
                }
                .onFailure { error ->
                    _cloudSyncStatus.value = CloudSyncStatus.Error(
                        error.localizedMessage ?: "Cloud backup failed. Check your connection."
                    )
                }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            _cloudSyncStatus.value = CloudSyncStatus.Syncing("Restoring from cloud...")
            cloudRepo.restoreFromCloud()
                .onSuccess { (routines, presets, logs) ->
                    repository.mergeCloudSnapshot(routines, presets, logs)
                    prefsRepo.setLastCloudSyncMillis(System.currentTimeMillis())
                    rescheduleLocalReminders()
                    _cloudSyncStatus.value = CloudSyncStatus.Success(
                        "Merged ${routines.size} routines, ${presets.size} presets, ${logs.size} logs."
                    )
                }
                .onFailure { error ->
                    _cloudSyncStatus.value = CloudSyncStatus.Error(
                        error.localizedMessage ?: "Could not restore from cloud."
                    )
                }
        }
    }

    fun clearCloudStatus() {
        _cloudSyncStatus.value = CloudSyncStatus.Idle
    }

    // Data Export
    suspend fun buildCsvExport(): String = ExportUtils.buildCsv(repository.getAllLogsOnce())

    suspend fun buildJsonExport(): String = ExportUtils.buildJson(
        routines = repository.getAllRoutinesOnce(),
        presets = repository.getAllPresetsOnce(),
        logs = repository.getAllLogsOnce()
    )

    fun resetDemoData() {
        viewModelScope.launch {
            repository.seedDemoData()
            rescheduleLocalReminders()
            _snackbarMessage.value = "Sample routines & 14-day history restored"
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
            _snackbarMessage.value = "All check-in logs cleared"
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
