package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AdjustedRoutineResponse
import com.example.ai.AiRepository
import com.example.ai.MinimumRoutineResponse
import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.RoutineAdjustmentHistoryEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoutineRepository
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.model.RoutineVersionType
import com.example.notifications.RoutineTimerManager
import com.example.notifications.RoutineTimerState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

sealed interface AdjustmentAiState {
    data object Idle : AdjustmentAiState
    data object Loading : AdjustmentAiState
    data class Comparison(
        val response: AdjustedRoutineResponse,
        val isDemoMode: Boolean,
        val notice: String?
    ) : AdjustmentAiState
    data class Error(val message: String) : AdjustmentAiState
}

sealed interface MinimumModeState {
    data object Idle : MinimumModeState
    data object Loading : MinimumModeState
    data class Ready(
        val response: MinimumRoutineResponse,
        val isDemoMode: Boolean,
        val notice: String?
    ) : MinimumModeState
    data class Error(val message: String) : MinimumModeState
}

data class AdjustmentUiState(
    val activeRoutine: RoutineWithDetails? = null,
    val originalActivities: List<RoutineActivityEntity> = emptyList(),
    val selectedReason: AdjustmentReason = AdjustmentReason.LESS_TIME,
    val situationDescription: String = "",
    val remainingMinutes: Int = 60,
    val selectedEnergy: EnergyLevel = EnergyLevel.LOW,
    val aiState: AdjustmentAiState = AdjustmentAiState.Idle,
    val minimumModeState: MinimumModeState = MinimumModeState.Idle,
    val minimumActiveActivities: List<RoutineActivityEntity> = emptyList(),
    val adjustmentAccepted: Boolean = false,
    val minimumStarted: Boolean = false,
    val activeTimerState: RoutineTimerState? = null
)

