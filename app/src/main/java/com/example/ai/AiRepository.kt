package com.example.ai

import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.EnergyLevel

data class RoutineGenerationRequest(
    val routineName: String,
    val goals: String,
    val startTime: String,
    val endTime: String,
    val preferredActivities: String,
    val commitments: String,
    val categories: List<ActivityCategory>,
    val preferredDays: List<String>,
    val energyLevel: EnergyLevel,
    val targetDurationMinutes: Int
)

interface AiRepository {
    val isLiveGeminiEnabled: Boolean

    suspend fun generateRoutine(request: RoutineGenerationRequest): Result<AiExecutionResult<GeneratedRoutineResponse>>

    suspend fun adjustRoutine(
        routineName: String,
        reason: AdjustmentReason,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        startTime: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<AdjustedRoutineResponse>>

    suspend fun generateMinimumEffort(
        routineName: String,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<MinimumRoutineResponse>>

    suspend fun simulateWhatIf(
        routineName: String,
        availableMinutes: Int,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<SimulatedRoutineResponse>>

    suspend fun suggestSmartSwaps(
        activity: RoutineActivityEntity,
        energyLevel: EnergyLevel,
        availableMinutes: Int
    ): Result<AiExecutionResult<SmartSwapResponse>>

    suspend fun generateRoutineDnaAdvice(
        localStatsSummary: String
    ): Result<AiExecutionResult<RoutineDnaAdviceResponse>>

    suspend fun adjustDayWithContext(
        routineName: String,
        situationDescription: String,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        startTime: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<AdjustedRoutineResponse>>

    suspend fun generatePriorityRescue(
        availableMinutes: Int,
        customTasksText: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<PriorityRescueResponse>>

    suspend fun suggestWhatToDo(
        freeMinutes: Int,
        preference: String,
        previousTitles: List<String> = emptyList()
    ): Result<AiExecutionResult<WhatToDoResponse>>

    suspend fun generateBreakActivity(
        category: String,
        previousTitles: List<String> = emptyList()
    ): Result<AiExecutionResult<BreakActivitySuggestionResponse>>

    suspend fun generateSketchPrompt(
        previousPrompts: List<String> = emptyList()
    ): Result<AiExecutionResult<SketchPromptResponse>>

    suspend fun generateDiscoverItem(
        previousTitles: List<String> = emptyList()
    ): Result<AiExecutionResult<DiscoverItemResponse>>

    suspend fun generateDareItem(
        previousTitles: List<String> = emptyList()
    ): Result<AiExecutionResult<DareItemResponse>>
}
