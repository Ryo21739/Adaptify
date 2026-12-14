package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRepository
import com.example.ai.SimulatedRoutineResponse
import com.example.ai.SmartSwapResponse
import com.example.ai.SwapSuggestionDto
import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoutineRepository
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.CompletionStatus
import com.example.domain.model.DynamicSuggestedRoutineEngine
import com.example.domain.model.EnergyLevel
import com.example.domain.model.FeaturedRoutineCatalog
import com.example.domain.model.FeaturedRoutineTemplate
import com.example.domain.model.RoutinePlanBundle
import com.example.domain.model.RoutineVersionType
import com.example.domain.model.RoutinesTabFilter
import com.example.domain.model.SuggestedRoutineItem
import com.example.domain.usecase.RoutineBalanceChecker
import com.example.domain.usecase.RoutineBalanceReport
import com.example.notifications.RoutineTimerManager
import com.example.notifications.RoutineTimerState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalTime
import java.util.Locale

sealed interface SwapState {
    data object Idle : SwapState
    data class Loading(val activity: RoutineActivityEntity) : SwapState
    data class Ready(
        val activity: RoutineActivityEntity,
        val response: SmartSwapResponse,
        val isDemoMode: Boolean,
        val notice: String?
    ) : SwapState
    data class Error(val activity: RoutineActivityEntity, val message: String) : SwapState
}

sealed interface SimulatorState {
    data object Idle : SimulatorState
    data object Loading : SimulatorState
    data class Ready(
        val response: SimulatedRoutineResponse,
        val isDemoMode: Boolean,
        val notice: String?
    ) : SimulatorState
    data class Error(val message: String) : SimulatorState
}

data class RoutineDetailUiState(
    val routineDetails: RoutineWithDetails? = null,
    val selectedVersion: RoutineVersionType = RoutineVersionType.NORMAL,
    val activities: List<RoutineActivityEntity> = emptyList(),
    val balanceReport: RoutineBalanceReport? = null,
    val energyLevel: EnergyLevel = EnergyLevel.MODERATE,
    val swapState: SwapState = SwapState.Idle,
    val simulatorState: SimulatorState = SimulatorState.Idle,
    val simulatorMinutes: Int = 30,
    val timerState: RoutineTimerState? = null
)

data class RoutineActionFeedback(
    val message: String,
    val isDuplicate: Boolean = false,
    val routineId: Long? = null
)

data class RoutinesLibraryUiState(
    val allRoutines: List<RoutineWithDetails> = emptyList(),
    val filteredRoutines: List<RoutineWithDetails> = emptyList(),
    val selectedFilter: RoutinesTabFilter = RoutinesTabFilter.ALL,
    val featuredRoutines: List<FeaturedRoutineTemplate> = FeaturedRoutineCatalog.featuredRoutines,
    val selectedFeatured: FeaturedRoutineTemplate = FeaturedRoutineCatalog.featuredRoutines.first(),
    val selectedFeaturedSuggestions: List<SuggestedRoutineItem> = DynamicSuggestedRoutineEngine.generateForFeatured(
        FeaturedRoutineCatalog.featuredRoutines.first()
    ),
    val presetRoutines: List<FeaturedRoutineTemplate> = FeaturedRoutineCatalog.presetRoutines,
    val existingRoutineTitlesLower: Set<String> = emptySet(),
    val filterCounts: Map<RoutinesTabFilter, Int> = emptyMap(),
    val actionFeedback: RoutineActionFeedback? = null
)

