package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRepository
import com.example.ai.BreakActivitySuggestionResponse
import com.example.ai.DareItemResponse
import com.example.ai.DiscoverItemResponse
import com.example.ai.PriorityRescueItemDto
import com.example.ai.PriorityRescueResponse
import com.example.ai.SketchPromptResponse
import com.example.ai.WhatToDoResponse
import com.example.ai.WhatToDoSuggestionDto
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoutineRepository
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.model.RoutineVersionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AsyncToolState<out T> {
    data object Idle : AsyncToolState<Nothing>
    data object Loading : AsyncToolState<Nothing>
    data class Success<T>(
        val data: T,
        val isDemoMode: Boolean,
        val notice: String?
    ) : AsyncToolState<T>
    data class Error(val message: String) : AsyncToolState<Nothing>
}

enum class DiscoverDareMode(val label: String) {
    DISCOVER("Discover"),
    DARE("Dare")
}

data class ActiveTimedActivity(
    val title: String,
    val totalMinutes: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean,
    val endEpochMillis: Long = 0L
) {
    fun computeRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isRunning || endEpochMillis <= 0L) return remainingSeconds.coerceAtLeast(0)
        val diffMs = endEpochMillis - nowMs
        if (diffMs <= 0L) return 0
        return ((diffMs + 999L) / 1000L).toInt()
    }
}

data class AdaptiveToolsUiState(
    val pendingAppTasks: List<RoutineActivityEntity> = emptyList(),
    val rescueMinutesText: String = "30",
    val rescueCustomTasks: String = "",
    val priorityRescueState: AsyncToolState<PriorityRescueResponse> = AsyncToolState.Idle,
    val completedRescueTitles: Set<String> = emptySet(),
    val activeRescueTask: ActiveTimedActivity? = null,

    val whatToDoMinutesText: String = "15",
    val selectedWhatToDoPreference: String = "Surprise Me",
    val whatToDoState: AsyncToolState<WhatToDoResponse> = AsyncToolState.Idle,
    val activeWhatToDoTask: ActiveTimedActivity? = null,

    val breakActivityState: AsyncToolState<BreakActivitySuggestionResponse> = AsyncToolState.Idle,
    val sketchPromptState: AsyncToolState<SketchPromptResponse> = AsyncToolState.Idle,

    val discoverDareMode: DiscoverDareMode = DiscoverDareMode.DISCOVER,
    val discoverState: AsyncToolState<DiscoverItemResponse> = AsyncToolState.Idle,
    val dareState: AsyncToolState<DareItemResponse> = AsyncToolState.Idle,
    val dareCompletedCount: Int = 0,
    val currentDareCompleted: Boolean = false,

    val calmTapBestScore: Int = 0,
    val memoryEchoBestLevel: Int = 0
)

