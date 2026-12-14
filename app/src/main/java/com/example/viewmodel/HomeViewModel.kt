package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthRepository
import com.example.auth.AuthSessionState
import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.ActivityCompletionEntity
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoutineRepository
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.model.FeaturedRoutineTemplate
import com.example.domain.model.RoutineVersionType
import com.example.domain.usecase.PersonalizedRoutineRecommender
import com.example.domain.usecase.PriorityRescueEngine
import com.example.domain.usecase.PriorityRescueRecommendation
import com.example.domain.usecase.SparkIdeaEngine
import com.example.domain.usecase.SparkSuggestion
import com.example.notifications.RoutineTimerManager
import com.example.notifications.RoutineTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

data class HomeRoutineAnalytics(
    val todayCompletionPct: Int = 0,
    val weeklyConsistencyPct: Int = 0,
    val timeFitPct: Int = 100,
    val energyReadinessPct: Int = 70
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val profile: UserProfileEntity? = null,
    val preferences: UserPreferences = UserPreferences(),
    val activeRoutine: RoutineWithDetails? = null,
    val allRoutines: List<RoutineWithDetails> = emptyList(),
    val todayActivities: List<RoutineActivityEntity> = emptyList(),
    val completedCount: Int = 0,
    val skippedCount: Int = 0,
    val remainingCount: Int = 0,
    val completionFraction: Float = 0f,
    val remainingMinutesNeeded: Int = 0,
    val routineAnalytics: HomeRoutineAnalytics = HomeRoutineAnalytics(),
    val priorityRescue: PriorityRescueRecommendation? = null,
    val currentSpark: SparkSuggestion? = null,
    val realityCheckedToday: Boolean = false,
    val recommendedRoutines: List<FeaturedRoutineTemplate> = emptyList(),
    val existingRoutineTitlesLower: Set<String> = emptySet(),
    val isGuest: Boolean = false,
    val shouldShowAccountReminder: Boolean = false,
    val activeTimerState: RoutineTimerState? = null
)

