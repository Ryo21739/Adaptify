package com.example.ai

import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.EnergyLevel

object AiPromptBuilder {

    const val SYSTEM_INSTRUCTION =
        "You are Adaptify, an intelligent and supportive routine-planning assistant. " +
            "Your responsibility is to create realistic, flexible, and sustainable daily routines grounded strictly in the user's provided inputs. " +
            "Prioritize the user's goals, available time, fixed commitments, energy level, and activity priorities. " +
            "When a user has less time or energy than expected, adapt gently instead of treating the original plan as a failure. " +
            "STRICT GROUNDING RULES: " +
            "(1) Never use guilt-based language. " +
            "(2) Never schedule overlapping startTime/endTime blocks; use 24-hour HH:mm times (00:00 to 23:59) where Duration(startTime, endTime) equals durationMinutes exactly. " +
            "(3) Never exceed the stated available minutes or window bounds. " +
            "(4) Category MUST be one of: STUDY, WORK, FITNESS, PERSONAL, HOUSEHOLD, RELAXATION. " +
            "(5) Priority MUST be one of: HIGH, MEDIUM, LOW. " +
            "(6) Never invent statistics, personal facts, or activityId values that were not provided in the prompt."

    fun buildRoutineGenerationPrompt(
        routineName: String,
        goals: String,
        startTime: String,
        endTime: String,
        preferredActivities: String,
        commitments: String,
        preferredCategories: List<ActivityCategory>,
        preferredDays: List<String>,
        energyLevel: EnergyLevel,
        targetDurationMinutes: Int
    ): String = """
        Generate a personalized, realistic daily routine in strict JSON matching the schema.
        Routine Name: ${routineName.ifBlank { "Adaptify Routine" }}
        Main Goals: ${goals.ifBlank { "Steady, balanced daily progress" }}
        Available Window: $startTime to $endTime (every activity must start >= $startTime and end <= $endTime)
        Max Total Duration: $targetDurationMinutes minutes
        Preferred Activities: ${preferredActivities.ifBlank { "None specified" }}
        Daily Commitments (fixed): ${commitments.ifBlank { "None" }}
        Categories: ${preferredCategories.joinToString { it.name }}
        Preferred Days: ${preferredDays.joinToString()}
        Current Energy Level: ${energyLevel.name} (${energyLevel.label})
        Rules:
        - Use 24-hour HH:mm for startTime and endTime.
        - For EVERY activity, Duration(startTime, endTime) in minutes MUST equal durationMinutes, and endTime must be strictly after startTime.
        - Never overlap activity blocks; leave short 5-minute transition buffers when helpful if time permits.
        - Sum of all activity durationMinutes MUST be <= $targetDurationMinutes, and totalDurationMinutes MUST equal that sum.
        - Provide clear, encouraging non-empty instructions for every activity.
    """.trimIndent()

    fun buildAdjustmentPrompt(
        routineName: String,
        reason: AdjustmentReason,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        currentTime: String,
        activities: List<RoutineActivityEntity>
    ): String {
        val listSummary = activities.joinToString("\n") {
            "- ${it.title} [${it.category}, ${it.priority}, ${it.durationMinutes}m, ${it.startTime}-${it.endTime}, status=${it.status}, fixed=${it.isFixedCommitment}]"
        }
        return """
            Adjust the user's routine gently and realistically in strict JSON matching the schema.
            Routine: $routineName
            What Changed: ${reason.label}
            Remaining Available Time: $remainingMinutes minutes (schedule blocks starting from $currentTime without crossing midnight)
            Current Energy Level: ${energyLevel.name}
            Activities:
            $listSummary
            Rules:
            - Preserve already completed activities in 'preserved' context; reschedule only incomplete activities.
            - Prioritize HIGH priority and fixed commitments grounded in the list above.
            - Shorten, move, replace, or postpone lower-priority items so total remaining durationMinutes <= $remainingMinutes.
            - Use 24-hour HH:mm times where Duration(startTime, endTime) equals durationMinutes, with zero overlap.
            - Never use guilt-based language. totalDurationMinutes must equal sum of adjustedActivities.durationMinutes.
        """.trimIndent()
    }