class AdaptiveToolsViewModel(
    private val routineRepository: RoutineRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _rescueMinutesText = MutableStateFlow("30")
    private val _rescueCustomTasks = MutableStateFlow("")
    private val _priorityRescueState = MutableStateFlow<AsyncToolState<PriorityRescueResponse>>(AsyncToolState.Idle)
    private val _completedRescueTitles = MutableStateFlow<Set<String>>(emptySet())
    private val _activeRescueTask = MutableStateFlow<ActiveTimedActivity?>(null)

    private val _whatToDoMinutesText = MutableStateFlow("15")
    private val _selectedWhatToDoPreference = MutableStateFlow("Surprise Me")
    private val _whatToDoState = MutableStateFlow<AsyncToolState<WhatToDoResponse>>(AsyncToolState.Idle)
    private val _activeWhatToDoTask = MutableStateFlow<ActiveTimedActivity?>(null)

    private val _breakActivityState = MutableStateFlow<AsyncToolState<BreakActivitySuggestionResponse>>(AsyncToolState.Idle)
    private val _sketchPromptState = MutableStateFlow<AsyncToolState<SketchPromptResponse>>(AsyncToolState.Idle)

    private val _discoverDareMode = MutableStateFlow(DiscoverDareMode.DISCOVER)
    private val _discoverState = MutableStateFlow<AsyncToolState<DiscoverItemResponse>>(AsyncToolState.Idle)
    private val _dareState = MutableStateFlow<AsyncToolState<DareItemResponse>>(AsyncToolState.Idle)
    private val _dareCompletedCount = MutableStateFlow(0)
    private val _currentDareCompleted = MutableStateFlow(false)

    private val previousWhatToDoTitles = mutableListOf<String>()
    private val previousBreakTitles = mutableListOf<String>()
    private val previousSketchPrompts = mutableListOf<String>()
    private val previousDiscoverTitles = mutableListOf<String>()
    private val previousDareTitles = mutableListOf<String>()

    private var rescueTimerJob: Job? = null
    private var whatToDoTimerJob: Job? = null

    private data class RescueSlice(
        val minutesText: String,
        val customTasks: String,
        val state: AsyncToolState<PriorityRescueResponse>,
        val completedTitles: Set<String>,
        val activeTask: ActiveTimedActivity?
    )

    private data class WhatToDoSlice(
        val minutesText: String,
        val preference: String,
        val state: AsyncToolState<WhatToDoResponse>,
        val activeTask: ActiveTimedActivity?
    )

    private data class FunSlice(
        val breakState: AsyncToolState<BreakActivitySuggestionResponse>,
        val sketchState: AsyncToolState<SketchPromptResponse>,
        val mode: DiscoverDareMode,
        val discoverState: AsyncToolState<DiscoverItemResponse>,
        val dareState: AsyncToolState<DareItemResponse>,
        val dareCount: Int,
        val dareDone: Boolean
    )

    private val rescueFlow = combine(
        _rescueMinutesText,
        _rescueCustomTasks,
        _priorityRescueState,
        _completedRescueTitles,
        _activeRescueTask
    ) { mins, custom, state, completed, active ->
        RescueSlice(mins, custom, state, completed, active)
    }

    private val whatToDoFlow = combine(
        _whatToDoMinutesText,
        _selectedWhatToDoPreference,
        _whatToDoState,
        _activeWhatToDoTask
    ) { mins, pref, state, active ->
        WhatToDoSlice(mins, pref, state, active)
    }

    private val funBaseFlow = combine(
        _breakActivityState,
        _sketchPromptState,
        _discoverDareMode,
        _discoverState,
        _dareState
    ) { br, sk, mode, disc, dare ->
        FunSlice(br, sk, mode, disc, dare, 0, false)
    }.combine(_dareCompletedCount) { slice, count ->
        slice.copy(dareCount = count)
    }.combine(_currentDareCompleted) { slice, done ->
        slice.copy(dareDone = done)
    }

    private val pendingTasksFlow = combine(
        routineRepository.activeRoutineFlow,
        routineRepository.allRoutinesFlow
    ) { active, all ->
        val effective = active ?: all.firstOrNull()
        val version = effective?.routine?.activeVersionType ?: RoutineVersionType.NORMAL.name
        val activePending = effective?.activities
            ?.filter { it.versionType == version && !CompletionStatus.fromString(it.status).isDone }
            ?.sortedBy { it.sortOrder }
            .orEmpty()
        if (activePending.isNotEmpty()) {
            activePending
        } else {
            all.flatMap { it.activities }
                .filter { it.versionType == RoutineVersionType.NORMAL.name && !CompletionStatus.fromString(it.status).isDone }
                .sortedBy { it.sortOrder }
        }
    }

    val uiState: StateFlow<AdaptiveToolsUiState> = combine(
        pendingTasksFlow,
        preferencesRepository.preferencesFlow,
        rescueFlow,
        whatToDoFlow,
        funBaseFlow
    ) { pending, prefs, rescue, whatToDo, funSlice ->
        AdaptiveToolsUiState(
            pendingAppTasks = pending,
            rescueMinutesText = rescue.minutesText,
            rescueCustomTasks = rescue.customTasks,
            priorityRescueState = rescue.state,
            completedRescueTitles = rescue.completedTitles,
            activeRescueTask = rescue.activeTask,
            whatToDoMinutesText = whatToDo.minutesText,
            selectedWhatToDoPreference = whatToDo.preference,
            whatToDoState = whatToDo.state,
            activeWhatToDoTask = whatToDo.activeTask,
            breakActivityState = funSlice.breakState,
            sketchPromptState = funSlice.sketchState,
            discoverDareMode = funSlice.mode,
            discoverState = funSlice.discoverState,
            dareState = funSlice.dareState,
            dareCompletedCount = funSlice.dareCount,
            currentDareCompleted = funSlice.dareDone,
            calmTapBestScore = prefs.calmTapBestScore,
            memoryEchoBestLevel = prefs.memoryEchoBestLevel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdaptiveToolsUiState()
    )

    // --- Priority Rescue ---
    fun updateRescueMinutes(input: String) {
        val filtered = input.filter { it.isDigit() }.take(3)
        _rescueMinutesText.value = filtered
    }

    fun setRescueMinutesPreset(minutes: Int) {
        _rescueMinutesText.value = minutes.toString()
    }

    fun updateRescueCustomTasks(text: String) {
        _rescueCustomTasks.value = text
    }

    fun runPriorityRescue() {
        if (_priorityRescueState.value is AsyncToolState.Loading) return
        val mins = _rescueMinutesText.value.toIntOrNull()?.coerceIn(5, 360) ?: 25
        _rescueMinutesText.value = mins.toString()
        val tasks = uiState.value.pendingAppTasks
        val custom = _rescueCustomTasks.value
        val hasCustomTasks = custom.split(",", "\n", ";").any { it.trim().isNotBlank() }
        if (tasks.isEmpty() && !hasCustomTasks) {
            _priorityRescueState.value = AsyncToolState.Error(
                "Add at least one pending routine task or enter urgent tasks to prioritize."
            )
            return
        }

        viewModelScope.launch {
            _priorityRescueState.value = AsyncToolState.Loading
            _completedRescueTitles.value = emptySet()
            stopRescueTimer()
            try {
                val res = aiRepository.generatePriorityRescue(
                    availableMinutes = mins,
                    customTasksText = custom,
                    activities = tasks
                )
                res.fold(
                    onSuccess = { ai ->
                        _priorityRescueState.value = AsyncToolState.Success(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _priorityRescueState.value = AsyncToolState.Error(e.localizedMessage ?: "Could not prioritize tasks.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _priorityRescueState.value = AsyncToolState.Error(e.localizedMessage ?: "Unexpected error.")
            }
        }
    }

    fun startRescueTask(item: PriorityRescueItemDto) {
        rescueTimerJob?.cancel()
        val safeTotalSeconds = (item.durationMinutes.coerceAtLeast(1)) * 60
        val endMs = System.currentTimeMillis() + safeTotalSeconds * 1000L
        _activeRescueTask.value = ActiveTimedActivity(
            title = item.title,
            totalMinutes = item.durationMinutes.coerceAtLeast(1),
            remainingSeconds = safeTotalSeconds,
            isRunning = true,
            endEpochMillis = endMs
        )
        launchRescueTicker()
    }

    fun toggleRescueTimerPause() {
        val current = _activeRescueTask.value ?: return
        val nowMs = System.currentTimeMillis()
        if (current.isRunning) {
            val remaining = current.computeRemainingSeconds(nowMs)
            rescueTimerJob?.cancel()
            _activeRescueTask.value = current.copy(
                remainingSeconds = remaining,
                isRunning = false,
                endEpochMillis = 0L
            )
        } else {
            val remaining = current.remainingSeconds.coerceAtLeast(1)
            val endMs = nowMs + remaining * 1000L
            _activeRescueTask.value = current.copy(
                remainingSeconds = remaining,
                isRunning = true,
                endEpochMillis = endMs
            )
            launchRescueTicker()
        }
    }

    private fun launchRescueTicker() {
        rescueTimerJob?.cancel()
        rescueTimerJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val current = _activeRescueTask.value ?: break
                if (!current.isRunning) break
                val remaining = current.computeRemainingSeconds()
                if (remaining <= 0) {
                    _activeRescueTask.value = current.copy(
                        remainingSeconds = 0,
                        isRunning = false,
                        endEpochMillis = 0L
                    )
                    break
                } else if (remaining != current.remainingSeconds) {
                    _activeRescueTask.value = current.copy(remainingSeconds = remaining)
                }
            }
        }
    }

    fun stopRescueTimer() {
        rescueTimerJob?.cancel()
        _activeRescueTask.value = null
    }

    fun markRescueTaskCompleted(item: PriorityRescueItemDto) {
        _completedRescueTitles.update { it + item.title }
        if (_activeRescueTask.value?.title == item.title) {
            stopRescueTimer()
        }
        val actId = item.activityId ?: return
        val entity = uiState.value.pendingAppTasks.firstOrNull { it.id == actId } ?: return
        viewModelScope.launch {
            routineRepository.updateActivityStatus(
                activity = entity,
                newStatus = CompletionStatus.COMPLETED_NORMAL,
                energyLevel = EnergyLevel.MODERATE
            )
        }
    }

    // --- What To Do? ---
    fun updateWhatToDoMinutes(input: String) {
        _whatToDoMinutesText.value = input.filter { it.isDigit() }.take(3)
    }

    fun setWhatToDoMinutesPreset(minutes: Int) {
        _whatToDoMinutesText.value = minutes.toString()
    }

    fun selectWhatToDoPreference(pref: String) {
        _selectedWhatToDoPreference.value = pref
    }

    fun generateWhatToDoSuggestions(tryAnother: Boolean = false) {
        if (_whatToDoState.value is AsyncToolState.Loading) return
        val mins = _whatToDoMinutesText.value.toIntOrNull()?.coerceIn(5, 240) ?: 15
        _whatToDoMinutesText.value = mins.toString()
        val pref = _selectedWhatToDoPreference.value
        val avoid = if (tryAnother) previousWhatToDoTitles else emptyList()

        viewModelScope.launch {
            _whatToDoState.value = AsyncToolState.Loading
            try {
                val res = aiRepository.suggestWhatToDo(mins, pref, avoid)
                res.fold(
                    onSuccess = { ai ->
                        ai.data.suggestions.forEach { previousWhatToDoTitles.add(it.title) }
                        if (previousWhatToDoTitles.size > 12) {
                            previousWhatToDoTitles.removeAt(0)
                        }
                        _whatToDoState.value = AsyncToolState.Success(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _whatToDoState.value = AsyncToolState.Error(e.localizedMessage ?: "Could not generate ideas.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _whatToDoState.value = AsyncToolState.Error(e.localizedMessage ?: "Unexpected error.")
            }
        }
    }

    fun startWhatToDoActivity(item: WhatToDoSuggestionDto) {
        whatToDoTimerJob?.cancel()
        val safeTotalSeconds = (item.durationMinutes.coerceAtLeast(1)) * 60
        val endMs = System.currentTimeMillis() + safeTotalSeconds * 1000L
        _activeWhatToDoTask.value = ActiveTimedActivity(
            title = item.title,
            totalMinutes = item.durationMinutes.coerceAtLeast(1),
            remainingSeconds = safeTotalSeconds,
            isRunning = true,
            endEpochMillis = endMs
        )
        launchWhatToDoTicker()
    }

    fun toggleWhatToDoTimerPause() {
        val current = _activeWhatToDoTask.value ?: return
        val nowMs = System.currentTimeMillis()
        if (current.isRunning) {
            val remaining = current.computeRemainingSeconds(nowMs)
            whatToDoTimerJob?.cancel()
            _activeWhatToDoTask.value = current.copy(
                remainingSeconds = remaining,
                isRunning = false,
                endEpochMillis = 0L
            )
        } else {
            val remaining = current.remainingSeconds.coerceAtLeast(1)
            val endMs = nowMs + remaining * 1000L
            _activeWhatToDoTask.value = current.copy(
                remainingSeconds = remaining,
                isRunning = true,
                endEpochMillis = endMs
            )
            launchWhatToDoTicker()
        }
    }

    private fun launchWhatToDoTicker() {
        whatToDoTimerJob?.cancel()
        whatToDoTimerJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val current = _activeWhatToDoTask.value ?: break
                if (!current.isRunning) break
                val remaining = current.computeRemainingSeconds()
                if (remaining <= 0) {
                    _activeWhatToDoTask.value = current.copy(
                        remainingSeconds = 0,
                        isRunning = false,
                        endEpochMillis = 0L
                    )
                    break
                } else if (remaining != current.remainingSeconds) {
                    _activeWhatToDoTask.value = current.copy(remainingSeconds = remaining)
                }
            }
        }
    }

    fun stopWhatToDoTimer() {
        whatToDoTimerJob?.cancel()
        _activeWhatToDoTask.value = null
    }

    // --- Break Wheel Categories ---
    fun loadBreakCategory(category: String) {
        if (_breakActivityState.value is AsyncToolState.Loading) return
        viewModelScope.launch {
            _breakActivityState.value = AsyncToolState.Loading
            try {
                val res = aiRepository.generateBreakActivity(category, previousBreakTitles)
                res.fold(
                    onSuccess = { ai ->
                        previousBreakTitles.add(ai.data.title)
                        if (previousBreakTitles.size > 12) previousBreakTitles.removeAt(0)
                        _breakActivityState.value = AsyncToolState.Success(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _breakActivityState.value = AsyncToolState.Error(e.localizedMessage ?: "Could not load break activity.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _breakActivityState.value = AsyncToolState.Error(e.localizedMessage ?: "Unexpected error.")
            }
        }
    }

    // --- Quick Sketch Pad ---
    fun ensureSketchPromptLoaded() {
        if (_sketchPromptState.value is AsyncToolState.Idle) {
            generateNewSketchPrompt()
        }
    }

    fun generateNewSketchPrompt() {
        if (_sketchPromptState.value is AsyncToolState.Loading) return
        viewModelScope.launch {
            _sketchPromptState.value = AsyncToolState.Loading
            try {
                val res = aiRepository.generateSketchPrompt(previousSketchPrompts)
                res.fold(
                    onSuccess = { ai ->
                        previousSketchPrompts.add(ai.data.prompt)
                        if (previousSketchPrompts.size > 8) previousSketchPrompts.removeAt(0)
                        _sketchPromptState.value = AsyncToolState.Success(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _sketchPromptState.value = AsyncToolState.Error(e.localizedMessage ?: "Could not load drawing prompt.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sketchPromptState.value = AsyncToolState.Error(e.localizedMessage ?: "Unexpected error.")
            }
        }
    }

    // --- Discover & Dare ---
    fun selectDiscoverDareMode(mode: DiscoverDareMode) {
        _discoverDareMode.value = mode
        if (mode == DiscoverDareMode.DISCOVER && _discoverState.value is AsyncToolState.Idle) {
            generateDiscover()
        } else if (mode == DiscoverDareMode.DARE && _dareState.value is AsyncToolState.Idle) {
            generateDare()
        }
    }

    fun ensureDiscoverDareLoaded() {
        when (_discoverDareMode.value) {
            DiscoverDareMode.DISCOVER -> if (_discoverState.value is AsyncToolState.Idle) generateDiscover()
            DiscoverDareMode.DARE -> if (_dareState.value is AsyncToolState.Idle) generateDare()
        }
    }

    fun generateDiscover() {
        if (_discoverState.value is AsyncToolState.Loading) return
        viewModelScope.launch {
            _discoverState.value = AsyncToolState.Loading
            try {
                val res = aiRepository.generateDiscoverItem(previousDiscoverTitles)
                res.fold(
                    onSuccess = { ai ->
                        previousDiscoverTitles.add(ai.data.title)
                        if (previousDiscoverTitles.size > 10) previousDiscoverTitles.removeAt(0)
                        _discoverState.value = AsyncToolState.Success(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _discoverState.value = AsyncToolState.Error(e.localizedMessage ?: "Could not load discovery.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _discoverState.value = AsyncToolState.Error(e.localizedMessage ?: "Unexpected error.")
            }
        }
    }

    fun generateDare() {
        if (_dareState.value is AsyncToolState.Loading) return
        viewModelScope.launch {
            _dareState.value = AsyncToolState.Loading
            _currentDareCompleted.value = false
            try {
                val res = aiRepository.generateDareItem(previousDareTitles)
                res.fold(
                    onSuccess = { ai ->
                        previousDareTitles.add(ai.data.title)
                        if (previousDareTitles.size > 10) previousDareTitles.removeAt(0)
                        _dareState.value = AsyncToolState.Success(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _dareState.value = AsyncToolState.Error(e.localizedMessage ?: "Could not load challenge.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dareState.value = AsyncToolState.Error(e.localizedMessage ?: "Unexpected error.")
            }
        }
    }

    fun markDareCompleted() {
        if (!_currentDareCompleted.value) {
            _currentDareCompleted.value = true
            _dareCompletedCount.update { it + 1 }
        }
    }

    // --- Mini Games Best Scores ---
    fun recordCalmTapScore(score: Int) {
        viewModelScope.launch {
            preferencesRepository.updateCalmTapBestScore(score)
        }
    }

    fun recordMemoryEchoLevel(level: Int) {
        viewModelScope.launch {
            preferencesRepository.updateMemoryEchoBestLevel(level)
        }
    }

    class Factory(
        private val routineRepository: RoutineRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val aiRepository: AiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AdaptiveToolsViewModel(routineRepository, preferencesRepository, aiRepository) as T
    }
}
