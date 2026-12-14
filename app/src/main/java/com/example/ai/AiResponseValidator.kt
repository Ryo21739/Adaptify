package com.example.ai

import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import java.time.Duration
import java.time.LocalTime
import java.util.Locale

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val errors: List<String>) : ValidationResult()
}

class AiResponseValidator {

    private val validCategories = ActivityCategory.entries.map { it.name }.toSet()
    private val validPriorities = ActivityPriority.entries.map { it.name }.toSet()

    fun validateRoutine(
        activities: List<AiActivityDto>,
        maxAvailableMinutes: Int?,
        windowStart: String? = null,
        windowEnd: String? = null
    ): ValidationResult {
        val errors = mutableListOf<String>()
        if (activities.isEmpty()) {
            errors.add("Routine must contain at least one activity.")
            return ValidationResult.Invalid(errors)
        }
        if (activities.size > 24) {
            errors.add("Routine contains too many activities (${activities.size}). Keep it realistic (24 or fewer).")
        }

        val parsedSlots = mutableListOf<Triple<String, LocalTime, LocalTime>>()

        activities.forEachIndexed { idx, act ->
            val label = act.title.trim().ifBlank { "Activity #${idx + 1}" }
            if (act.title.trim().length < 2) {
                errors.add("Activity #${idx + 1} is missing a meaningful title.")
            }
            if (act.instructions.isBlank()) {
                errors.add("$label is missing clear instructions.")
            }
            if (act.durationMinutes <= 0) {
                errors.add("$label has an invalid non-positive duration (${act.durationMinutes}m).")
            } else if (act.durationMinutes > 480) {
                errors.add("$label duration (${act.durationMinutes}m) is unrealistically long.")
            }
            if (act.priority.trim().uppercase(Locale.ROOT) !in validPriorities) {
                errors.add("$label has invalid priority '${act.priority}'.")
            }
            if (act.category.trim().uppercase(Locale.ROOT) !in validCategories) {
                errors.add("$label has unknown category '${act.category}'.")
            }

            val start = parseTime(act.startTime)
            val end = parseTime(act.endTime)
            if (start == null || end == null) {
                errors.add("$label has invalid time format (${act.startTime} - ${act.endTime}). Expected HH:mm.")
            } else if (!end.isAfter(start)) {
                errors.add("$label end time (${act.endTime}) must be after start time (${act.startTime}).")
            } else {
                val spanMinutes = Duration.between(start, end).toMinutes().toInt()
                if (act.durationMinutes > 0 && spanMinutes != act.durationMinutes) {
                    errors.add(
                        "$label time span (${act.startTime}-${act.endTime} = ${spanMinutes}m) does not match durationMinutes (${act.durationMinutes}m)."
                    )
                }
                parsedSlots.add(Triple(label, start, end))
            }
        }

        // Check overlapping schedules
        val sorted = parsedSlots.sortedBy { it.second }
        for (i in 0 until sorted.size - 1) {
            val current = sorted[i]
            val next = sorted[i + 1]
            if (current.third.isAfter(next.second)) {
                errors.add("Overlapping schedule detected: '${current.first}' ends at ${current.third} after '${next.first}' starts at ${next.second}.")
            }
        }

        // Check total duration against available time
        val totalMinutes = activities.sumOf { it.durationMinutes.coerceAtLeast(0) }
        if (maxAvailableMinutes != null && totalMinutes > maxAvailableMinutes) {
            errors.add("Total scheduled duration (${totalMinutes}m) exceeds available time (${maxAvailableMinutes}m).")
        }

        // Check window bounds if supplied
        val wStart = windowStart?.let(::parseTime)
        val wEnd = windowEnd?.let(::parseTime)
        if (wStart != null && wEnd != null && wEnd.isAfter(wStart)) {
            parsedSlots.forEach { (label, start, end) ->
                if (start.isBefore(wStart) || end.isAfter(wEnd)) {
                    errors.add("$label ($start-$end) falls outside available hours ($wStart-$wEnd).")
                }
            }
        }

        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validatePriorityRescue(
        response: PriorityRescueResponse,
        requestedAvailableMinutes: Int,
        validActivityIds: Set<Long>
    ): ValidationResult {
        val errors = mutableListOf<String>()
        val budget = requestedAvailableMinutes.coerceAtLeast(1)
        if (response.headline.isBlank()) {
            errors.add("Priority Rescue headline cannot be blank.")
        }
        if (response.summary.isBlank()) {
            errors.add("Priority Rescue summary cannot be blank.")
        }
        if (response.selectedTasks.isEmpty() || response.selectedTasks.size > 2) {
            errors.add("Priority Rescue must select 1 or 2 high-impact tasks (got ${response.selectedTasks.size}).")
        }

        val seenTitles = mutableSetOf<String>()
        var totalMinutes = 0
        response.selectedTasks.forEachIndexed { idx, task ->
            val label = task.title.trim().ifBlank { "Rescued Task #${idx + 1}" }
            if (task.title.isBlank()) {
                errors.add("Rescued task #${idx + 1} is missing a title.")
            } else if (!seenTitles.add(task.title.trim().lowercase(Locale.ROOT))) {
                errors.add("Duplicate rescued task '$label'.")
            }
            if (task.durationMinutes <= 0) {
                errors.add("$label must have positive duration.")
            } else if (task.durationMinutes > budget) {
                errors.add("$label duration (${task.durationMinutes}m) exceeds available time (${budget}m).")
            }
            totalMinutes += task.durationMinutes.coerceAtLeast(0)
            if (task.whyItMatters.isBlank()) errors.add("$label is missing whyItMatters.")
            if (task.timeAllocation.isBlank()) errors.add("$label is missing timeAllocation.")
            if (task.instructions.isBlank()) errors.add("$label is missing instructions.")
            if (task.category.trim().uppercase(Locale.ROOT) !in validCategories) {
                errors.add("$label has invalid category '${task.category}'.")
            }
            if (task.priority.trim().uppercase(Locale.ROOT) !in validPriorities) {
                errors.add("$label has invalid priority '${task.priority}'.")
            }
            val actId = task.activityId
            if (actId != null && actId !in validActivityIds) {
                errors.add("$label references unknown activity ID $actId.")
            }
        }
        if (totalMinutes > budget) {
            errors.add("Total rescued duration (${totalMinutes}m) exceeds available time (${budget}m).")
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validateWhatToDo(
        response: WhatToDoResponse,
        freeMinutes: Int
    ): ValidationResult {
        val errors = mutableListOf<String>()
        val budget = freeMinutes.coerceAtLeast(1)
        if (response.suggestions.size !in 2..3) {
            errors.add("Expected 2 to 3 activity ideas, got ${response.suggestions.size}.")
        }
        val seen = mutableSetOf<String>()
        response.suggestions.forEachIndexed { idx, item ->
            val label = item.title.trim().ifBlank { "Suggestion #${idx + 1}" }
            if (item.title.isBlank()) {
                errors.add("Suggestion #${idx + 1} is missing a title.")
            } else if (!seen.add(item.title.trim().lowercase(Locale.ROOT))) {
                errors.add("Duplicate suggestion '$label'.")
            }
            if (item.durationMinutes !in 1..budget) {
                errors.add("$label duration (${item.durationMinutes}m) must fit within $budget minutes.")
            }
            if (item.category.trim().uppercase(Locale.ROOT) !in validCategories) {
                errors.add("$label has invalid category '${item.category}'.")
            }
            if (item.explanation.isBlank()) errors.add("$label is missing an explanation.")
            if (item.firstStep.isBlank()) errors.add("$label is missing a first step.")
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validateSmartSwap(
        response: SmartSwapResponse,
        maxMinutes: Int
    ): ValidationResult {
        val errors = mutableListOf<String>()
        val cap = maxMinutes.coerceAtLeast(1)
        if (response.originalTitle.isBlank()) {
            errors.add("Smart Swap originalTitle cannot be blank.")
        }
        if (response.suggestions.isEmpty() || response.suggestions.size > 3) {
            errors.add("Smart Swap must provide 1 to 3 suggestions (got ${response.suggestions.size}).")
        }
        val seen = mutableSetOf<String>()
        response.suggestions.forEachIndexed { idx, s ->
            val label = s.title.trim().ifBlank { "Alternative #${idx + 1}" }
            if (s.title.isBlank()) {
                errors.add("Alternative #${idx + 1} is missing a title.")
            } else if (!seen.add(s.title.trim().lowercase(Locale.ROOT))) {
                errors.add("Duplicate swap alternative '$label'.")
            }
            if (s.durationMinutes !in 1..cap) {
                errors.add("$label duration (${s.durationMinutes}m) exceeds original activity limit (${cap}m).")
            }
            if (s.category.trim().uppercase(Locale.ROOT) !in validCategories) {
                errors.add("$label has invalid category '${s.category}'.")
            }
            if (s.description.isBlank()) errors.add("$label is missing description.")
            if (s.instructions.isBlank()) errors.add("$label is missing instructions.")
            if (s.reason.isBlank()) errors.add("$label is missing reason.")
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validateRoutineDnaAdvice(response: RoutineDnaAdviceResponse): ValidationResult {
        val errors = mutableListOf<String>()
        if (response.headline.isBlank()) {
            errors.add("Routine DNA headline cannot be blank.")
        }
        val clean = response.recommendations.map { it.trim() }.filter { it.isNotBlank() }
        if (clean.isEmpty() || response.recommendations.size > 5) {
            errors.add("Expected 1 to 5 Routine DNA recommendations.")
        } else if (clean.size != response.recommendations.size) {
            errors.add("Routine DNA recommendations cannot contain blank items.")
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validateBreakActivity(response: BreakActivitySuggestionResponse): ValidationResult {
        val errors = mutableListOf<String>()
        if (response.category.isBlank()) errors.add("Break activity category cannot be blank.")
        if (response.title.isBlank()) errors.add("Break activity title cannot be blank.")
        if (response.durationLabel.isBlank()) errors.add("Break activity durationLabel cannot be blank.")
        if (response.description.isBlank()) errors.add("Break activity description cannot be blank.")
        if (response.badgeLabel.isBlank()) errors.add("Break activity badgeLabel cannot be blank.")
        if (response.instructions.isEmpty() || response.instructions.any { it.isBlank() }) {
            errors.add("Break activity must include non-blank step instructions.")
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validateSketchPrompt(response: SketchPromptResponse): ValidationResult {
        val errors = mutableListOf<String>()
        if (response.prompt.isBlank()) errors.add("Sketch prompt cannot be blank.")
        if (response.tip.isBlank()) errors.add("Sketch tip cannot be blank.")
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validateDiscoverItem(response: DiscoverItemResponse): ValidationResult {
        val errors = mutableListOf<String>()
        if (response.title.isBlank()) errors.add("Discover title cannot be blank.")
        if (response.interestingFact.isBlank()) errors.add("Discover interestingFact cannot be blank.")
        if (response.explanation.isBlank()) errors.add("Discover explanation cannot be blank.")
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    fun validateDareItem(response: DareItemResponse): ValidationResult {
        val errors = mutableListOf<String>()
        if (response.title.isBlank()) errors.add("Dare title cannot be blank.")
        if (response.instructions.isBlank()) errors.add("Dare instructions cannot be blank.")
        if (response.estimatedMinutes !in 1..30) {
            errors.add("Dare estimatedMinutes (${response.estimatedMinutes}) must be between 1 and 30.")
        }
        if (response.difficultyLevel.isBlank()) errors.add("Dare difficultyLevel cannot be blank.")
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    private fun parseTime(value: String): LocalTime? {
        return try {
            val parts = value.trim().split(":")
            if (parts.size != 2) return null
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        } catch (_: Exception) {
            null
        }
    }
}
