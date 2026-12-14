package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiActivityDto
import com.example.ai.AiRepository
import com.example.ai.GeneratedRoutineResponse
import com.example.ai.RoutineGenerationRequest
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoutineRepository
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.EnergyLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalTime

sealed interface BuilderGenerationState {
    data object Idle : BuilderGenerationState
    data object Loading : BuilderGenerationState
    data class Review(
        val response: GeneratedRoutineResponse,
        val editableActivities: List<AiActivityDto>,
        val isDemoMode: Boolean,
        val notice: String?
    ) : BuilderGenerationState
    data class Error(val message: String) : BuilderGenerationState
}

data class RoutineBuilderUiState(
    val routineName: String = "Balanced Daily Flow",
    val goals: String = "Stay on top of study & move my body without burning out",
    val startTime: String = "18:00",
    val endTime: String = "19:30",
    val targetDurationMinutes: Int = 90,
    val preferredActivities: String = "Review lecture notes, Workout, Evening reading",
    val commitments: String = "",
    val selectedCategories: Set<ActivityCategory> = setOf(
        ActivityCategory.STUDY,
        ActivityCategory.FITNESS,
        ActivityCategory.RELAXATION
    ),
    val preferredDays: Set<String> = setOf("MON", "TUE", "WED", "THU", "FRI"),
    val energyLevel: EnergyLevel = EnergyLevel.MODERATE,
    val generationState: BuilderGenerationState = BuilderGenerationState.Idle,
    val savedRoutineId: Long? = null
)