class RoutineViewModel(
    private val routineRepository: RoutineRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val aiRepository: AiRepository,
    private val balanceChecker: RoutineBalanceChecker,
    private val timerManager: RoutineTimerManager? = null
) : ViewModel() {

    val allRoutines: StateFlow<List<RoutineWithDetails>> = routineRepository.allRoutinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTabFilter = MutableStateFlow(RoutinesTabFilter.ALL)
    private val _selectedFeaturedId = MutableStateFlow(FeaturedRoutineCatalog.featuredRoutines.first().id)
    private val _actionFeedback = MutableStateFlow<RoutineActionFeedback?>(null)

    val libraryUiState: StateFlow<RoutinesLibraryUiState> = combine(
        allRoutines,
        _selectedTabFilter,
        _selectedFeaturedId,
        _actionFeedback
    ) { routines, filter, featuredId, feedback ->
        val featured = FeaturedRoutineCatalog.findById(featuredId)
        val filtered = DynamicSuggestedRoutineEngine.filterPersonalRoutines(routines, filter)
        val counts = mapOf(
            RoutinesTabFilter.ALL to routines.size,
            RoutinesTabFilter.TODAY to DynamicSuggestedRoutineEngine.filterPersonalRoutines(routines, RoutinesTabFilter.TODAY).size,
            RoutinesTabFilter.UPCOMING to DynamicSuggestedRoutineEngine.filterPersonalRoutines(routines, RoutinesTabFilter.UPCOMING).size,
            RoutinesTabFilter.COMPLETED to DynamicSuggestedRoutineEngine.filterPersonalRoutines(routines, RoutinesTabFilter.COMPLETED).size,
            RoutinesTabFilter.DISCOVER to FeaturedRoutineCatalog.featuredRoutines.size,
            RoutinesTabFilter.PRESETS to FeaturedRoutineCatalog.presetRoutines.size
        )
        RoutinesLibraryUiState(
            allRoutines = routines,
            filteredRoutines = filtered,
            selectedFilter = filter,
            featuredRoutines = FeaturedRoutineCatalog.featuredRoutines,
            selectedFeatured = featured,
            selectedFeaturedSuggestions = DynamicSuggestedRoutineEngine.generateForFeatured(featured),
            presetRoutines = FeaturedRoutineCatalog.presetRoutines,
            existingRoutineTitlesLower = routines.map { it.routine.name.trim().lowercase(Locale.ROOT) }.toSet(),
            filterCounts = counts,
            actionFeedback = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoutinesLibraryUiState())

    private val _selectedVersionByRoutine = MutableStateFlow<Map<Long, RoutineVersionType>>(emptyMap())
    private val _swapStateByRoutine = MutableStateFlow<Map<Long, SwapState>>(emptyMap())
    private val _simulatorStateByRoutine = MutableStateFlow<Map<Long, SimulatorState>>(emptyMap())
    private val _simulatorMinutesByRoutine = MutableStateFlow<Map<Long, Int>>(emptyMap())

    fun selectRoutinesFilter(filter: RoutinesTabFilter) {
        _selectedTabFilter.value = filter
    }

    fun selectFeaturedRoutine(featuredId: String) {
        _selectedFeaturedId.value = featuredId
    }

    fun dismissActionFeedback() {
        _actionFeedback.value = null
    }

    fun addOrStartSuggestedRoutine(
        suggestion: SuggestedRoutineItem,
        startImmediately: Boolean,
        onStartedRoutineId: (Long) -> Unit = {}
    ) {
        val bundle = DynamicSuggestedRoutineEngine.buildRoutineBundleFromSuggestion(suggestion)
        addOrStartBundle(
            title = suggestion.title,
            bundle = bundle,
            startImmediately = startImmediately,
            onStartedRoutineId = onStartedRoutineId
        )
    }

    fun addOrStartFeaturedTemplate(
        template: FeaturedRoutineTemplate,
        startImmediately: Boolean,
        onStartedRoutineId: (Long) -> Unit = {}
    ) {
        val bundle = DynamicSuggestedRoutineEngine.buildRoutineBundleFromTemplate(template)
        addOrStartBundle(
            title = template.title,
            bundle = bundle,
            startImmediately = startImmediately,
            onStartedRoutineId = onStartedRoutineId
        )
    }

    private fun addOrStartBundle(
        title: String,
        bundle: RoutinePlanBundle,
        startImmediately: Boolean,
        onStartedRoutineId: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val currentRoutines = routineRepository.allRoutinesFlow.first()
            val existing = DynamicSuggestedRoutineEngine.findDuplicateRoutine(currentRoutines, title)
            if (existing != null) {
                if (startImmediately) {
                    routineRepository.setActiveToday(existing.routine.id)
                    _actionFeedback.value = RoutineActionFeedback(
                        message = "Starting \"${existing.routine.name}\" from your routines.",
                        isDuplicate = false,
                        routineId = existing.routine.id
                    )
                    onStartedRoutineId(existing.routine.id)
                } else {
                    _actionFeedback.value = RoutineActionFeedback(
                        message = "\"${existing.routine.name}\" is already in your routines.",
                        isDuplicate = true,
                        routineId = existing.routine.id
                    )
                }
                return@launch
            }

            val newId = routineRepository.createOrUpdateRoutineWithVersions(
                routine = bundle.routine,
                normalActivities = bundle.normalActivities,
                shorterActivities = bundle.shorterActivities,
                minimumActivities = bundle.minimumActivities,
                normalSummary = bundle.normalSummary,
                shorterSummary = bundle.shorterSummary,
                minimumSummary = bundle.minimumSummary,
                setAsActiveToday = startImmediately
            )
            if (startImmediately) {
                _actionFeedback.value = RoutineActionFeedback(
                    message = "Started \"$title\" and set active for today.",
                    isDuplicate = false,
                    routineId = newId
                )
                onStartedRoutineId(newId)
            } else {
                _actionFeedback.value = RoutineActionFeedback(
                    message = "Added \"$title\" to your routines.",
                    isDuplicate = false,
                    routineId = newId
                )
            }
        }
    }

    fun observeRoutineDetail(routineId: Long): StateFlow<RoutineDetailUiState> {
        val uiOverridesFlow = combine(
            _selectedVersionByRoutine,
            _swapStateByRoutine,
            _simulatorStateByRoutine,
            _simulatorMinutesByRoutine
        ) { versionMap, swapMap, simMap, minsMap ->
            DetailOverridesSnapshot(
                version = versionMap[routineId],
                swapState = swapMap[routineId] ?: SwapState.Idle,
                simulatorState = simMap[routineId] ?: SimulatorState.Idle,
                simulatorMinutes = minsMap[routineId] ?: 30
            )
        }
        val baseDetailFlow = combine(
            routineRepository.observeRoutine(routineId),
            preferencesRepository.preferencesFlow,
            uiOverridesFlow
        ) { details, prefs, overrides ->
            val version = overrides.version
                ?: details?.routine?.activeVersionType?.let { RoutineVersionType.fromString(it) }
                ?: RoutineVersionType.NORMAL
            val acts = details?.activities
                ?.filter { it.versionType == version.name }
                ?.sortedBy { it.sortOrder }
                .orEmpty()
            val balance = details?.let {
                balanceChecker.analyze(
                    activities = acts,
                    windowStart = it.routine.startTime,
                    windowEnd = it.routine.endTime
                )
            }
            RoutineDetailUiState(
                routineDetails = details,
                selectedVersion = version,
                activities = acts,
                balanceReport = balance,
                energyLevel = prefs.currentEnergyLevel,
                swapState = overrides.swapState,
                simulatorState = overrides.simulatorState,
                simulatorMinutes = overrides.simulatorMinutes
            )
        }
        return combine(
            baseDetailFlow,
            timerManager?.timerState ?: flowOf(null)
        ) { baseState, activeTimer ->
            baseState.copy(timerState = activeTimer)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = RoutineDetailUiState()
        )
    }

    private data class DetailOverridesSnapshot(
        val version: RoutineVersionType?,
        val swapState: SwapState,
        val simulatorState: SimulatorState,
        val simulatorMinutes: Int
    )

    fun startRoutineSession(routineId: Long) {
        viewModelScope.launch {
            routineRepository.setActiveToday(routineId)
            val details = routineRepository.getRoutineOnce(routineId) ?: return@launch
            val selectedVer = _selectedVersionByRoutine.value[routineId]
                ?: RoutineVersionType.fromString(details.routine.activeVersionType)
            val activities = details.activities
                .filter { it.versionType == selectedVer.name }
                .sortedBy { it.sortOrder }
            val nextPending = activities.firstOrNull { !CompletionStatus.fromString(it.status).isDone }
            if (nextPending != null) {
                val existing = timerManager?.timerState?.value
                val restartExpiredSameStep = existing != null &&
                    existing.routineId == routineId &&
                    existing.activityId == nextPending.id &&
                    existing.isCompleted
                timerManager?.startRoutineTimer(
                    activityId = nextPending.id,
                    routineId = routineId,
                    routineName = details.routine.name,
                    activityTitle = nextPending.title,
                    durationMinutes = nextPending.durationMinutes,
                    forceRestart = restartExpiredSameStep
                )
            } else {
                if (timerManager?.timerState?.value?.routineId == routineId) {
                    timerManager.stopTimer()
                }
            }
        }
    }

    fun pauseRoutineTimer() {
        timerManager?.pauseTimer()
    }

    fun resumeRoutineTimer() {
        timerManager?.resumeTimer()
    }

    fun toggleRoutineTimerPause() {
        timerManager?.togglePauseResume()
    }

    fun checkTimerExpired() {
        timerManager?.checkExpiredNow()
    }

    fun completeStepAndAdvance(activity: RoutineActivityEntity, energy: EnergyLevel) {
        viewModelScope.launch {
            val targetStatus = if (activity.versionType == RoutineVersionType.MINIMUM.name) {
                CompletionStatus.COMPLETED_MINIMUM
            } else {
                CompletionStatus.COMPLETED_NORMAL
            }
            routineRepository.updateActivityStatus(activity, targetStatus, energy)
            advanceTimerAfterStepDone(activity.routineId, activity.id, activity.versionType)
        }
    }

    private suspend fun advanceTimerAfterStepDone(
        routineId: Long,
        finishedActivityId: Long,
        versionType: String
    ) {
        val details = routineRepository.getRoutineOnce(routineId) ?: run {
            timerManager?.stopTimer()
            return
        }
        val nextPending = details.activities
            .filter { it.versionType == versionType }
            .sortedBy { it.sortOrder }
            .firstOrNull { it.id != finishedActivityId && !CompletionStatus.fromString(it.status).isDone }

        if (nextPending != null) {
            timerManager?.startRoutineTimer(
                activityId = nextPending.id,
                routineId = routineId,
                routineName = details.routine.name,
                activityTitle = nextPending.title,
                durationMinutes = nextPending.durationMinutes,
                forceRestart = true
            )
        } else {
            timerManager?.stopTimer()
        }
    }

    fun selectVersionTab(routineId: Long, version: RoutineVersionType, makeActive: Boolean = true) {
        _selectedVersionByRoutine.update { it + (routineId to version) }
        if (timerManager?.timerState?.value?.routineId == routineId) {
            timerManager.stopTimer()
        }
        if (makeActive) {
            viewModelScope.launch {
                routineRepository.switchRoutineVersion(routineId, version)
            }
        }
    }

    fun clearVersionOverride(routineId: Long) {
        _selectedVersionByRoutine.update { it - routineId }
    }

    fun setActiveToday(routineId: Long) {
        viewModelScope.launch {
            routineRepository.setActiveToday(routineId)
        }
    }

    fun updateRoutineMeta(
        routineId: Long,
        name: String,
        goal: String,
        startTime: String,
        endTime: String
    ) {
        viewModelScope.launch {
            routineRepository.updateRoutineMeta(routineId, name, goal, startTime, endTime)
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            if (timerManager?.timerState?.value?.routineId == routineId) {
                timerManager.stopTimer()
            }
            _selectedVersionByRoutine.update { it - routineId }
            _swapStateByRoutine.update { it - routineId }
            _simulatorStateByRoutine.update { it - routineId }
            _simulatorMinutesByRoutine.update { it - routineId }
            routineRepository.deleteRoutine(routineId)
        }
    }

    fun toggleComplete(activity: RoutineActivityEntity, energy: EnergyLevel) {
        viewModelScope.launch {
            val current = CompletionStatus.fromString(activity.status)
            val next = if (current.isDone) {
                CompletionStatus.PENDING
            } else if (activity.versionType == RoutineVersionType.MINIMUM.name) {
                CompletionStatus.COMPLETED_MINIMUM
            } else {
                CompletionStatus.COMPLETED_NORMAL
            }
            routineRepository.updateActivityStatus(activity, next, energy)
            if (next.isDone && timerManager?.timerState?.value?.activityId == activity.id) {
                advanceTimerAfterStepDone(activity.routineId, activity.id, activity.versionType)
            }
        }
    }

    fun skipActivity(activity: RoutineActivityEntity, energy: EnergyLevel) {
        viewModelScope.launch {
            val current = CompletionStatus.fromString(activity.status)
            val next = if (current == CompletionStatus.SKIPPED) CompletionStatus.PENDING else CompletionStatus.SKIPPED
            routineRepository.updateActivityStatus(activity, next, energy)
            if (next == CompletionStatus.SKIPPED && timerManager?.timerState?.value?.activityId == activity.id) {
                advanceTimerAfterStepDone(activity.routineId, activity.id, activity.versionType)
            }
        }
    }

    fun moveActivity(routineId: Long, version: RoutineVersionType, activityId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            routineRepository.moveActivity(routineId, version.name, activityId, moveUp)
        }
    }

    fun updateActivityDetails(
        activity: RoutineActivityEntity,
        newTitle: String,
        newDurationMinutes: Int,
        newPriority: ActivityPriority,
        newCategory: ActivityCategory,
        newInstructions: String
    ) {
        viewModelScope.launch {
            val dur = newDurationMinutes.coerceIn(1, 240)
            val (safeStart, safeEnd, safeDur) = computeTimeSlot(activity.startTime, dur)
            routineRepository.updateActivity(
                activity.copy(
                    title = newTitle.trim().ifBlank { activity.title },
                    durationMinutes = safeDur,
                    priority = newPriority.name,
                    category = newCategory.name,
                    startTime = safeStart,
                    endTime = safeEnd,
                    instructions = newInstructions.trim().ifBlank { activity.instructions }
                )
            )
        }
    }

    fun addActivityToVersion(
        routineId: Long,
        version: RoutineVersionType,
        title: String,
        category: ActivityCategory,
        priority: ActivityPriority,
        durationMinutes: Int,
        instructions: String,
        existingActivities: List<RoutineActivityEntity>
    ) {
        viewModelScope.launch {
            val lastEnd = existingActivities.lastOrNull()?.endTime ?: "18:00"
            val requestedStart = addMinutes(lastEnd, if (existingActivities.isEmpty()) 0 else 5)
            val dur = durationMinutes.coerceIn(1, 180)
            val (start, end, safeDur) = computeTimeSlot(requestedStart, dur)
            val cleanTitle = title.trim().ifBlank { "New Activity" }
            val cleanInstructions = instructions.trim().ifBlank { "Take it one step at a time." }
            routineRepository.addActivity(
                RoutineActivityEntity(
                    routineId = routineId,
                    versionType = version.name,
                    title = cleanTitle,
                    description = instructions.trim().ifBlank { "Custom ${category.label.lowercase()} block." },
                    category = category.name,
                    durationMinutes = safeDur,
                    priority = priority.name,
                    startTime = start,
                    endTime = end,
                    instructions = cleanInstructions,
                    sortOrder = existingActivities.size
                )
            )
        }
    }

    fun deleteActivity(activity: RoutineActivityEntity) {
        viewModelScope.launch {
            val wasRunningForActivity = timerManager?.timerState?.value?.activityId == activity.id
            routineRepository.deleteActivity(activity)
            if (wasRunningForActivity) {
                advanceTimerAfterStepDone(activity.routineId, activity.id, activity.versionType)
            }
        }
    }

    fun requestSmartSwap(activity: RoutineActivityEntity, energy: EnergyLevel) {
        val routineId = activity.routineId
        if (_swapStateByRoutine.value[routineId] is SwapState.Loading) return
        viewModelScope.launch {
            _swapStateByRoutine.update { it + (routineId to SwapState.Loading(activity)) }
            try {
                val res = aiRepository.suggestSmartSwaps(
                    activity = activity,
                    energyLevel = energy,
                    availableMinutes = activity.durationMinutes
                )
                res.fold(
                    onSuccess = { ai ->
                        _swapStateByRoutine.update {
                            it + (routineId to SwapState.Ready(activity, ai.data, ai.isDemoMode, ai.notice))
                        }
                    },
                    onFailure = { e ->
                        _swapStateByRoutine.update {
                            it + (routineId to SwapState.Error(activity, e.localizedMessage ?: "Failed to suggest swaps."))
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _swapStateByRoutine.update {
                    it + (routineId to SwapState.Error(activity, e.localizedMessage ?: "Swap request failed."))
                }
            }
        }
    }

    fun applySmartSwap(original: RoutineActivityEntity, suggestion: SwapSuggestionDto) {
        val routineId = original.routineId
        viewModelScope.launch {
            val (safeStart, safeEnd, safeDur) = computeTimeSlot(original.startTime, suggestion.durationMinutes)
            routineRepository.updateActivity(
                original.copy(
                    title = suggestion.title,
                    description = suggestion.description,
                    category = ActivityCategory.fromString(suggestion.category).name,
                    durationMinutes = safeDur,
                    startTime = safeStart,
                    endTime = safeEnd,
                    instructions = suggestion.instructions,
                    status = CompletionStatus.PENDING.name
                )
            )
            _swapStateByRoutine.update { it + (routineId to SwapState.Idle) }
        }
    }

    fun dismissSwap(routineId: Long) {
        _swapStateByRoutine.update { it + (routineId to SwapState.Idle) }
    }

    fun runWhatIfSimulation(
        routineId: Long,
        routineName: String,
        availableMinutes: Int,
        energy: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ) {
        if (_simulatorStateByRoutine.value[routineId] is SimulatorState.Loading) return
        val clampedMins = availableMinutes.coerceIn(10, 360)
        _simulatorMinutesByRoutine.update { it + (routineId to clampedMins) }
        viewModelScope.launch {
            _simulatorStateByRoutine.update { it + (routineId to SimulatorState.Loading) }
            try {
                val res = aiRepository.simulateWhatIf(
                    routineName = routineName,
                    availableMinutes = clampedMins,
                    energyLevel = energy,
                    activities = activities
                )
                res.fold(
                    onSuccess = { ai ->
                        _simulatorStateByRoutine.update {
                            it + (routineId to SimulatorState.Ready(ai.data, ai.isDemoMode, ai.notice))
                        }
                    },
                    onFailure = { e ->
                        _simulatorStateByRoutine.update {
                            it + (routineId to SimulatorState.Error(e.localizedMessage ?: "Simulation failed."))
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _simulatorStateByRoutine.update {
                    it + (routineId to SimulatorState.Error(e.localizedMessage ?: "Simulation failed."))
                }
            }
        }
    }

    fun applySimulationToRoutine(routineId: Long, version: RoutineVersionType) {
        val ready = _simulatorStateByRoutine.value[routineId] as? SimulatorState.Ready ?: return
        viewModelScope.launch {
            val newActivities = ready.response.simulatedActivities.mapIndexed { idx, dto ->
                RoutineActivityEntity(
                    routineId = routineId,
                    versionType = version.name,
                    title = dto.title,
                    description = dto.description,
                    category = ActivityCategory.fromString(dto.category).name,
                    durationMinutes = dto.durationMinutes,
                    priority = ActivityPriority.fromString(dto.priority).name,
                    startTime = dto.startTime,
                    endTime = dto.endTime,
                    instructions = dto.instructions,
                    sortOrder = idx,
                    isFixedCommitment = dto.isFixedCommitment
                )
            }
            routineRepository.replaceVersionActivities(
                routineId = routineId,
                versionType = version,
                summary = ready.response.summary,
                newActivities = newActivities
            )
            _simulatorStateByRoutine.update { it + (routineId to SimulatorState.Idle) }
        }
    }

    fun dismissSimulation(routineId: Long) {
        _simulatorStateByRoutine.update { it + (routineId to SimulatorState.Idle) }
    }

    private fun computeTimeSlot(requestedStart: String, durationMinutes: Int): Triple<String, String, Int> {
        val safeDur = durationMinutes.coerceIn(1, 240)
        val parsedStart = runCatching { LocalTime.parse(requestedStart.trim()) }
            .getOrElse { LocalTime.of(18, 0) }
        val maxEnd = LocalTime.of(23, 59)
        val maxStart = maxEnd.minusMinutes(safeDur.toLong())
        val start = if (parsedStart.isAfter(maxStart)) maxStart else parsedStart
        val end = start.plusMinutes(safeDur.toLong())
        val actualDur = Duration.between(start, end).toMinutes().toInt().coerceAtLeast(1)
        return Triple(
            "%02d:%02d".format(start.hour, start.minute),
            "%02d:%02d".format(end.hour, end.minute),
            actualDur
        )
    }

    private fun addMinutes(timeStr: String, minutes: Int): String {
        val parsed = runCatching { LocalTime.parse(timeStr.trim()) }
            .getOrElse { LocalTime.of(18, 0) }
        val startMin = parsed.hour * 60 + parsed.minute
        val total = (startMin + minutes).coerceIn(0, 23 * 60 + 58)
        return "%02d:%02d".format(total / 60, total % 60)
    }

    class Factory(
        private val routineRepository: RoutineRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val aiRepository: AiRepository,
        private val balanceChecker: RoutineBalanceChecker,
        private val timerManager: RoutineTimerManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RoutineViewModel(routineRepository, preferencesRepository, aiRepository, balanceChecker, timerManager) as T
    }
}