class HomeViewModel(
    private val routineRepository: RoutineRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository? = null,
    private val timerManager: RoutineTimerManager? = null,
    private val rescueEngine: PriorityRescueEngine = PriorityRescueEngine(),
    private val sparkEngine: SparkIdeaEngine = SparkIdeaEngine()
) : ViewModel() {

    private val _sparkCache = MutableStateFlow<Pair<Int, SparkSuggestion>?>(null)

    init {
        viewModelScope.launch {
            routineRepository.ensureSeeded()
        }
    }

    fun refreshSpark() {
        val mins = uiState.value.preferences.defaultAvailableMinutes
        _sparkCache.value = mins to sparkEngine.getRandomSpark(mins)
    }

    private val baseDataFlow = combine(
        routineRepository.profileFlow,
        preferencesRepository.preferencesFlow,
        routineRepository.activeRoutineFlow,
        routineRepository.allRoutinesFlow,
        routineRepository.realityChecksFlow
    ) { profile, prefs, active, all, realityChecks ->
        BaseHomeSnapshot(profile, prefs, active, all, realityChecks)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        baseDataFlow,
        routineRepository.completionsFlow,
        authRepository?.sessionState ?: flowOf(AuthSessionState()),
        timerManager?.timerState ?: flowOf(null)
    ) { base, allCompletions, authSession, activeTimer ->
        val profile = base.profile
        val prefs = base.prefs
        val active = base.active
        val all = base.all
        val realityChecks = base.realityChecks

        val effectiveRoutine = active ?: all.firstOrNull()
        val activeVersion = effectiveRoutine?.routine?.activeVersionType ?: RoutineVersionType.NORMAL.name
        val activities = effectiveRoutine?.activities
            ?.filter { it.versionType == activeVersion }
            ?.sortedBy { it.sortOrder }
            .orEmpty()

        val completed = activities.count { CompletionStatus.fromString(it.status).isDone }
        val skipped = activities.count { CompletionStatus.fromString(it.status) == CompletionStatus.SKIPPED }
        val remainingList = activities.filter { CompletionStatus.fromString(it.status) == CompletionStatus.PENDING }
        val fraction = if (activities.isEmpty()) 0f else completed.toFloat() / activities.size

        val rescue = rescueEngine.rescue(activities, prefs.defaultAvailableMinutes)
        val cachedSpark = _sparkCache.value
        val spark = if (cachedSpark != null && cachedSpark.first == prefs.defaultAvailableMinutes) {
            cachedSpark.second
        } else {
            sparkEngine.getRandomSpark(prefs.defaultAvailableMinutes).also { generated ->
                _sparkCache.value = prefs.defaultAvailableMinutes to generated
            }
        }
        val todayIso = java.time.LocalDate.now().toString()
        val checkedToday = realityChecks.any { it.dateIso == todayIso }
        val recommendations = PersonalizedRoutineRecommender.recommendForUser(
            routines = all,
            preferences = prefs,
            profile = profile
        )

        val nowMs = System.currentTimeMillis()
        val notDismissed = nowMs > prefs.accountReminderDismissedUntilMs
        val hasMeaningfulProgress = all.size >= 3 || allCompletions.size >= 3 || completed >= 2 || realityChecks.isNotEmpty()
        val showReminder = authSession.isGuest && notDismissed && hasMeaningfulProgress

        val remainingMinutes = remainingList.sumOf { it.durationMinutes }
        val routineAnalytics = computeHomeRoutineAnalytics(
            todayActivities = activities,
            allCompletions = allCompletions,
            availableMinutes = prefs.defaultAvailableMinutes,
            energyLevel = prefs.currentEnergyLevel
        )

        HomeUiState(
            isLoading = false,
            profile = profile,
            preferences = prefs,
            activeRoutine = effectiveRoutine,
            allRoutines = all,
            todayActivities = activities,
            completedCount = completed,
            skippedCount = skipped,
            remainingCount = remainingList.size,
            completionFraction = fraction,
            remainingMinutesNeeded = remainingMinutes,
            routineAnalytics = routineAnalytics,
            priorityRescue = rescue,
            currentSpark = spark,
            realityCheckedToday = checkedToday,
            recommendedRoutines = recommendations,
            existingRoutineTitlesLower = all.map { it.routine.name.trim().lowercase(Locale.ROOT) }.toSet(),
            isGuest = authSession.isGuest,
            shouldShowAccountReminder = showReminder,
            activeTimerState = activeTimer
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    private data class BaseHomeSnapshot(
        val profile: UserProfileEntity?,
        val prefs: UserPreferences,
        val active: RoutineWithDetails?,
        val all: List<RoutineWithDetails>,
        val realityChecks: List<com.example.data.local.entity.DailyRealityCheckEntity>
    )

    fun toggleActivityCompleted(activity: RoutineActivityEntity) {
        viewModelScope.launch {
            val current = CompletionStatus.fromString(activity.status)
            val target = if (current.isDone) {
                CompletionStatus.PENDING
            } else if (activity.versionType == RoutineVersionType.MINIMUM.name) {
                CompletionStatus.COMPLETED_MINIMUM
            } else {
                CompletionStatus.COMPLETED_NORMAL
            }
            routineRepository.updateActivityStatus(
                activity = activity,
                newStatus = target,
                energyLevel = uiState.value.preferences.currentEnergyLevel
            )
            if (target.isDone && timerManager?.timerState?.value?.activityId == activity.id) {
                advanceOrStopAfterStep(activity.routineId, activity.id, activity.versionType)
            }
        }
    }

    fun startGuidedRoutineSession() {
        val snapshot = uiState.value
        val routineDetails = snapshot.activeRoutine ?: snapshot.allRoutines.firstOrNull() ?: return
        val nextPending = snapshot.todayActivities.firstOrNull { !CompletionStatus.fromString(it.status).isDone }
        if (nextPending != null) {
            val existing = timerManager?.timerState?.value
            val restartExpiredSameStep = existing != null &&
                existing.routineId == routineDetails.routine.id &&
                existing.activityId == nextPending.id &&
                existing.isCompleted
            timerManager?.startRoutineTimer(
                activityId = nextPending.id,
                routineId = routineDetails.routine.id,
                routineName = routineDetails.routine.name,
                activityTitle = nextPending.title,
                durationMinutes = nextPending.durationMinutes,
                forceRestart = restartExpiredSameStep
            )
        }
    }

    fun toggleGuidedTimerPause() {
        timerManager?.togglePauseResume()
    }

    fun checkTimerExpired() {
        timerManager?.checkExpiredNow()
    }

    fun completeGuidedStep(activity: RoutineActivityEntity) {
        viewModelScope.launch {
            val target = if (activity.versionType == RoutineVersionType.MINIMUM.name) {
                CompletionStatus.COMPLETED_MINIMUM
            } else {
                CompletionStatus.COMPLETED_NORMAL
            }
            routineRepository.updateActivityStatus(
                activity = activity,
                newStatus = target,
                energyLevel = uiState.value.preferences.currentEnergyLevel
            )
            advanceOrStopAfterStep(activity.routineId, activity.id, activity.versionType)
        }
    }

    private suspend fun advanceOrStopAfterStep(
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

    fun skipActivity(activity: RoutineActivityEntity) {
        viewModelScope.launch {
            val current = CompletionStatus.fromString(activity.status)
            val target = if (current == CompletionStatus.SKIPPED) CompletionStatus.PENDING else CompletionStatus.SKIPPED
            routineRepository.updateActivityStatus(
                activity = activity,
                newStatus = target,
                energyLevel = uiState.value.preferences.currentEnergyLevel
            )
            if (target == CompletionStatus.SKIPPED && timerManager?.timerState?.value?.activityId == activity.id) {
                advanceOrStopAfterStep(activity.routineId, activity.id, activity.versionType)
            }
        }
    }

    fun setEnergyLevel(energy: EnergyLevel) {
        viewModelScope.launch {
            preferencesRepository.setEnergyLevel(energy)
        }
    }

    fun setAvailableMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultAvailableMinutes(minutes)
        }
    }

    fun switchActiveRoutine(routineId: Long) {
        viewModelScope.launch {
            routineRepository.setActiveToday(routineId)
        }
    }

    fun switchActiveVersion(versionType: RoutineVersionType) {
        val routineId = uiState.value.activeRoutine?.routine?.id ?: return
        if (timerManager?.timerState?.value?.routineId == routineId) {
            timerManager.stopTimer()
        }
        viewModelScope.launch {
            routineRepository.switchRoutineVersion(routineId, versionType)
        }
    }

    fun resetTodayRoutine() {
        val routine = uiState.value.activeRoutine?.routine ?: return
        if (timerManager?.timerState?.value?.routineId == routine.id) {
            timerManager.stopTimer()
        }
        viewModelScope.launch {
            routineRepository.resetTodayRoutineStatuses(
                routine.id,
                RoutineVersionType.fromString(routine.activeVersionType)
            )
        }
    }

    fun saveRealityCheck(mood: String, energy: String, reflection: String) {
        viewModelScope.launch {
            routineRepository.saveRealityCheck(mood, energy, reflection)
        }
    }

    fun dismissAccountReminder() {
        viewModelScope.launch {
            preferencesRepository.dismissAccountReminderFor24Hours()
        }
    }

    class Factory(
        private val routineRepository: RoutineRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val authRepository: AuthRepository? = null,
        private val timerManager: RoutineTimerManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(routineRepository, preferencesRepository, authRepository, timerManager) as T
    }
}

fun computeHomeRoutineAnalytics(
    todayActivities: List<RoutineActivityEntity>,
    allCompletions: List<ActivityCompletionEntity>,
    availableMinutes: Int,
    energyLevel: EnergyLevel,
    today: LocalDate = LocalDate.now()
): HomeRoutineAnalytics {
    val completedToday = todayActivities.count { CompletionStatus.fromString(it.status).isDone }
    val todayPct = if (todayActivities.isEmpty()) {
        0
    } else {
        ((completedToday.toFloat() / todayActivities.size) * 100f).roundToInt().coerceIn(0, 100)
    }

    val last7Iso = (0L..6L).map { today.minusDays(it).toString() }.toSet()
    val weekRecords = allCompletions.filter { it.dateIso in last7Iso }
    val weeklyPct = if (weekRecords.isNotEmpty()) {
        val doneWeek = weekRecords.count { CompletionStatus.fromString(it.status).isDone }
        ((doneWeek.toFloat() / weekRecords.size) * 100f).roundToInt().coerceIn(0, 100)
    } else {
        todayPct
    }

    val remainingMins = todayActivities
        .filter { CompletionStatus.fromString(it.status) == CompletionStatus.PENDING }
        .sumOf { it.durationMinutes }
    val timeFitPct = when {
        todayActivities.isEmpty() -> 100
        remainingMins <= 0 -> 100
        availableMinutes <= 0 -> 0
        else -> ((availableMinutes.toFloat() / remainingMins) * 100f).roundToInt().coerceIn(0, 100)
    }

    val energyPct = when (energyLevel) {
        EnergyLevel.HIGH -> 95
        EnergyLevel.MODERATE -> 70
        EnergyLevel.LOW -> 45
        EnergyLevel.VERY_LOW -> 25
    }

    return HomeRoutineAnalytics(
        todayCompletionPct = todayPct,
        weeklyConsistencyPct = weeklyPct,
        timeFitPct = timeFitPct,
        energyReadinessPct = energyPct
    )
}