class RoutineBuilderViewModel(
    private val aiRepository: AiRepository,
    private val routineRepository: RoutineRepository,
    private val preferencesRepository: UserPreferencesRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoutineBuilderUiState())
    val uiState: StateFlow<RoutineBuilderUiState> = _uiState.asStateFlow()

    fun updateRoutineName(value: String) = _uiState.update { it.copy(routineName = value) }
    fun updateGoals(value: String) = _uiState.update { it.copy(goals = value) }
    fun updateStartTime(value: String) {
        _uiState.update { state ->
            val parsedStart = parseBuilderTimeOrNull(value)
            if (parsedStart == null) {
                state.copy(startTime = value)
            } else {
                val (adjustedStart, adjustedEnd) = computeWindowFromDuration(parsedStart, state.targetDurationMinutes)
                state.copy(
                    startTime = value,
                    endTime = formatBuilderTime(adjustedEnd)
                )
            }
        }
    }

    fun updateEndTime(value: String) {
        _uiState.update { state ->
            val parsedStart = parseBuilderTimeOrNull(state.startTime)
            val parsedEnd = parseBuilderTimeOrNull(value)
            if (parsedStart != null && parsedEnd != null && parsedEnd.isAfter(parsedStart)) {
                val windowMins = Duration.between(parsedStart, parsedEnd).toMinutes().toInt()
                val updatedDuration = if (windowMins >= 10) windowMins.coerceIn(10, 360) else state.targetDurationMinutes
                state.copy(endTime = value, targetDurationMinutes = updatedDuration)
            } else {
                state.copy(endTime = value)
            }
        }
    }

    fun updateTargetDuration(minutes: Int) {
        val clamped = minutes.coerceIn(10, 360)
        _uiState.update { state ->
            val parsedStart = parseBuilderTimeOrNull(state.startTime) ?: LocalTime.of(18, 0)
            val (adjustedStart, adjustedEnd) = computeWindowFromDuration(parsedStart, clamped)
            state.copy(
                startTime = if (parseBuilderTimeOrNull(state.startTime) != null) formatBuilderTime(adjustedStart) else state.startTime,
                endTime = formatBuilderTime(adjustedEnd),
                targetDurationMinutes = clamped
            )
        }
    }
    fun updatePreferredActivities(value: String) = _uiState.update { it.copy(preferredActivities = value) }
    fun updateCommitments(value: String) = _uiState.update { it.copy(commitments = value) }
    fun updateEnergyLevel(level: EnergyLevel) = _uiState.update { it.copy(energyLevel = level) }

    fun toggleCategory(cat: ActivityCategory) {
        _uiState.update { state ->
            val next = state.selectedCategories.toMutableSet()
            if (!next.add(cat) && next.size > 1) next.remove(cat)
            state.copy(selectedCategories = next)
        }
    }

    fun toggleDay(day: String) {
        _uiState.update { state ->
            val next = state.preferredDays.toMutableSet()
            if (!next.add(day) && next.size > 1) next.remove(day)
            state.copy(preferredDays = next)
        }
    }

    fun generateRoutine() {
        val current = _uiState.value
        if (current.generationState is BuilderGenerationState.Loading) return

        viewModelScope.launch {
            _uiState.update { it.copy(generationState = BuilderGenerationState.Loading, savedRoutineId = null) }
            try {
                val activeRules = preferencesRepository?.preferencesFlow?.firstOrNull()
                    ?.lifeRules
                    ?.filter { it.isActive }
                    ?.map { it.text }
                    .orEmpty()
                val combinedCommitments = buildString {
                    if (current.commitments.isNotBlank()) {
                        append(current.commitments.trim())
                    }
                    if (activeRules.isNotEmpty()) {
                        if (isNotEmpty()) append(" | ")
                        append("Personal Boundaries: ")
                        append(activeRules.joinToString("; "))
                    }
                }
                val result = aiRepository.generateRoutine(
                    RoutineGenerationRequest(
                        routineName = current.routineName.ifBlank { "Adaptify Routine" },
                        goals = current.goals,
                        startTime = current.startTime,
                        endTime = current.endTime,
                        preferredActivities = current.preferredActivities,
                        commitments = combinedCommitments,
                        categories = current.selectedCategories.toList(),
                        preferredDays = current.preferredDays.toList(),
                        energyLevel = current.energyLevel,
                        targetDurationMinutes = current.targetDurationMinutes.coerceIn(10, 360)
                    )
                )
                result.fold(
                    onSuccess = { aiResult ->
                        _uiState.update {
                            it.copy(
                                generationState = BuilderGenerationState.Review(
                                    response = aiResult.data,
                                    editableActivities = aiResult.data.activities,
                                    isDemoMode = aiResult.isDemoMode,
                                    notice = aiResult.notice
                                )
                            )
                        }
                    },
                    onFailure = { e ->
                        _uiState.update {
                            it.copy(
                                generationState = BuilderGenerationState.Error(
                                    e.localizedMessage ?: "Could not generate a valid routine. Please adjust your inputs and retry."
                                )
                            )
                        }
                    }
                )
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(generationState = BuilderGenerationState.Error("Request timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(generationState = BuilderGenerationState.Error(e.localizedMessage ?: "Unexpected error occurred."))
                }
            }
        }
    }

    fun updateReviewActivity(index: Int, updated: AiActivityDto) {
        _uiState.update { state ->
            val review = state.generationState as? BuilderGenerationState.Review ?: return@update state
            val list = review.editableActivities.toMutableList()
            if (index !in list.indices) return@update state
            list[index] = updated
            state.copy(
                generationState = review.copy(editableActivities = recalculateTimes(list, state.startTime))
            )
        }
    }

    fun removeReviewActivity(index: Int) {
        _uiState.update { state ->
            val review = state.generationState as? BuilderGenerationState.Review ?: return@update state
            if (review.editableActivities.size <= 1) return@update state
            val list = review.editableActivities.toMutableList()
            list.removeAt(index)
            state.copy(
                generationState = review.copy(editableActivities = recalculateTimes(list, state.startTime))
            )
        }
    }

    fun saveReviewedRoutine(setAsActiveToday: Boolean = true) {
        val current = _uiState.value
        val review = current.generationState as? BuilderGenerationState.Review ?: return
        val normalDtos = review.editableActivities

        viewModelScope.launch {
            val normalEntities = normalDtos.mapIndexed { idx, dto ->
                RoutineActivityEntity(
                    routineId = 0,
                    versionType = "NORMAL",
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

            // Auto-derive companion Shorter & Minimum versions so flexible switching works immediately
            val shorterDtos = buildCompactVersion(normalDtos, factor = 0.6, startStr = current.startTime)
            val shorterEntities = shorterDtos.mapIndexed { idx, dto ->
                RoutineActivityEntity(
                    routineId = 0,
                    versionType = "SHORTER",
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

            val minDtos = buildCompactVersion(normalDtos.take(3), factor = 0.35, startStr = current.startTime, minFloor = 5, maxCap = 15)
            val minEntities = minDtos.mapIndexed { idx, dto ->
                RoutineActivityEntity(
                    routineId = 0,
                    versionType = "MINIMUM",
                    title = dto.title,
                    description = "Minimum effort version: ${dto.description}",
                    category = ActivityCategory.fromString(dto.category).name,
                    durationMinutes = dto.durationMinutes,
                    priority = ActivityPriority.fromString(dto.priority).name,
                    startTime = dto.startTime,
                    endTime = dto.endTime,
                    instructions = "Keep it light: ${dto.durationMinutes}m gentle focus.",
                    sortOrder = idx,
                    isFixedCommitment = dto.isFixedCommitment
                )
            }

            val newId = routineRepository.createOrUpdateRoutineWithVersions(
                routine = RoutineEntity(
                    name = review.response.routineName,
                    goal = current.goals.ifBlank { review.response.summary },
                    startTime = current.startTime,
                    endTime = current.endTime,
                    preferredDaysCsv = current.preferredDays.joinToString(","),
                    activeVersionType = "NORMAL",
                    isActiveToday = setAsActiveToday
                ),
                normalActivities = normalEntities,
                shorterActivities = shorterEntities,
                minimumActivities = minEntities,
                normalSummary = review.response.summary,
                shorterSummary = "Compact ${shorterEntities.sumOf { it.durationMinutes }}-minute adaptation.",
                minimumSummary = "Gentle ${minEntities.sumOf { it.durationMinutes }}-minute minimum effort essentials.",
                setAsActiveToday = setAsActiveToday
            )
            _uiState.update { it.copy(savedRoutineId = newId) }
        }
    }

    fun clearSavedNavigationFlag() {
        _uiState.update { it.copy(savedRoutineId = null, generationState = BuilderGenerationState.Idle) }
    }

    private fun buildCompactVersion(
        source: List<AiActivityDto>,
        factor: Double,
        startStr: String,
        minFloor: Int = 5,
        maxCap: Int = 45
    ): List<AiActivityDto> {
        val scaled = source.map { dto ->
            val newDur = (dto.durationMinutes * factor).toInt().coerceIn(minFloor, maxCap)
            dto.copy(durationMinutes = newDur)
        }
        return recalculateTimes(scaled, startStr)
    }

    private fun recalculateTimes(items: List<AiActivityDto>, startStr: String): List<AiActivityDto> {
        var cursor = try {
            val p = startStr.split(":")
            LocalTime.of(p[0].toInt(), p[1].toInt())
        } catch (_: Exception) {
            LocalTime.of(18, 0)
        }
        return items.map { item ->
            val end = cursor.plusMinutes(item.durationMinutes.toLong())
            val updated = item.copy(
                startTime = "%02d:%02d".format(cursor.hour, cursor.minute),
                endTime = "%02d:%02d".format(end.hour, end.minute)
            )
            cursor = end.plusMinutes(5)
            updated
        }
    }

    class Factory(
        private val aiRepository: AiRepository,
        private val routineRepository: RoutineRepository,
        private val preferencesRepository: UserPreferencesRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RoutineBuilderViewModel(aiRepository, routineRepository, preferencesRepository) as T
    }
}

internal fun parseBuilderTimeOrNull(value: String): LocalTime? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return LocalTime.of(hour, minute)
}

internal fun formatBuilderTime(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

internal fun computeWindowFromDuration(start: LocalTime, durationMinutes: Int): Pair<LocalTime, LocalTime> {
    val clamped = durationMinutes.coerceIn(10, 360)
    val maxSameDayEnd = LocalTime.of(23, 59)
    val remainingUntilEndOfDay = Duration.between(start, maxSameDayEnd).toMinutes().toInt()
    return if (remainingUntilEndOfDay >= clamped) {
        start to start.plusMinutes(clamped.toLong())
    } else {
        val shiftedStart = maxSameDayEnd.minusMinutes(clamped.toLong())
        shiftedStart to maxSameDayEnd
    }
}