    fun buildMinimumEffortPrompt(
        routineName: String,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): String {
        val listSummary = activities.joinToString("\n") {
            "- ${it.title} (${it.category}, ${it.durationMinutes}m, ${it.priority}, ${it.startTime}-${it.endTime})"
        }.ifBlank { "- Gentle daily check-in (PERSONAL, 10m, HIGH)" }
        return """
            Generate a Minimum Effort version of this routine in strict JSON matching the schema.
            Routine: $routineName
            Energy Level: ${energyLevel.name}
            Original Activities:
            $listSummary
            Rules:
            - Shrink core activities into tiny realistic wins (5 to 15 minutes each).
            - Reinforce that minimum effort counts as real progress without guilt.
            - Use non-overlapping 24-hour HH:mm times where Duration(startTime, endTime) equals durationMinutes.
            - totalDurationMinutes must equal sum of activities.durationMinutes.
        """.trimIndent()
    }

    fun buildWhatIfSimulatorPrompt(
        routineName: String,
        availableMinutes: Int,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): String {
        val listSummary = activities.joinToString("\n") {
            "- ${it.title} (${it.category}, ${it.durationMinutes}m, ${it.priority}, fixed=${it.isFixedCommitment})"
        }
        return """
            Simulate how this routine adapts if the user only has $availableMinutes minutes available.
            Routine: $routineName
            Energy Level: ${energyLevel.name}
            Activities:
            $listSummary
            Rules:
            - Show which activities remain, become shorter, or are postponed, strictly grounded in the list above.
            - Sum of simulatedActivities.durationMinutes MUST be <= $availableMinutes, and totalMinutesUsed must equal that sum.
            - Use non-overlapping 24-hour HH:mm times where Duration(startTime, endTime) equals durationMinutes.
        """.trimIndent()
    }

    fun buildSmartSwapPrompt(
        activity: RoutineActivityEntity,
        energyLevel: EnergyLevel,
        availableMinutes: Int
    ): String = """
        Suggest 3 practical alternative activities that serve the same core purpose as:
        Activity: ${activity.title} (${activity.category}, ${activity.durationMinutes}m, priority=${activity.priority})
        Description: ${activity.description}
        User Energy: ${energyLevel.name}
        Available Time: $availableMinutes minutes
        Rules:
        - originalTitle must be "${activity.title}".
        - Each suggestion's durationMinutes must be between 5 and $availableMinutes minutes.
        - Provide distinct titles, valid category (STUDY, WORK, FITNESS, PERSONAL, HOUSEHOLD, RELAXATION), clear instructions, and practical reason.
    """.trimIndent()

    fun buildRoutineDnaPrompt(
        summaryStats: String
    ): String = """
        Based STRICTLY on these locally recorded user statistics (do not invent any numbers or facts not shown below), provide a concise headline and 3 supportive, practical routine recommendations in JSON:
        $summaryStats
    """.trimIndent()

    fun buildContextualAdjustmentPrompt(
        routineName: String,
        situationDescription: String,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        currentTime: String,
        activities: List<RoutineActivityEntity>
    ): String {
        val listSummary = activities.joinToString("\n") {
            "- ${it.title} [${it.category}, ${it.priority}, ${it.durationMinutes}m, ${it.startTime}-${it.endTime}, status=${it.status}, fixed=${it.isFixedCommitment}]"
        }
        return """
            Reorganize the user's remaining schedule around what changed in strict JSON matching the schema.
            Routine: $routineName
            User Situation: $situationDescription
            Remaining Available Time: $remainingMinutes minutes (starting from $currentTime without crossing midnight)
            Energy Level: ${energyLevel.name}
            Existing Tasks & Schedule:
            $listSummary
            Rules:
            - Prioritize urgent/HIGH priority tasks and fixed commitments from the list above.
            - Sum of adjustedActivities.durationMinutes must be <= $remainingMinutes, and totalDurationMinutes must equal that sum.
            - Use non-overlapping 24-hour HH:mm times where Duration(startTime, endTime) equals durationMinutes.
            - List tasksToCompleteFirst, postponed items, and a clear, supportive explanation referencing the user's situation.
        """.trimIndent()
    }

