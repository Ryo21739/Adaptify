package com.example.ai

import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import java.time.Duration
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.min

/**
 * Sample / Demo Mode implementation of [AiRepository] used when Firebase AI Logic is not enabled.
 * Uses the exact same structured JSON serialization ([AiResponseParser]) and schedule validation
 * ([AiResponseValidator]) pipeline that live Gemini responses pass through, and marks every result
 * with [AiExecutionResult.isDemoMode] = true so the UI clearly informs the user.
 */
class SampleAiRepository(
    private val parser: AiResponseParser = AiResponseParser(),
    private val validator: AiResponseValidator = AiResponseValidator()
) : AiRepository {

    override val isLiveGeminiEnabled: Boolean = false

    companion object {
        const val DEMO_NOTICE =
            "Demo Mode — Live Gemini AI requires Firebase AI Logic. Showing realistic adaptive sample output."
    }

    override suspend fun generateRoutine(
        request: RoutineGenerationRequest
    ): Result<AiExecutionResult<GeneratedRoutineResponse>> = withTimeout(30_000L) {
        runCatching {
            // Keep prompt construction exercised for consistency with live Gemini workflow
            AiPromptBuilder.buildRoutineGenerationPrompt(
                routineName = request.routineName,
                goals = request.goals,
                startTime = request.startTime,
                endTime = request.endTime,
                preferredActivities = request.preferredActivities,
                commitments = request.commitments,
                preferredCategories = request.categories,
                preferredDays = request.preferredDays,
                energyLevel = request.energyLevel,
                targetDurationMinutes = request.targetDurationMinutes
            )
            delay(550)

            val start = parseTimeOrDefault(request.startTime, LocalTime.of(18, 0))
            val requestedTarget = request.targetDurationMinutes.coerceAtLeast(10)
            val parsedEnd = parseTimeOrDefault(request.endTime, start.plusMinutes(requestedTarget.toLong()))
            val rawWindowMinutes = Duration.between(start, parsedEnd).toMinutes().toInt()
            val effectiveEnd = if (rawWindowMinutes >= 10) {
                parsedEnd
            } else {
                val maxEnd = LocalTime.of(23, 59)
                val cand = start.plusMinutes(requestedTarget.toLong())
                if (cand.isAfter(start)) cand else maxEnd
            }
            val windowMinutes = max(10, Duration.between(start, effectiveEnd).toMinutes().toInt())
            val availableBudget = min(requestedTarget, windowMinutes)

            val categories = request.categories.ifEmpty {
                listOf(ActivityCategory.STUDY, ActivityCategory.FITNESS, ActivityCategory.RELAXATION)
            }
            val userHints = request.preferredActivities
                .split(",", "\n")
                .map { it.trim() }
                .filter { it.isNotBlank() }

            val rawItems = buildGeneratedCandidates(request, categories, userHints, availableBudget)
            val scheduled = scheduleSequentially(rawItems, start, effectiveEnd, availableBudget)

            val responseObj = GeneratedRoutineResponse(
                routineName = request.routineName.ifBlank { "Adaptify Balanced Flow" },
                totalDurationMinutes = scheduled.sumOf { it.durationMinutes },
                summary = "Realistic ${request.energyLevel.label.lowercase()}-energy plan fitting ${scheduled.sumOf { it.durationMinutes }}m inside your $start–$effectiveEnd window.",
                activities = scheduled
            )

            // Round-trip through Moshi JSON + strict Validator
            val json = parser.toJson(responseObj, GeneratedRoutineResponse::class.java)
            val parsed = parser.parseGeneratedRoutine(json).getOrThrow()
            when (val validation = validator.validateRoutine(parsed.activities, availableBudget, formatTime(start), formatTime(effectiveEnd))) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun adjustRoutine(
        routineName: String,
        reason: AdjustmentReason,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        startTime: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<AdjustedRoutineResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildAdjustmentPrompt(
                routineName = routineName,
                reason = reason,
                remainingMinutes = remainingMinutes,
                energyLevel = energyLevel,
                currentTime = startTime,
                activities = activities
            )
            delay(500)

            val budget = remainingMinutes.coerceAtLeast(10)
            val rawStart = parseTimeOrDefault(startTime, LocalTime.of(19, 0))
            val latestSafeStart = LocalTime.of(23, 55).minusMinutes(budget.toLong().coerceAtMost(720))
            val cursorStart = if (rawStart.isAfter(latestSafeStart)) latestSafeStart else rawStart
            val incomplete = activities.filter { !CompletionStatus.fromString(it.status).isDone }
                .sortedWith(
                    compareByDescending<RoutineActivityEntity> { it.isFixedCommitment }
                        .thenByDescending { ActivityPriority.fromString(it.priority).weight }
                        .thenBy { it.sortOrder }
                )

            val preserved = mutableListOf<String>()
            val shortened = mutableListOf<AdjustedActivityChangeDto>()
            val moved = mutableListOf<AdjustedActivityChangeDto>()
            val replaced = mutableListOf<AdjustedActivityChangeDto>()
            val postponed = mutableListOf<String>()
            val chosen = mutableListOf<AiActivityDto>()

            var remainingBudget = budget
            var cursor = cursorStart

            // Account for already completed items in summary
            activities.filter { CompletionStatus.fromString(it.status).isDone }.forEach {
                preserved.add("${it.title} (Already done)")
            }

            for (item in incomplete) {
                if (remainingBudget < 5) {
                    postponed.add(item.title)
                    continue
                }

                val energyFactor = when (energyLevel) {
                    EnergyLevel.VERY_LOW -> 0.45
                    EnergyLevel.LOW -> 0.65
                    EnergyLevel.MODERATE -> 0.85
                    EnergyLevel.HIGH -> 1.0
                }

                val desiredDuration = if (item.isFixedCommitment) {
                    item.durationMinutes
                } else {
                    max(5, (item.durationMinutes * energyFactor).toInt())
                }

                val lowEnergyFitnessSwap = (energyLevel == EnergyLevel.VERY_LOW || energyLevel == EnergyLevel.LOW || reason == AdjustmentReason.FEELING_TIRED) &&
                    ActivityCategory.fromString(item.category) == ActivityCategory.FITNESS &&
                    item.durationMinutes >= 20

                if (lowEnergyFitnessSwap && remainingBudget >= 8) {
                    val swapDur = min(10, remainingBudget)
                    val end = cursor.plusMinutes(swapDur.toLong())
                    chosen.add(
                        AiActivityDto(
                            title = "Gentle Mobility & Breathing",
                            description = "Low-impact alternative to ${item.title} matching your current energy.",
                            category = ActivityCategory.FITNESS.name,
                            durationMinutes = swapDur,
                            priority = item.priority,
                            startTime = formatTime(cursor),
                            endTime = formatTime(end),
                            instructions = "Slow shoulder rolls, neck release, and 5 calm breaths."
                        )
                    )
                    replaced.add(
                        AdjustedActivityChangeDto(
                            title = item.title,
                            changeType = "REPLACED",
                            detail = "Swapped for Gentle Mobility (${swapDur}m) to match ${energyLevel.label} energy."
                        )
                    )
                    remainingBudget -= swapDur
                    cursor = end.plusMinutes(if (remainingBudget >= 10) 5 else 0)
                    continue
                }

                if (desiredDuration <= remainingBudget) {
                    val end = cursor.plusMinutes(desiredDuration.toLong())
                    val startStr = formatTime(cursor)
                    chosen.add(
                        AiActivityDto(
                            title = item.title,
                            description = item.description,
                            category = item.category,
                            durationMinutes = desiredDuration,
                            priority = item.priority,
                            startTime = startStr,
                            endTime = formatTime(end),
                            instructions = item.instructions,
                            isFixedCommitment = item.isFixedCommitment
                        )
                    )
                    when {
                        desiredDuration < item.durationMinutes -> shortened.add(
                            AdjustedActivityChangeDto(
                                title = item.title,
                                changeType = "SHORTENED",
                                detail = "Adapted from ${item.durationMinutes}m to ${desiredDuration}m."
                            )
                        )
                        startStr != item.startTime -> moved.add(
                            AdjustedActivityChangeDto(
                                title = item.title,
                                changeType = "MOVED",
                                detail = "Shifted from ${item.startTime} to $startStr."
                            )
                        )
                        else -> preserved.add(item.title)
                    }
                    remainingBudget -= desiredDuration
                    cursor = end.plusMinutes(if (remainingBudget >= 10) 5 else 0)
                } else if (ActivityPriority.fromString(item.priority) != ActivityPriority.LOW && remainingBudget >= 10) {
                    val compressed = remainingBudget.coerceAtMost(max(10, item.durationMinutes / 2))
                    val end = cursor.plusMinutes(compressed.toLong())
                    chosen.add(
                        AiActivityDto(
                            title = item.title,
                            description = "Compact essential slice of ${item.title}.",
                            category = item.category,
                            durationMinutes = compressed,
                            priority = item.priority,
                            startTime = formatTime(cursor),
                            endTime = formatTime(end),
                            instructions = "Focus solely on the most important step for ${compressed}m.",
                            isFixedCommitment = item.isFixedCommitment
                        )
                    )
                    shortened.add(
                        AdjustedActivityChangeDto(
                            title = item.title,
                            changeType = "SHORTENED",
                            detail = "Compressed from ${item.durationMinutes}m to ${compressed}m to fit your window."
                        )
                    )
                    remainingBudget -= compressed
                    cursor = end
                } else {
                    postponed.add(item.title)
                }
            }

            if (chosen.isEmpty()) {
                val quickDur = min(10, budget)
                val end = cursorStart.plusMinutes(quickDur.toLong())
                chosen.add(
                    AiActivityDto(
                        title = "5-Min Mindful Reset",
                        description = "A calm check-in so today ends with clarity rather than stress.",
                        category = ActivityCategory.RELAXATION.name,
                        durationMinutes = quickDur,
                        priority = ActivityPriority.HIGH.name,
                        startTime = formatTime(cursorStart),
                        endTime = formatTime(end),
                        instructions = "Write down one small priority for tomorrow and rest."
                    )
                )
            }

            val totalUsed = chosen.sumOf { it.durationMinutes }
            val response = AdjustedRoutineResponse(
                summary = "Adapted $routineName for ${reason.label.lowercase()} — fitting $totalUsed of ${budget}m while protecting your top priorities.",
                totalDurationMinutes = totalUsed,
                preserved = preserved,
                shortened = shortened,
                moved = moved,
                replaced = replaced,
                postponed = postponed,
                adjustedActivities = chosen
            )

            val json = parser.toJson(response, AdjustedRoutineResponse::class.java)
            val parsed = parser.parseAdjustedRoutine(json).getOrThrow()
            when (val validation = validator.validateRoutine(parsed.adjustedActivities, budget)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun generateMinimumEffort(
        routineName: String,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<MinimumRoutineResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildMinimumEffortPrompt(routineName, energyLevel, activities)
            delay(450)

            val source = activities.sortedBy { it.sortOrder }.take(4)
            var cursor = parseTimeOrDefault(source.firstOrNull()?.startTime ?: "18:00", LocalTime.of(18, 0))
            val minItems = source.map { item ->
                val minDur = when {
                    item.durationMinutes >= 45 -> 15
                    item.durationMinutes >= 25 -> 10
                    else -> 5
                }
                val end = cursor.plusMinutes(minDur.toLong())
                val dto = AiActivityDto(
                    title = shrinkTitle(item.title, minDur),
                    description = "Smallest realistic version of ${item.title} — keeps your habit alive gently.",
                    category = item.category,
                    durationMinutes = minDur,
                    priority = item.priority,
                    startTime = formatTime(cursor),
                    endTime = formatTime(end),
                    instructions = "Just do ${minDur}m at an easy pace. Stopping after ${minDur}m counts as a complete win."
                )
                cursor = end.plusMinutes(5)
                dto
            }.ifEmpty {
                listOf(
                    AiActivityDto(
                        title = "5-Min Gentle Reset",
                        description = "A tiny, kind step forward for low-energy days.",
                        category = ActivityCategory.PERSONAL.name,
                        durationMinutes = 5,
                        priority = ActivityPriority.HIGH.name,
                        startTime = "18:00",
                        endTime = "18:05",
                        instructions = "Drink a glass of water and pick one small win."
                    )
                )
            }

            val response = MinimumRoutineResponse(
                summary = "Tiny, sustainable steps for $routineName (${minItems.sumOf { it.durationMinutes }}m total).",
                encouragement = "Showing up for 5–15 minutes on a low-energy day keeps your momentum alive. Minimum effort still counts as real progress.",
                totalDurationMinutes = minItems.sumOf { it.durationMinutes },
                activities = minItems
            )
            val json = parser.toJson(response, MinimumRoutineResponse::class.java)
            val parsed = parser.parseMinimumRoutine(json).getOrThrow()
            when (val validation = validator.validateRoutine(parsed.activities, null)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun simulateWhatIf(
        routineName: String,
        availableMinutes: Int,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<SimulatedRoutineResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildWhatIfSimulatorPrompt(routineName, availableMinutes, energyLevel, activities)
            delay(400)

            val adjusted = adjustRoutine(
                routineName = routineName,
                reason = AdjustmentReason.LESS_TIME,
                remainingMinutes = availableMinutes,
                energyLevel = energyLevel,
                startTime = activities.firstOrNull()?.startTime ?: "18:00",
                activities = activities
            ).getOrThrow().data

            val sim = SimulatedRoutineResponse(
                availableMinutes = availableMinutes,
                totalMinutesUsed = adjusted.totalDurationMinutes,
                summary = "If you have ${availableMinutes}m, Adaptify uses ${adjusted.totalDurationMinutes}m on your top priorities without overlapping.",
                remainingActivities = adjusted.preserved,
                shortenedActivities = adjusted.shortened + adjusted.replaced,
                postponedActivities = adjusted.postponed,
                simulatedActivities = adjusted.adjustedActivities
            )
            AiExecutionResult(sim, isDemoMode = true, notice = DEMO_NOTICE)
        }
    }

    override suspend fun suggestSmartSwaps(
        activity: RoutineActivityEntity,
        energyLevel: EnergyLevel,
        availableMinutes: Int
    ): Result<AiExecutionResult<SmartSwapResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildSmartSwapPrompt(activity, energyLevel, availableMinutes)
            delay(350)

            val cat = ActivityCategory.fromString(activity.category)
            val quickDur = min(availableMinutes.coerceAtLeast(5), max(5, activity.durationMinutes / 2))
            val microDur = min(availableMinutes.coerceAtLeast(5), 10)

            val suggestions = when (cat) {
                ActivityCategory.FITNESS -> listOf(
                    SwapSuggestionDto(
                        title = "10-Min Guided Mobility & Stretch",
                        description = "Gentle indoor movement to release stiffness without draining energy.",
                        category = ActivityCategory.FITNESS.name,
                        durationMinutes = microDur,
                        instructions = "Neck rolls, cat-cow stretches, and deep hip openers.",
                        reason = "Preserves your daily movement habit indoors at a lower intensity."
                    ),
                    SwapSuggestionDto(
                        title = "5-Min Desk Posture Reset",
                        description = "Quick standing circuit right next to your workspace.",
                        category = ActivityCategory.FITNESS.name,
                        durationMinutes = 5,
                        instructions = "10 bodyweight squats, 10 wall pushups, and shoulder stretches.",
                        reason = "Requires zero equipment or travel time while keeping consistency."
                    ),
                    SwapSuggestionDto(
                        title = "Brisk Hallway or Porch Walk",
                        description = "Steady light cardio to refresh your focus.",
                        category = ActivityCategory.FITNESS.name,
                        durationMinutes = quickDur,
                        instructions = "Walk comfortably while listening to calming audio.",
                        reason = "Matches the energizing benefit of a full workout in half the time."
                    )
                )
                ActivityCategory.STUDY -> listOf(
                    SwapSuggestionDto(
                        title = "Home Key-Concept Flash Review",
                        description = "Review only your top summary notes or flashcards.",
                        category = ActivityCategory.STUDY.name,
                        durationMinutes = quickDur,
                        instructions = "Summarize 3 main takeaways aloud or on one sticky note.",
                        reason = "Maintains study recall without needing a quiet library or full hour."
                    ),
                    SwapSuggestionDto(
                        title = "Single Practice Problem Sprint",
                        description = "Solve just 1–2 representative problems instead of a full set.",
                        category = ActivityCategory.STUDY.name,
                        durationMinutes = microDur,
                        instructions = "Pick the clearest example problem and walk through every step.",
                        reason = "Builds active mastery in a fraction of the planned block."
                    ),
                    SwapSuggestionDto(
                        title = "Audio / Outline Skim Session",
                        description = "Listen to a recorded lecture or read chapter headings only.",
                        category = ActivityCategory.STUDY.name,
                        durationMinutes = microDur,
                        instructions = "Note 2 questions to revisit tomorrow.",
                        reason = "Ideal for low-energy evenings while keeping study continuity."
                    )
                )
                ActivityCategory.WORK -> listOf(
                    SwapSuggestionDto(
                        title = "15-Min Priority Triage & Outline",
                        description = "Draft bullet points for your main deliverable.",
                        category = ActivityCategory.WORK.name,
                        durationMinutes = quickDur,
                        instructions = "Write the skeleton structure so tomorrow's start is effortless.",
                        reason = "Moves your highest-impact project forward without full deep-work fatigue."
                    ),
                    SwapSuggestionDto(
                        title = "Inbox Zero Top-3 Replies",
                        description = "Handle only urgent blockers in 10 minutes.",
                        category = ActivityCategory.WORK.name,
                        durationMinutes = microDur,
                        instructions = "Reply to 3 critical messages and pause.",
                        reason = "Clears mental clutter quickly when time is tight."
                    ),
                    SwapSuggestionDto(
                        title = "Tomorrow's Launch Pad Setup",
                        description = "Open files and write your exact first step for tomorrow.",
                        category = ActivityCategory.WORK.name,
                        durationMinutes = 5,
                        instructions = "Write one sentence: 'Next, I will...'",
                        reason = "Reduces friction for your next work session."
                    )
                )
                else -> listOf(
                    SwapSuggestionDto(
                        title = "10-Min Essential Reset",
                        description = "Focus only on the highest-visibility part of ${activity.title}.",
                        category = cat.name,
                        durationMinutes = microDur,
                        instructions = "Set a gentle 10-minute timer and stop when it chimes.",
                        reason = "Delivers 80% of the peace of mind in a compact window."
                    ),
                    SwapSuggestionDto(
                        title = "5-Min Mindful Breathing",
                        description = "Calm nervous-system reset you can do anywhere.",
                        category = ActivityCategory.RELAXATION.name,
                        durationMinutes = 5,
                        instructions = "Inhale 4s, hold 4s, exhale 6s for 8 cycles.",
                        reason = "Supports emotional balance when plans shift unexpectedly."
                    ),
                    SwapSuggestionDto(
                        title = "3-Page Light Wind-Down",
                        description = "Short, screen-free pause to close the day.",
                        category = ActivityCategory.PERSONAL.name,
                        durationMinutes = quickDur,
                        instructions = "Read 3 pages or jot down one gratitude note.",
                        reason = "Replaces longer personal routines with an achievable win."
                    )
                )
            }

            val response = SmartSwapResponse(originalTitle = activity.title, suggestions = suggestions)
            val json = parser.toJson(response, SmartSwapResponse::class.java)
            val parsed = parser.parseSmartSwap(json).getOrThrow()
            when (val validation = validator.validateSmartSwap(parsed, availableMinutes.coerceAtLeast(5))) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun generateRoutineDnaAdvice(
        localStatsSummary: String
    ): Result<AiExecutionResult<RoutineDnaAdviceResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildRoutineDnaPrompt(localStatsSummary)
            delay(300)
            val response = RoutineDnaAdviceResponse(
                headline = "Adaptive Pattern Summary",
                recommendations = listOf(
                    "Schedule demanding tasks during your highest-completion time slot shown in Routine DNA.",
                    "Keep a 10–15 minute Shorter or Minimum backup ready on days with low energy.",
                    "Use 5-minute transition buffers between consecutive study or work sessions."
                )
            )
            when (val validation = validator.validateRoutineDnaAdvice(response)) {
                is ValidationResult.Valid -> AiExecutionResult(response, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun adjustDayWithContext(
        routineName: String,
        situationDescription: String,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        startTime: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<AdjustedRoutineResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildContextualAdjustmentPrompt(
                routineName = routineName,
                situationDescription = situationDescription,
                remainingMinutes = remainingMinutes,
                energyLevel = energyLevel,
                currentTime = startTime,
                activities = activities
            )
            delay(450)

            val budget = remainingMinutes.coerceIn(10, 360)
            val rawStart = parseTimeOrDefault(startTime, LocalTime.of(16, 0))
            val latestSafeStart = LocalTime.of(23, 55).minusMinutes((budget + 30).toLong().coerceAtMost(720))
            val safeStart = if (rawStart.isAfter(latestSafeStart)) latestSafeStart else rawStart

            val lowerText = situationDescription.lowercase()
            val inferredReason = when {
                lowerText.contains("tired") || lowerText.contains("exhaust") || lowerText.contains("low energy") ->
                    AdjustmentReason.FEELING_TIRED
                lowerText.contains("late") || lowerText.contains("delay") ->
                    AdjustmentReason.RUNNING_LATE
                lowerText.contains("family") || lowerText.contains("unexpected") || lowerText.contains("errand") ->
                    AdjustmentReason.UNEXPECTED_TASK
                lowerText.contains("light") || lowerText.contains("easy") || lowerText.contains("gentle") ->
                    AdjustmentReason.LIGHTER_ROUTINE
                else -> AdjustmentReason.LESS_TIME
            }

            val base = adjustRoutine(
                routineName = routineName,
                reason = inferredReason,
                remainingMinutes = budget,
                energyLevel = energyLevel,
                startTime = formatTime(safeStart),
                activities = activities
            ).getOrThrow().data

            val firstTasks = base.adjustedActivities.take(2).map { "${it.title} (${it.durationMinutes}m)" }
            val situationSnippet = situationDescription.trim().takeIf { it.isNotBlank() } ?: inferredReason.label
            val rationale = buildString {
                append("Because of \"$situationSnippet\", Adaptify prioritized your urgent/high-impact commitments inside $budget minutes with non-overlapping blocks. ")
                if (base.postponed.isNotEmpty()) {
                    append("${base.postponed.size} lower-priority item(s) were moved aside to protect focus and avoid rushing.")
                } else {
                    append("All key tasks fit cleanly with breathing room.")
                }
            }

            val enriched = base.copy(
                summary = "Reshaped $routineName around your update — ${base.totalDurationMinutes}m planned across ${base.adjustedActivities.size} focused block(s).",
                tasksToCompleteFirst = firstTasks,
                explanation = rationale
            )

            val json = parser.toJson(enriched, AdjustedRoutineResponse::class.java)
            val parsed = parser.parseAdjustedRoutine(json).getOrThrow()
            when (val validation = validator.validateRoutine(parsed.adjustedActivities, budget)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun generatePriorityRescue(
        availableMinutes: Int,
        customTasksText: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<PriorityRescueResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildPriorityRescuePrompt(availableMinutes, customTasksText, activities)
            delay(380)

            val budget = availableMinutes.coerceIn(5, 360)
            val pending = activities
                .filter { !CompletionStatus.fromString(it.status).isDone && CompletionStatus.fromString(it.status) != CompletionStatus.SKIPPED }
                .sortedWith(
                    compareByDescending<RoutineActivityEntity> { it.isFixedCommitment }
                        .thenByDescending { ActivityPriority.fromString(it.priority).weight }
                        .thenBy { it.sortOrder }
                )
            val parsedUserTasks = customTasksText
                .split(",", "\n", ";")
                .map { it.trim() }
                .filter { it.isNotBlank() }

            if (pending.isEmpty() && parsedUserTasks.isEmpty()) {
                error("Add at least one pending routine task or enter urgent tasks to prioritize.")
            }

            val chosen = mutableListOf<PriorityRescueItemDto>()
            var remaining = budget

            if (pending.isNotEmpty() && parsedUserTasks.isNotEmpty()) {
                val topPending = pending.first()
                val allocPending = if (budget >= 20) {
                    min(topPending.durationMinutes.coerceAtLeast(5), max(10, (budget * 2) / 3))
                } else {
                    min(topPending.durationMinutes.coerceAtLeast(5), budget)
                }
                chosen.add(
                    PriorityRescueItemDto(
                        activityId = topPending.id,
                        title = topPending.title,
                        durationMinutes = allocPending,
                        whyItMatters = if (topPending.isFixedCommitment) {
                            "Fixed commitment in your routine — protecting this first keeps your day grounded."
                        } else {
                            "Highest priority task on your list; advancing it now removes pressure."
                        },
                        timeAllocation = "$allocPending min focused block",
                        instructions = topPending.instructions.ifBlank { topPending.description.ifBlank { "Focus on the single clearest next milestone." } },
                        category = topPending.category,
                        priority = topPending.priority
                    )
                )
                remaining -= allocPending

                if (remaining >= 5) {
                    val customTitle = parsedUserTasks.first()
                    chosen.add(
                        PriorityRescueItemDto(
                            activityId = null,
                            title = customTitle,
                            durationMinutes = remaining,
                            whyItMatters = "Urgent item you entered right now — tackling this slice clears immediate stress.",
                            timeAllocation = "$remaining min dedicated focus",
                            instructions = "Eliminate distractions, set a gentle timer for $remaining minutes, and finish one key step.",
                            category = ActivityCategory.WORK.name,
                            priority = ActivityPriority.HIGH.name
                        )
                    )
                }
            } else if (pending.isNotEmpty()) {
                for (item in pending) {
                    if (chosen.size >= 2 || remaining < 5) break
                    val alloc = min(item.durationMinutes.coerceAtLeast(5), remaining)
                    val trimmedAlloc = if (chosen.isEmpty() && pending.size > 1 && budget >= 20 && alloc > (budget * 2) / 3) {
                        max(10, (budget * 2) / 3)
                    } else {
                        alloc
                    }
                    chosen.add(
                        PriorityRescueItemDto(
                            activityId = item.id,
                            title = item.title,
                            durationMinutes = trimmedAlloc,
                            whyItMatters = when {
                                item.isFixedCommitment -> "Fixed commitment in your routine — protecting this first keeps your day grounded."
                                ActivityPriority.fromString(item.priority) == ActivityPriority.HIGH ->
                                    "Highest priority task on your list; advancing it now removes the biggest source of stress."
                                else -> "Strong realistic win that fits cleanly inside your remaining window."
                            },
                            timeAllocation = "$trimmedAlloc min focused block",
                            instructions = item.instructions.ifBlank { item.description.ifBlank { "Focus on the single clearest next milestone." } },
                            category = item.category,
                            priority = item.priority
                        )
                    )
                    remaining -= trimmedAlloc
                }
            } else {
                parsedUserTasks.take(2).forEachIndexed { idx, taskTitle ->
                    if (remaining >= 5) {
                        val alloc = if (idx == 0 && parsedUserTasks.size > 1 && remaining >= 20) {
                            max(10, (remaining * 2) / 3)
                        } else {
                            remaining
                        }
                        chosen.add(
                            PriorityRescueItemDto(
                                activityId = null,
                                title = taskTitle,
                                durationMinutes = alloc,
                                whyItMatters = if (idx == 0) {
                                    "Your primary stated goal right now — finishing a concrete slice builds immediate relief."
                                } else {
                                    "Meaningful secondary step that closes the loop within your free minutes."
                                },
                                timeAllocation = "$alloc min dedicated focus",
                                instructions = "Eliminate distractions, set a gentle timer for $alloc minutes, and focus on progress over perfection.",
                                category = ActivityCategory.WORK.name,
                                priority = if (idx == 0) ActivityPriority.HIGH.name else ActivityPriority.MEDIUM.name
                            )
                        )
                        remaining -= alloc
                    }
                }
            }

            val totalAllocated = chosen.sumOf { it.durationMinutes }
            val response = PriorityRescueResponse(
                availableMinutes = budget,
                headline = if (chosen.size == 1) "Focus on this single high-impact win" else "Your top ${chosen.size} priorities right now",
                selectedTasks = chosen,
                summary = "Allocated $totalAllocated of $budget available minutes so you finish meaningfully without rushing."
            )
            val json = parser.toJson(response, PriorityRescueResponse::class.java)
            val parsed = parser.parsePriorityRescue(json).getOrThrow()
            val validIds = pending.map { it.id }.toSet()
            when (val validation = validator.validatePriorityRescue(parsed, budget, validIds)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun suggestWhatToDo(
        freeMinutes: Int,
        preference: String,
        previousTitles: List<String>
    ): Result<AiExecutionResult<WhatToDoResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildWhatToDoPrompt(freeMinutes, preference, previousTitles)
            delay(360)

            val budget = freeMinutes.coerceIn(5, 240)
            val pool = when (preference) {
                "Productive" -> listOf(
                    WhatToDoSuggestionDto("Clear Top 5 Emails or Messages", min(15, budget), "WORK", "Eliminates small open loops hanging over your head.", "Open your inbox and handle only the 5 quickest replies."),
                    WhatToDoSuggestionDto("5-Minute Workspace & Bag Reset", min(10, budget), "HOUSEHOLD", "A clutter-free surface lowers friction for your next focus session.", "Put stray items away and wipe down your desk."),
                    WhatToDoSuggestionDto("Tomorrow's Top-2 Launch List", min(10, budget), "PERSONAL", "Knowing your exact morning first step removes tomorrow's decision fatigue.", "Write two concrete tasks on a note."),
                    WhatToDoSuggestionDto("Organize Digital Downloads Folder", min(20, budget), "WORK", "Quick digital tidying pays off all week.", "Move 10 recent files into neat folders or trash.")
                )
                "Relaxing" -> listOf(
                    WhatToDoSuggestionDto("Box Breathing & Shoulder Unwind", min(8, budget), "RELAXATION", "Down-regulates stress hormones in just a few minutes.", "Inhale 4s, hold 4s, exhale 4s, hold 4s for 6 rounds."),
                    WhatToDoSuggestionDto("Window Gaze & Hydration Pause", min(10, budget), "PERSONAL", "Gives eyes a screen break while rehydrating.", "Pour cold water and look out at the farthest horizon."),
                    WhatToDoSuggestionDto("Screen-Free Calm Tea or Stretch", min(15, budget), "RELAXATION", "Gentle sensory reset before your next commitment.", "Steep warm water or herbal tea without checking your phone."),
                    WhatToDoSuggestionDto("Lo-Fi Eyes-Closed Audio Rest", min(12, budget), "RELAXATION", "Non-sleep deep rest restores mental clarity quickly.", "Play soft ambient music and rest your eyes.")
                )
                "Learning Something New" -> listOf(
                    WhatToDoSuggestionDto("Read 1 Long-Form Concept Article", min(15, budget), "STUDY", "Focused curiosity builds knowledge faster than scrolling feeds.", "Pick one saved article or encyclopedia entry and read it through."),
                    WhatToDoSuggestionDto("10-Minute Language Flashcards", min(10, budget), "STUDY", "Short spaced repetition beats rare marathon cramming.", "Review 15 core vocabulary cards aloud."),
                    WhatToDoSuggestionDto("Learn 1 Keyboard Shortcut Workflow", min(10, budget), "WORK", "Saves hours across the year in daily computer use.", "Look up and practice 3 shortcuts in your favorite tool."),
                    WhatToDoSuggestionDto("Watch & Summarize a Micro-Lecture", min(20, budget), "STUDY", "Active recall turns passive watching into real retention.", "Watch a short educational clip and write 2 takeaways.")
                )
                "Creative" -> listOf(
                    WhatToDoSuggestionDto("5-Minute Blind Contour Doodle", min(8, budget), "PERSONAL", "Shuts off your inner critic and wakes up visual focus.", "Draw an object on your desk without looking down at the paper."),
                    WhatToDoSuggestionDto("3-Sentence Micro-Story Prompt", min(12, budget), "PERSONAL", "Flexes storytelling muscles with zero pressure.", "Write 3 sentences starting with 'The blue envelope arrived early.'"),
                    WhatToDoSuggestionDto("Reorganize a Mood or Playlist", min(15, budget), "RELAXATION", "Curating music refreshes your emotional backdrop for later tasks.", "Create a 5-song focus or wind-down playlist."),
                    WhatToDoSuggestionDto("Phone Photo Color Hunt", min(15, budget), "PERSONAL", "Sharpens observation in everyday surroundings.", "Take 3 minimalist photos featuring shades of blue.")
                )
                else -> listOf( // Surprise Me
                    WhatToDoSuggestionDto("Walk Around the Block Without Phone", min(15, budget), "FITNESS", "Movement + daylight resets attention better than any feed.", "Leave your phone in your pocket and notice 3 street details."),
                    WhatToDoSuggestionDto("Send a Genuine Appreciation Text", min(5, budget), "PERSONAL", "Quick social connection boosts mood for both people.", "Message someone a specific thank-you or memory."),
                    WhatToDoSuggestionDto("Mini Curiosity Rabbit Hole", min(15, budget), "STUDY", "Learn how something everyday works (like lighthouse lenses).", "Read one clean explainer and share one fact later."),
                    WhatToDoSuggestionDto("2-Song Posture & Mobility Reset", min(10, budget), "FITNESS", "Undoes hours of sitting in under two tracks.", "Roll shoulders, stretch calves, and open chest against a doorframe.")
                )
            }

            val fresh = pool.filterNot { it.title in previousTitles }
            val chosen = (if (fresh.size >= 3) fresh else pool).take(3).map {
                it.copy(durationMinutes = it.durationMinutes.coerceIn(5, budget))
            }

            val response = WhatToDoResponse(
                freeMinutes = budget,
                preference = preference,
                suggestions = chosen
            )
            val json = parser.toJson(response, WhatToDoResponse::class.java)
            val parsed = parser.parseWhatToDo(json).getOrThrow()
            when (val validation = validator.validateWhatToDo(parsed, budget)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun generateBreakActivity(
        category: String,
        previousTitles: List<String>
    ): Result<AiExecutionResult<BreakActivitySuggestionResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildBreakActivityPrompt(category, previousTitles)
            delay(280)

            val pool = when (category.lowercase()) {
                "music" -> listOf(
                    BreakActivitySuggestionResponse(
                        category = "Music",
                        title = "Deep Focus Acoustic & Lo-Fi Reset",
                        durationLabel = "6 min",
                        description = "Play two calm instrumental tracks while resting your eyes from screens.",
                        instructions = listOf(
                            "Queue an acoustic guitar, piano, or soft lo-fi playlist.",
                            "Step back from your desk or lean back with relaxed shoulders.",
                            "Listen closely to one instrument layer for two full songs."
                        ),
                        badgeLabel = "Music Break"
                    ),
                    BreakActivitySuggestionResponse(
                        category = "Music",
                        title = "1-Song Energy Boost Groove",
                        durationLabel = "4 min",
                        description = "Pick one upbeat track you love to shake off midday sluggishness.",
                        instructions = listOf(
                            "Choose your favorite upbeat track right now.",
                            "Stand up and move, tap, or stretch to the rhythm.",
                            "Drink a glass of water as the track finishes."
                        ),
                        badgeLabel = "Music Break"
                    ),
                    BreakActivitySuggestionResponse(
                        category = "Music",
                        title = "Ambient Rain & Breath Session",
                        durationLabel = "5 min",
                        description = "Layer gentle rain ambience with slow nasal breathing.",
                        instructions = listOf(
                            "Start a soft rain or ocean soundscape.",
                            "Close your eyes and count 10 slow, quiet exhales."
                        ),
                        badgeLabel = "Music Break"
                    )
                )
                "guided stretching" -> listOf(
                    BreakActivitySuggestionResponse(
                        category = "Guided Stretching",
                        title = "Upper Back & Neck Desk Release",
                        durationLabel = "5 min",
                        description = "Beginner-friendly stretches to undo laptop hunch and jaw tension.",
                        instructions = listOf(
                            "Slowly roll both shoulders backward 8 times.",
                            "Tilt right ear gently toward right shoulder and hold 20 seconds per side.",
                            "Interlace fingers behind your back and lift your chest for 3 deep breaths.",
                            "Stand and reach overhead side-to-side twice."
                        ),
                        badgeLabel = "Guided Stretch"
                    ),
                    BreakActivitySuggestionResponse(
                        category = "Guided Stretching",
                        title = "Hip & Spine Mobility Reset",
                        durationLabel = "6 min",
                        description = "Wake up tight hips and lower back from long sitting blocks.",
                        instructions = listOf(
                            "Stand tall and take 5 gentle forward folds with soft knees.",
                            "Step into a mild calf and hip flexor stretch for 30 seconds each leg.",
                            "Finish with 5 slow standing torso twists."
                        ),
                        badgeLabel = "Guided Stretch"
                    )
                )
                "silly challenges" -> listOf(
                    BreakActivitySuggestionResponse(
                        category = "Silly Challenges",
                        title = "The Non-Dominant Hand Artist",
                        durationLabel = "3 min",
                        description = "Sign your name and draw a tiny smiley face using your non-dominant hand.",
                        instructions = listOf(
                            "Grab any scrap paper or open Quick Sketch Pad.",
                            "Switch hands and write a quick note to your future self.",
                            "Notice how funny and refreshing breaking autopilot feels!"
                        ),
                        badgeLabel = "Silly Challenge"
                    ),
                    BreakActivitySuggestionResponse(
                        category = "Silly Challenges",
                        title = "Invisible Tightrope Walk",
                        durationLabel = "2 min",
                        description = "Walk 15 heel-to-toe steps across your room like you are balancing high above a canyon.",
                        instructions = listOf(
                            "Hold arms out wide for dramatic balance.",
                            "Walk heel-to-toe slowly without stepping off your line.",
                            "Celebrate with a silent fist pump at the end."
                        ),
                        badgeLabel = "Silly Challenge"
                    ),
                    BreakActivitySuggestionResponse(
                        category = "Silly Challenges",
                        title = "Narrate Like a Nature Documentary",
                        durationLabel = "2 min",
                        description = "Quietly narrate yourself making a cup of water in a hushed documentary voice.",
                        instructions = listOf(
                            "Begin with: 'Here we observe the focused human seeking hydration...'",
                            "Keep a straight face all the way until your first sip."
                        ),
                        badgeLabel = "Silly Challenge"
                    )
                )
                else -> listOf( // Curiosity Spark
                    BreakActivitySuggestionResponse(
                        category = "Curiosity Spark",
                        title = "Why Blue Light Calms Then Sharpens",
                        durationLabel = "2 min",
                        description = "Did you know? Humans have specialized retinal cells discovered in the late 1990s that detect sky-blue light purely to calibrate our body clock—even independently of visual sight.",
                        instructions = listOf(
                            "Bonus Brain Teaser: What disappears the moment you say its name? (Answer: Silence.)",
                            "Take 30 seconds by a window to let natural light refresh your alertness."
                        ),
                        badgeLabel = "Curiosity Spark"
                    ),
                    BreakActivitySuggestionResponse(
                        category = "Curiosity Spark",
                        title = "Octopuses Have Three Hearts",
                        durationLabel = "2 min",
                        description = "Two hearts pump blood purely to the gills, while a third circulates it to the body—and that main heart actually pauses while they swim, which is why they prefer crawling.",
                        instructions = listOf(
                            "Quick Puzzle: A clock strikes 6 in 5 seconds. How long does it take to strike 12? (11 seconds—there are 11 intervals between strikes!)"
                        ),
                        badgeLabel = "Curiosity Spark"
                    ),
                    BreakActivitySuggestionResponse(
                        category = "Curiosity Spark",
                        title = "The 20-Minute Memory Echo",
                        durationLabel = "2 min",
                        description = "Taking a 5-minute eyes-closed pause right after learning something helps your hippocampus replay and consolidate the new memory traces noticeably better than jumping straight to social feeds.",
                        instructions = listOf(
                            "Try closing your eyes for 60 seconds after your next study or work sprint."
                        ),
                        badgeLabel = "Curiosity Spark"
                    )
                )
            }

            val fresh = pool.filterNot { it.title in previousTitles }
            val chosen = (fresh.firstOrNull() ?: pool.first())
            val json = parser.toJson(chosen, BreakActivitySuggestionResponse::class.java)
            val parsed = parser.parseBreakActivity(json).getOrThrow()
            when (val validation = validator.validateBreakActivity(parsed)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun generateSketchPrompt(
        previousPrompts: List<String>
    ): Result<AiExecutionResult<SketchPromptResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildSketchPrompt(previousPrompts)
            delay(200)
            val pool = listOf(
                SketchPromptResponse("A cozy lighthouse perched on a calm midnight cliff", "Use Bold Marker for waves and Fine Pen for light beams."),
                SketchPromptResponse("A steaming teacup floating among tiny clouds", "Start with one simple oval for the rim and add swirling steam."),
                SketchPromptResponse("A minimalist mountain range reflected in a still lake", "Sketch the horizon line first, then mirror the peaks below."),
                SketchPromptResponse("A friendly paper boat sailing across gentle ripples", "Keep your lines loose—simple triangles make great sails."),
                SketchPromptResponse("A calm owl resting on a crescent moon", "Use big round eyes and soft layered feathers.")
            )
            val chosen = pool.firstOrNull { it.prompt !in previousPrompts } ?: pool.first()
            val json = parser.toJson(chosen, SketchPromptResponse::class.java)
            val parsed = parser.parseSketchPrompt(json).getOrThrow()
            when (val validation = validator.validateSketchPrompt(parsed)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun generateDiscoverItem(
        previousTitles: List<String>
    ): Result<AiExecutionResult<DiscoverItemResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildDiscoverPrompt(previousTitles)
            delay(280)
            val pool = listOf(
                DiscoverItemResponse(
                    title = "Trees Whisper Across Underground Fungi",
                    interestingFact = "Mature forest trees share carbon, water, and defense signals through microscopic fungal threads known as the 'Wood Wide Web'.",
                    explanation = "Mycorrhizal fungi wrap around tree roots in a mutual swap: trees trade sugars made from sunlight, while fungi gather scarce phosphorus and nitrogen from soil. When one tree is stressed by drought or insects, neighboring trees can send extra nutrients through the network.",
                    followUpQuestion = "If a neighborhood or team worked like a forest network, what small resource would you share more easily?"
                ),
                DiscoverItemResponse(
                    title = "Why Boredom Unlocks Better Ideas",
                    interestingFact = "Daydreaming isn't wasted brain power—it activates your brain's Default Mode Network, linking distant memories into fresh insights.",
                    explanation = "When you stare out a window or fold laundry without scrolling a screen, your prefrontal executive network steps back. That quiet gap allows scattered ideas from earlier in the day to collide and form unexpected solutions.",
                    followUpQuestion = "When did an answer suddenly pop into your head while doing something routine?"
                ),
                DiscoverItemResponse(
                    title = "The Physics Behind Deep Blue Seas",
                    interestingFact = "Ocean water isn't only blue because it reflects the sky—pure water molecules naturally absorb red and orange wavelengths of sunlight first.",
                    explanation = "Long red light waves lose energy within the top few meters of water, while shorter, higher-energy blue waves travel deeper and scatter back toward our eyes. The clearer the water, the deeper sapphire blue it looks.",
                    followUpQuestion = "What everyday color or light effect around you have you always wondered about?"
                )
            )
            val chosen = pool.firstOrNull { it.title !in previousTitles } ?: pool.first()
            val json = parser.toJson(chosen, DiscoverItemResponse::class.java)
            val parsed = parser.parseDiscoverItem(json).getOrThrow()
            when (val validation = validator.validateDiscoverItem(parsed)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    override suspend fun generateDareItem(
        previousTitles: List<String>
    ): Result<AiExecutionResult<DareItemResponse>> = withTimeout(30_000L) {
        runCatching {
            AiPromptBuilder.buildDarePrompt(previousTitles)
            delay(280)
            val pool = listOf(
                DareItemResponse(
                    title = "Two-Minute Alphabet Scavenger",
                    instructions = "Look around the room right now and spot 5 objects whose names start with A, B, C, D, and E without leaving your chair.",
                    estimatedMinutes = 2,
                    difficultyLevel = "Easy"
                ),
                DareItemResponse(
                    title = "Silent Standing Balance Test",
                    instructions = "Stand near a sturdy chair, lift one foot two inches off the floor, and balance calmly for 30 seconds per side while keeping shoulders relaxed.",
                    estimatedMinutes = 2,
                    difficultyLevel = "Easy"
                ),
                DareItemResponse(
                    title = "One-Page Speed Appreciation Note",
                    instructions = "Write down 3 surprisingly good things that happened this week—even tiny ones like a great cup of tea or a funny message.",
                    estimatedMinutes = 3,
                    difficultyLevel = "Medium"
                ),
                DareItemResponse(
                    title = "60-Second Desk Reset Sprint",
                    instructions = "Set a 60-second mental timer and straighten up as many loose papers, mugs, or cables within arm's reach as you can.",
                    estimatedMinutes = 1,
                    difficultyLevel = "Easy"
                )
            )
            val chosen = pool.firstOrNull { it.title !in previousTitles } ?: pool.first()
            val json = parser.toJson(chosen, DareItemResponse::class.java)
            val parsed = parser.parseDareItem(json).getOrThrow()
            when (val validation = validator.validateDareItem(parsed)) {
                is ValidationResult.Valid -> AiExecutionResult(parsed, isDemoMode = true, notice = DEMO_NOTICE)
                is ValidationResult.Invalid -> error(validation.errors.joinToString(" "))
            }
        }
    }

    private fun buildGeneratedCandidates(
        request: RoutineGenerationRequest,
        categories: List<ActivityCategory>,
        userHints: List<String>,
        budgetMinutes: Int
    ): List<AiActivityDto> {
        val list = mutableListOf<AiActivityDto>()
        val energyMultiplier = when (request.energyLevel) {
            EnergyLevel.VERY_LOW -> 0.55
            EnergyLevel.LOW -> 0.75
            EnergyLevel.MODERATE -> 1.0
            EnergyLevel.HIGH -> 1.15
        }

        if (request.commitments.isNotBlank()) {
            val dur = min(budgetMinutes, max(10, budgetMinutes / 4)).coerceAtLeast(10).coerceAtMost(30)
            list.add(
                AiActivityDto(
                    title = request.commitments.lineSequence().first().trim().take(42),
                    description = "Fixed daily commitment preserved in your schedule.",
                    category = ActivityCategory.WORK.name,
                    durationMinutes = dur,
                    priority = ActivityPriority.HIGH.name,
                    startTime = "00:00",
                    endTime = "00:00",
                    instructions = "Complete your scheduled commitment smoothly.",
                    isFixedCommitment = true
                )
            )
        }

        userHints.take(3).forEachIndexed { idx, hint ->
            val cat = categories[idx % categories.size]
            val baseDur = when (cat) {
                ActivityCategory.STUDY, ActivityCategory.WORK -> 35
                ActivityCategory.FITNESS -> 25
                else -> 15
            }
            val maxBlock = if (budgetMinutes < 20) budgetMinutes else max(10, budgetMinutes / 2)
            val dur = max(10, (baseDur * energyMultiplier).toInt()).coerceAtMost(maxBlock)
            list.add(
                AiActivityDto(
                    title = hint.replaceFirstChar { it.uppercase() },
                    description = "Personalized ${cat.label.lowercase()} block aligned with '${request.goals.ifBlank { "your routine goal" }}'.",
                    category = cat.name,
                    durationMinutes = dur,
                    priority = if (idx == 0) ActivityPriority.HIGH.name else ActivityPriority.MEDIUM.name,
                    startTime = "00:00",
                    endTime = "00:00",
                    instructions = "Focus gently for ${dur}m; take a breath before switching tasks."
                )
            )
        }

        if (list.size < 3) {
            categories.take(3 - list.size).forEachIndexed { idx, cat ->
                val (title, desc, dur, instr) = when (cat) {
                    ActivityCategory.STUDY -> Quad(
                        "Focused Study Block",
                        "Review core material and complete key practice questions.",
                        max(15, (30 * energyMultiplier).toInt()),
                        "Pick one clear topic and summarize 3 takeaways."
                    )
                    ActivityCategory.WORK -> Quad(
                        "Priority Work Sprint",
                        "Advance your most meaningful daily deliverable.",
                        max(15, (35 * energyMultiplier).toInt()),
                        "Define a single finish line before starting."
                    )
                    ActivityCategory.FITNESS -> Quad(
                        "Balanced Movement Session",
                        "Refresh posture and build steady exercise consistency.",
                        max(10, (20 * energyMultiplier).toInt()),
                        "Warm up gently for 3 minutes, then move at a comfortable pace."
                    )
                    ActivityCategory.HOUSEHOLD -> Quad(
                        "Quick Space Reset",
                        "Tidy essentials so tomorrow starts calmly.",
                        15,
                        "Set a 15-minute timer and focus on high-impact areas."
                    )
                    ActivityCategory.RELAXATION -> Quad(
                        "Mindful Wind-Down",
                        "Decompress with screen-free reading or breathing.",
                        15,
                        "Dim lights and breathe deeply."
                    )
                    ActivityCategory.PERSONAL -> Quad(
                        "Personal Check-In & Prep",
                        "Hydrate, review tomorrow, and celebrate today's progress.",
                        15,
                        "Note one win from today."
                    )
                }
                list.add(
                    AiActivityDto(
                        title = title,
                        description = desc,
                        category = cat.name,
                        durationMinutes = dur,
                        priority = if (idx == 0 && list.isEmpty()) ActivityPriority.HIGH.name else ActivityPriority.MEDIUM.name,
                        startTime = "00:00",
                        endTime = "00:00",
                        instructions = instr
                    )
                )
            }
        }
        return list
    }

    private fun scheduleSequentially(
        candidates: List<AiActivityDto>,
        windowStart: LocalTime,
        windowEnd: LocalTime,
        budgetMinutes: Int
    ): List<AiActivityDto> {
        val result = mutableListOf<AiActivityDto>()
        var cursor = windowStart
        var remaining = budgetMinutes

        for (item in candidates) {
            if (remaining < 5) break
            val dur = min(item.durationMinutes, remaining).coerceAtLeast(5)
            val end = cursor.plusMinutes(dur.toLong())
            if (end.isAfter(windowEnd)) break
            result.add(
                item.copy(
                    durationMinutes = dur,
                    startTime = formatTime(cursor),
                    endTime = formatTime(end)
                )
            )
            remaining -= dur
            val nextStart = end.plusMinutes(5)
            cursor = if (!nextStart.isAfter(windowEnd) && remaining >= 10) nextStart else end
        }
        return result
    }

    private fun shrinkTitle(original: String, minutes: Int): String {
        val clean = original.trim()
        return when {
            clean.contains("study", ignoreCase = true) || clean.contains("notes", ignoreCase = true) ->
                "${minutes}-Min Quick Review"
            clean.contains("work", ignoreCase = true) || clean.contains("assignment", ignoreCase = true) ->
                "${minutes}-Min Essential Step"
            clean.contains("fitness", ignoreCase = true) || clean.contains("workout", ignoreCase = true) || clean.contains("strength", ignoreCase = true) ->
                "${minutes}-Min Gentle Movement"
            clean.contains("clean", ignoreCase = true) || clean.contains("reset", ignoreCase = true) ->
                "${minutes}-Min Essential Tidy"
            clean.contains("read", ignoreCase = true) ->
                "3-Page Calm Reading"
            else -> "${minutes}-Min Light $clean"
        }
    }

    private fun parseTimeOrDefault(value: String, fallback: LocalTime): LocalTime = try {
        val parts = value.trim().split(":")
        LocalTime.of(parts[0].toInt(), parts[1].toInt())
    } catch (_: Exception) {
        fallback
    }

    private fun formatTime(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
