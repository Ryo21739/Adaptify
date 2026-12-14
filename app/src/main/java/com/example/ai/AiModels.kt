package com.example.ai

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AiActivityDto(
    val title: String,
    val description: String,
    val category: String,
    val durationMinutes: Int,
    val priority: String,
    val startTime: String,
    val endTime: String,
    val instructions: String,
    val isFixedCommitment: Boolean = false
)

@JsonClass(generateAdapter = true)
data class GeneratedRoutineResponse(
    val routineName: String,
    val totalDurationMinutes: Int,
    val summary: String,
    val activities: List<AiActivityDto>
)

@JsonClass(generateAdapter = true)
data class AdjustedActivityChangeDto(
    val title: String,
    val changeType: String, // PRESERVED, SHORTENED, MOVED, REPLACED, POSTPONED
    val detail: String
)

@JsonClass(generateAdapter = true)
data class AdjustedRoutineResponse(
    val summary: String,
    val totalDurationMinutes: Int,
    val preserved: List<String>,
    val shortened: List<AdjustedActivityChangeDto>,
    val moved: List<AdjustedActivityChangeDto>,
    val replaced: List<AdjustedActivityChangeDto>,
    val postponed: List<String>,
    val adjustedActivities: List<AiActivityDto>,
    val tasksToCompleteFirst: List<String> = emptyList(),
    val explanation: String = ""
)

@JsonClass(generateAdapter = true)
data class PriorityRescueItemDto(
    val activityId: Long? = null,
    val title: String,
    val durationMinutes: Int,
    val whyItMatters: String,
    val timeAllocation: String,
    val instructions: String,
    val category: String,
    val priority: String
)

@JsonClass(generateAdapter = true)
data class PriorityRescueResponse(
    val availableMinutes: Int,
    val headline: String,
    val selectedTasks: List<PriorityRescueItemDto>,
    val summary: String
)

@JsonClass(generateAdapter = true)
data class WhatToDoSuggestionDto(
    val title: String,
    val durationMinutes: Int,
    val category: String,
    val explanation: String,
    val firstStep: String
)

@JsonClass(generateAdapter = true)
data class WhatToDoResponse(
    val freeMinutes: Int,
    val preference: String,
    val suggestions: List<WhatToDoSuggestionDto>
)

@JsonClass(generateAdapter = true)
data class BreakActivitySuggestionResponse(
    val category: String,
    val title: String,
    val durationLabel: String,
    val description: String,
    val instructions: List<String>,
    val badgeLabel: String
)

@JsonClass(generateAdapter = true)
data class SketchPromptResponse(
    val prompt: String,
    val tip: String
)

@JsonClass(generateAdapter = true)
data class DiscoverItemResponse(
    val title: String,
    val interestingFact: String,
    val explanation: String,
    val followUpQuestion: String? = null
)

@JsonClass(generateAdapter = true)
data class DareItemResponse(
    val title: String,
    val instructions: String,
    val estimatedMinutes: Int,
    val difficultyLevel: String
)

@JsonClass(generateAdapter = true)
data class MinimumRoutineResponse(
    val summary: String,
    val encouragement: String,
    val totalDurationMinutes: Int,
    val activities: List<AiActivityDto>
)

@JsonClass(generateAdapter = true)
data class SimulatedRoutineResponse(
    val availableMinutes: Int,
    val totalMinutesUsed: Int,
    val summary: String,
    val remainingActivities: List<String>,
    val shortenedActivities: List<AdjustedActivityChangeDto>,
    val postponedActivities: List<String>,
    val simulatedActivities: List<AiActivityDto>
)

@JsonClass(generateAdapter = true)
data class SwapSuggestionDto(
    val title: String,
    val description: String,
    val category: String,
    val durationMinutes: Int,
    val instructions: String,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class SmartSwapResponse(
    val originalTitle: String,
    val suggestions: List<SwapSuggestionDto>
)

@JsonClass(generateAdapter = true)
data class RoutineDnaAdviceResponse(
    val headline: String,
    val recommendations: List<String>
)

data class AiExecutionResult<T>(
    val data: T,
    val isDemoMode: Boolean,
    val notice: String? = null
)