class AdjustmentViewModel(
    private val routineRepository: RoutineRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val aiRepository: AiRepository,
    private val timerManager: RoutineTimerManager? = null
) : ViewModel() {

    private val _selectedReason = MutableStateFlow(AdjustmentReason.LESS_TIME)
    private val _situationDescription = MutableStateFlow("")
    private val _remainingMinutes = MutableStateFlow(60)
    private val _selectedEnergy = MutableStateFlow<EnergyLevel?>(null)
    private val _aiState = MutableStateFlow<AdjustmentAiState>(AdjustmentAiState.Idle)
    private val _minimumState = MutableStateFlow<MinimumModeState>(MinimumModeState.Idle)
    private val _accepted = MutableStateFlow(false)
    private val _minimumStarted = MutableStateFlow(false)

    val uiState: StateFlow<AdjustmentUiState> = combine(
        routineRepository.activeRoutineFlow,
        preferencesRepository.preferencesFlow,
        _selectedReason,
        _situationDescription,
        _remainingMinutes
    ) { active, prefs, reason, situation, mins ->
        val activeVersion = active?.routine?.activeVersionType ?: RoutineVersionType.NORMAL.name
        val originalActs = active?.activities
            ?.filter { it.versionType == activeVersion }
            ?.sortedBy { it.sortOrder }
            .orEmpty()
        val minActs = active?.activities
            ?.filter { it.versionType == RoutineVersionType.MINIMUM.name }
            ?.sortedBy { it.sortOrder }
            .orEmpty()

        AdjustmentUiState(
            activeRoutine = active,
            originalActivities = originalActs,
            selectedReason = reason,
            situationDescription = situation,
            remainingMinutes = mins,
            selectedEnergy = prefs.currentEnergyLevel,
            aiState = _aiState.value,
            minimumModeState = _minimumState.value,
            minimumActiveActivities = minActs,
            adjustmentAccepted = _accepted.value,
            minimumStarted = _minimumStarted.value
        )
    }.combine(_selectedEnergy) { state, energyOverride ->
        if (energyOverride != null) state.copy(selectedEnergy = energyOverride) else state
    }.combine(_aiState) { state, ai ->
        state.copy(aiState = ai)
    }.combine(_minimumState) { state, minState ->
        state.copy(minimumModeState = minState)
    }.combine(_accepted) { state, accepted ->
        state.copy(adjustmentAccepted = accepted)
    }.combine(_minimumStarted) { state, started ->
        state.copy(minimumStarted = started)
    }.combine(timerManager?.timerState ?: flowOf(null)) { state, timer ->
        state.copy(activeTimerState = timer)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdjustmentUiState()
    )

    fun selectReason(reason: AdjustmentReason) {
        _selectedReason.value = reason
    }

    fun updateSituationDescription(text: String) {
        _situationDescription.value = text
    }

    fun setRemainingMinutes(minutes: Int) {
        _remainingMinutes.value = minutes.coerceIn(10, 360)
    }

    fun selectEnergy(level: EnergyLevel) {
        _selectedEnergy.value = level
    }

    fun generateAdjustment() {
        val current = uiState.value
        val routine = current.activeRoutine ?: return
        if (_aiState.value is AdjustmentAiState.Loading) return

        viewModelScope.launch {
            _accepted.value = false
            _aiState.value = AdjustmentAiState.Loading
            try {
                val nowTime = LocalTime.now()
                val startStr = "%02d:%02d".format(nowTime.hour, nowTime.minute)
                val baseDesc = current.situationDescription.trim().ifBlank { current.selectedReason.label }
                val activeRules = preferencesRepository.preferencesFlow.firstOrNull()
                    ?.lifeRules
                    ?.filter { it.isActive }
                    ?.map { it.text }
                    .orEmpty()
                val desc = if (activeRules.isEmpty()) {
                    baseDesc
                } else {
                    "$baseDesc (Respect active boundaries: ${activeRules.joinToString("; ")})"
                }
                val res = aiRepository.adjustDayWithContext(
                    routineName = routine.routine.name,
                    situationDescription = desc,
                    remainingMinutes = current.remainingMinutes,
                    energyLevel = current.selectedEnergy,
                    startTime = startStr,
                    activities = current.originalActivities
                )
                res.fold(
                    onSuccess = { ai ->
                        _aiState.value = AdjustmentAiState.Comparison(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _aiState.value = AdjustmentAiState.Error(e.localizedMessage ?: "Failed to adapt schedule.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AdjustmentAiState.Error(e.localizedMessage ?: "Unexpected adaptation error.")
            }
        }
    }

    fun acceptAdjustedRoutine() {
        val current = uiState.value
        val routine = current.activeRoutine?.routine ?: return
        val comparison = _aiState.value as? AdjustmentAiState.Comparison ?: return

        viewModelScope.launch {
            val adaptedEntities = comparison.response.adjustedActivities.mapIndexed { idx, dto ->
                RoutineActivityEntity(
                    routineId = routine.id,
                    versionType = RoutineVersionType.SHORTER.name,
                    title = dto.title,
                    description = dto.description,
                    category = ActivityCategory.fromString(dto.category).name,
                    durationMinutes = dto.durationMinutes,
                    priority = ActivityPriority.fromString(dto.priority).name,
                    startTime = dto.startTime,
                    endTime = dto.endTime,
                    instructions = dto.instructions,
                    status = CompletionStatus.PENDING.name,
                    sortOrder = idx,
                    isFixedCommitment = dto.isFixedCommitment
                )
            }

            routineRepository.replaceVersionActivities(
                routineId = routine.id,
                versionType = RoutineVersionType.SHORTER,
                summary = comparison.response.summary,
                newActivities = adaptedEntities
            )
            preferencesRepository.setEnergyLevel(current.selectedEnergy)
            preferencesRepository.setDefaultAvailableMinutes(current.remainingMinutes)

            routineRepository.recordAdjustment(
                RoutineAdjustmentHistoryEntity(
                    routineId = routine.id,
                    routineName = routine.name,
                    reason = current.selectedReason.name,
                    availableMinutes = current.remainingMinutes,
                    energyLevel = current.selectedEnergy.name,
                    summary = comparison.response.summary,
                    preservedCount = comparison.response.preserved.size,
                    shortenedCount = comparison.response.shortened.size,
                    movedCount = comparison.response.moved.size,
                    replacedCount = comparison.response.replaced.size,
                    postponedCount = comparison.response.postponed.size
                )
            )
            _accepted.value = true
        }
    }

    fun rejectAdjustedRoutine() {
        _aiState.value = AdjustmentAiState.Idle
        _accepted.value = false
    }

    fun prepareMinimumEffortPlan(forceRefresh: Boolean = false) {
        val current = uiState.value
        val routine = current.activeRoutine ?: return
        if (_minimumState.value is MinimumModeState.Loading) return

        viewModelScope.launch {
            if (forceRefresh) {
                if (timerManager?.timerState?.value?.routineId == routine.routine.id) {
                    timerManager.stopTimer()
                }
                _minimumStarted.value = false
            }
            _minimumState.value = MinimumModeState.Loading
            try {
                val baseActivities = routine.activities
                    .filter { it.versionType == RoutineVersionType.NORMAL.name }
                    .ifEmpty { current.originalActivities }
                val res = aiRepository.generateMinimumEffort(
                    routineName = routine.routine.name,
                    energyLevel = EnergyLevel.VERY_LOW,
                    activities = baseActivities
                )
                res.fold(
                    onSuccess = { ai ->
                        _minimumState.value = MinimumModeState.Ready(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _minimumState.value = MinimumModeState.Error(e.localizedMessage ?: "Unable to build minimum plan.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _minimumState.value = MinimumModeState.Error(e.localizedMessage ?: "Minimum plan failed.")
            }
        }
    }

    fun startMinimumRoutine() {
        val current = uiState.value
        val routine = current.activeRoutine?.routine ?: return
        val ready = _minimumState.value as? MinimumModeState.Ready ?: return

        viewModelScope.launch {
            val entities = ready.response.activities.mapIndexed { idx, dto ->
                RoutineActivityEntity(
                    routineId = routine.id,
                    versionType = RoutineVersionType.MINIMUM.name,
                    title = dto.title,
                    description = dto.description,
                    category = ActivityCategory.fromString(dto.category).name,
                    durationMinutes = dto.durationMinutes.coerceAtLeast(1),
                    priority = ActivityPriority.fromString(dto.priority).name,
                    startTime = dto.startTime,
                    endTime = dto.endTime,
                    instructions = dto.instructions,
                    status = CompletionStatus.PENDING.name,
                    sortOrder = idx
                )
            }
            routineRepository.replaceVersionActivities(
                routineId = routine.id,
                versionType = RoutineVersionType.MINIMUM,
                summary = ready.response.summary,
                newActivities = entities
            )
            routineRepository.setActiveToday(routine.id)
            preferencesRepository.setEnergyLevel(EnergyLevel.VERY_LOW)

            val updatedDetails = routineRepository.getRoutineOnce(routine.id)
            val firstPending = updatedDetails?.activities
                ?.filter { it.versionType == RoutineVersionType.MINIMUM.name }
                ?.sortedBy { it.sortOrder }
                ?.firstOrNull { !CompletionStatus.fromString(it.status).isDone }

            if (firstPending != null) {
                timerManager?.startRoutineTimer(
                    activityId = firstPending.id,
                    routineId = routine.id,
                    routineName = "${updatedDetails.routine.name} (Minimum)",
                    activityTitle = firstPending.title,
                    durationMinutes = firstPending.durationMinutes,
                    forceRestart = true
                )
            } else if (timerManager?.timerState?.value?.routineId == routine.id) {
                timerManager.stopTimer()
            }
            _minimumStarted.value = true
        }
    }

    fun startOrResumeActiveMinimumStep() {
        val current = uiState.value
        val routine = current.activeRoutine?.routine ?: return
        val nextPending = current.minimumActiveActivities
            .firstOrNull { !CompletionStatus.fromString(it.status).isDone } ?: return
        val existing = timerManager?.timerState?.value
        val restartExpiredSameStep = existing != null &&
            existing.routineId == routine.id &&
            existing.activityId == nextPending.id &&
            existing.isCompleted
        timerManager?.startRoutineTimer(
            activityId = nextPending.id,
            routineId = routine.id,
            routineName = "${routine.name} (Minimum)",
            activityTitle = nextPending.title,
            durationMinutes = nextPending.durationMinutes,
            forceRestart = restartExpiredSameStep
        )
        _minimumStarted.value = true
    }

    fun toggleMinimumTimerPause() {
        timerManager?.togglePauseResume()
    }

    fun checkMinimumTimerExpired() {
        timerManager?.checkExpiredNow()
    }

    fun completeMinimumStepAndAdvance(activity: RoutineActivityEntity) {
        viewModelScope.launch {
            routineRepository.updateActivityStatus(
                activity = activity,
                newStatus = CompletionStatus.COMPLETED_MINIMUM,
                energyLevel = EnergyLevel.VERY_LOW
            )
            advanceMinimumTimerAfterStep(activity.routineId, activity.id)
        }
    }

    fun completeMinimumActivity(activity: RoutineActivityEntity) {
        viewModelScope.launch {
            val current = CompletionStatus.fromString(activity.status)
            val next = if (current == CompletionStatus.COMPLETED_MINIMUM) {
                CompletionStatus.PENDING
            } else {
                CompletionStatus.COMPLETED_MINIMUM
            }
            routineRepository.updateActivityStatus(
                activity = activity,
                newStatus = next,
                energyLevel = EnergyLevel.VERY_LOW
            )
            if (next == CompletionStatus.COMPLETED_MINIMUM &&
                timerManager?.timerState?.value?.activityId == activity.id
            ) {
                advanceMinimumTimerAfterStep(activity.routineId, activity.id)
            }
        }
    }

    private suspend fun advanceMinimumTimerAfterStep(
        routineId: Long,
        finishedActivityId: Long
    ) {
        val details = routineRepository.getRoutineOnce(routineId) ?: run {
            timerManager?.stopTimer()
            return
        }
        val nextPending = details.activities
            .filter { it.versionType == RoutineVersionType.MINIMUM.name }
            .sortedBy { it.sortOrder }
            .firstOrNull { it.id != finishedActivityId && !CompletionStatus.fromString(it.status).isDone }

        if (nextPending != null) {
            timerManager?.startRoutineTimer(
                activityId = nextPending.id,
                routineId = routineId,
                routineName = "${details.routine.name} (Minimum)",
                activityTitle = nextPending.title,
                durationMinutes = nextPending.durationMinutes,
                forceRestart = true
            )
        } else {
            timerManager?.stopTimer()
        }
    }

    class Factory(
        private val routineRepository: RoutineRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val aiRepository: AiRepository,
        private val timerManager: RoutineTimerManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AdjustmentViewModel(routineRepository, preferencesRepository, aiRepository, timerManager) as T
    }
}