    fun buildPriorityRescuePrompt(
        availableMinutes: Int,
        customTasksText: String,
        activities: List<RoutineActivityEntity>
    ): String {
        val listSummary = activities.joinToString("\n") {
            "- activityId=${it.id}, title=${it.title} [${it.category}, ${it.priority}, ${it.durationMinutes}m, ${it.startTime}-${it.endTime}, fixed=${it.isFixedCommitment}]"
        }.ifBlank { "(none)" }
        return """
            Pick ONLY 1 or 2 high-impact actions that realistically fit inside $availableMinutes minutes.
            Existing App Tasks:
            $listSummary
            Additional User Tasks: ${customTasksText.ifBlank { "(none)" }}
            STRICT GROUNDING RULES:
            - Select ONLY from the Existing App Tasks or Additional User Tasks listed above; do NOT invent unrelated tasks.
            - If picking an Existing App Task, set activityId to its exact numeric ID shown above; if picking from Additional User Tasks, set activityId to null.
            - Sum of selectedTasks.durationMinutes MUST be <= $availableMinutes (and each task >= 1 minute).
            - Explain whyItMatters, realistic timeAllocation (e.g. "20 min focused block"), and actionable first-step instructions.
        """.trimIndent()
    }

    fun buildWhatToDoPrompt(
        freeMinutes: Int,
        preference: String,
        previousTitles: List<String>
    ): String = """
        Generate 2 to 3 distinct, realistic activity ideas for $freeMinutes free minutes.
        Preference: $preference
        Avoid repeating these titles: ${previousTitles.joinToString().ifBlank { "none" }}
        Rules:
        - Each suggestion durationMinutes must be between 1 and $freeMinutes minutes.
        - Category must be one of STUDY, WORK, FITNESS, PERSONAL, HOUSEHOLD, RELAXATION.
        - Include a clear explanation and gentle concrete firstStep for each.
    """.trimIndent()

    fun buildBreakActivityPrompt(
        category: String,
        previousTitles: List<String>
    ): String = """
        Generate 1 short, refreshing, safe break activity for category '$category'.
        Avoid repeating: ${previousTitles.joinToString().ifBlank { "none" }}
        Keep durationLabel brief (e.g. "3 min", "5 min") and include 2 to 4 clear action steps in instructions.
    """.trimIndent()

    fun buildSketchPrompt(previousPrompts: List<String>): String = """
        Generate 1 creative, calming, approachable drawing prompt for a quick 3-minute sketch break.
        Avoid repeating: ${previousPrompts.joinToString().ifBlank { "none" }}
        Include an encouraging beginner-friendly drawing tip.
    """.trimIndent()

    fun buildDiscoverPrompt(previousTitles: List<String>): String = """
        Generate 1 intriguing, accurate short 'Discover' mini-read (verified science, nature, psychology, or history concept).
        Do not invent dubious trivia. Include a catchy title, interestingFact, clear concise explanation, and an optional reflective followUpQuestion.
        Avoid repeating: ${previousTitles.joinToString().ifBlank { "none" }}
    """.trimIndent()

    fun buildDarePrompt(previousTitles: List<String>): String = """
        Generate 1 safe, zero-cost, indoors-friendly fun 'Dare' micro-challenge a person can do in 1 to 5 minutes right now.
        Include title, short clear instructions, estimatedMinutes (1 to 10), and difficultyLevel ("Easy", "Medium", or "Stretch").
        Avoid repeating: ${previousTitles.joinToString().ifBlank { "none" }}
    """.trimIndent()
}
