package com.example.ai

import android.util.Log
import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class FirebaseAiRepository(
    private val parser: AiResponseParser = AiResponseParser(),
    private val validator: AiResponseValidator = AiResponseValidator()
) : AiRepository {

    override val isLiveGeminiEnabled: Boolean = true

    private data class ModelPair(
        val primary: GenerativeModel,
        val fallback: GenerativeModel
    )

    private val sharedSystemInstruction by lazy {
        content { text(AiPromptBuilder.SYSTEM_INSTRUCTION) }
    }

    private val categoryEnumSchema = Schema.enumeration(
        values = ActivityCategory.entries.map { it.name },
        description = "Activity category"
    )
    private val priorityEnumSchema = Schema.enumeration(
        values = ActivityPriority.entries.map { it.name },
        description = "Activity priority"
    )
    private val changeTypeEnumSchema = Schema.enumeration(
        values = listOf("PRESERVED", "SHORTENED", "MOVED", "REPLACED", "POSTPONED"),
        description = "Type of adjustment applied"
    )

    private val activitySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short clear title of the activity"),
            "description" to Schema.string("Brief one-sentence purpose"),
            "category" to categoryEnumSchema,
            "durationMinutes" to Schema.integer("Positive duration in minutes matching endTime - startTime"),
            "priority" to priorityEnumSchema,
            "startTime" to Schema.string("24-hour HH:mm start time"),
            "endTime" to Schema.string("24-hour HH:mm end time strictly after startTime"),
            "instructions" to Schema.string("Actionable step-by-step guidance"),
            "isFixedCommitment" to Schema.boolean("Whether this is a fixed user commitment")
        ),
        optionalProperties = listOf("isFixedCommitment")
    )

    private val changeDtoSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Activity title"),
            "changeType" to changeTypeEnumSchema,
            "detail" to Schema.string("Brief explanation of change")
        )
    )

    private val generatedRoutinePair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "routineName" to Schema.string("Name of routine"),
                    "totalDurationMinutes" to Schema.integer("Sum of activity durations"),
                    "summary" to Schema.string("Supportive overview"),
                    "activities" to Schema.array(activitySchema, "Non-overlapping chronological activities")
                )
            ),
            maxOutputTokens = 8192
        )
    }

    private val adjustedRoutinePair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "summary" to Schema.string("Supportive adaptation summary"),
                    "totalDurationMinutes" to Schema.integer("Sum of adjustedActivities.durationMinutes"),
                    "preserved" to Schema.array(Schema.string(), "Titles kept intact or already completed"),
                    "shortened" to Schema.array(changeDtoSchema, "Shortened items"),
                    "moved" to Schema.array(changeDtoSchema, "Moved items"),
                    "replaced" to Schema.array(changeDtoSchema, "Replaced items"),
                    "postponed" to Schema.array(Schema.string(), "Deferred item titles"),
                    "adjustedActivities" to Schema.array(activitySchema, "Rescheduled remaining blocks"),
                    "tasksToCompleteFirst" to Schema.array(Schema.string(), "Top priority items to tackle first"),
                    "explanation" to Schema.string("Why this adaptation protects user energy and priorities")
                ),
                optionalProperties = listOf("tasksToCompleteFirst", "explanation")
            ),
            maxOutputTokens = 8192
        )
    }

    private val minimumRoutinePair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "summary" to Schema.string("Brief minimum effort summary"),
                    "encouragement" to Schema.string("Guilt-free encouraging message"),
                    "totalDurationMinutes" to Schema.integer("Sum of activities.durationMinutes"),
                    "activities" to Schema.array(activitySchema, "Tiny 5-15m non-overlapping wins")
                )
            ),
            maxOutputTokens = 8192
        )
    }

    private val simulatedRoutinePair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "availableMinutes" to Schema.integer("Requested time budget"),
                    "totalMinutesUsed" to Schema.integer("Sum of simulatedActivities.durationMinutes"),
                    "summary" to Schema.string("Clear simulation summary"),
                    "remainingActivities" to Schema.array(Schema.string(), "Activities kept"),
                    "shortenedActivities" to Schema.array(changeDtoSchema, "Activities shortened or replaced"),
                    "postponedActivities" to Schema.array(Schema.string(), "Activities postponed"),
                    "simulatedActivities" to Schema.array(activitySchema, "Simulated chronological blocks")
                )
            ),
            maxOutputTokens = 8192
        )
    }

    private val smartSwapPair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "originalTitle" to Schema.string("Title of activity being swapped"),
                    "suggestions" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "title" to Schema.string("Alternative title"),
                                "description" to Schema.string("Short description"),
                                "category" to categoryEnumSchema,
                                "durationMinutes" to Schema.integer("Positive duration within limit"),
                                "instructions" to Schema.string("Clear first steps"),
                                "reason" to Schema.string("Why it suits current energy and time")
                            )
                        ),
                        "3 practical alternatives"
                    )
                )
            ),
            maxOutputTokens = 4096
        )
    }

    private val dnaAdvicePair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "headline" to Schema.string("Supportive pattern headline"),
                    "recommendations" to Schema.array(Schema.string(), "3 personalized grounded recommendations")
                )
            ),
            maxOutputTokens = 4096
        )
    }

    private val priorityRescuePair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "availableMinutes" to Schema.integer("Available minutes budget"),
                    "headline" to Schema.string("Clear focus headline"),
                    "selectedTasks" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "activityId" to Schema.integer("Exact ID from app tasks, or null for custom tasks", nullable = true),
                                "title" to Schema.string("Task title grounded in user list"),
                                "durationMinutes" to Schema.integer("Allocated minutes >= 1"),
                                "whyItMatters" to Schema.string("Why prioritizing this removes pressure"),
                                "timeAllocation" to Schema.string("Short label e.g. '20 min focused block'"),
                                "instructions" to Schema.string("Concrete step-by-step action"),
                                "category" to categoryEnumSchema,
                                "priority" to priorityEnumSchema
                            ),
                            optionalProperties = listOf("activityId")
                        ),
                        "1 or 2 high-impact tasks"
                    ),
                    "summary" to Schema.string("Summary fitting available minutes")
                )
            ),
            maxOutputTokens = 4096
        )
    }

    private val whatToDoPair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "freeMinutes" to Schema.integer("Available free minutes"),
                    "preference" to Schema.string("Selected mood or preference"),
                    "suggestions" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "title" to Schema.string("Activity idea title"),
                                "durationMinutes" to Schema.integer("Duration fitting within freeMinutes"),
                                "category" to categoryEnumSchema,
                                "explanation" to Schema.string("Why this is refreshing or helpful"),
                                "firstStep" to Schema.string("Tiny concrete first step")
                            )
                        ),
                        "2 to 3 activity suggestions"
                    )
                )
            ),
            maxOutputTokens = 4096
        )
    }

    private val breakActivityPair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "category" to Schema.string("Break category"),
                    "title" to Schema.string("Break activity title"),
                    "durationLabel" to Schema.string("e.g. 5 min"),
                    "description" to Schema.string("Short uplifting description"),
                    "instructions" to Schema.array(Schema.string(), "2-4 step instructions"),
                    "badgeLabel" to Schema.string("Short badge label")
                )
            ),
            maxOutputTokens = 4096
        )
    }

    private val sketchPromptPair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "prompt" to Schema.string("Calming visual drawing prompt"),
                    "tip" to Schema.string("Gentle beginner sketching tip")
                )
            ),
            maxOutputTokens = 4096
        )
    }

    private val discoverItemPair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "title" to Schema.string("Catchy accurate topic title"),
                    "interestingFact" to Schema.string("Accurate surprising fact"),
                    "explanation" to Schema.string("Concise clear explanation"),
                    "followUpQuestion" to Schema.string("Optional reflective question", nullable = true)
                ),
                optionalProperties = listOf("followUpQuestion")
            ),
            maxOutputTokens = 4096
        )
    }

    private val dareItemPair by lazy {
        createModelPair(
            schema = Schema.obj(
                properties = mapOf(
                    "title" to Schema.string("Fun safe micro-challenge title"),
                    "instructions" to Schema.string("Clear safe indoor steps"),
                    "estimatedMinutes" to Schema.integer("Estimated minutes from 1 to 10"),
                    "difficultyLevel" to Schema.enumeration(listOf("Easy", "Medium", "Stretch"), "Difficulty")
                )
            ),
            maxOutputTokens = 4096
        )
    }

    private fun createModelPair(schema: Schema, maxOutputTokens: Int): ModelPair {
        val primaryConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            this.maxOutputTokens = maxOutputTokens
            thinkingConfig = thinkingConfig {
                // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
                thinkingLevel = ThinkingLevel.LOW
            }
        }
        val fallbackConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            this.maxOutputTokens = maxOutputTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = ThinkingLevel.MINIMAL
            }
        }
        return ModelPair(
            primary = Firebase.ai.generativeModel(
                modelName = PRIMARY_MODEL,
                generationConfig = primaryConfig,
                systemInstruction = sharedSystemInstruction
            ),
            fallback = Firebase.ai.generativeModel(
                modelName = FALLBACK_MODEL,
                generationConfig = fallbackConfig,
                systemInstruction = sharedSystemInstruction
            )
        )
    }

    override suspend fun generateRoutine(
        request: RoutineGenerationRequest
    ): Result<AiExecutionResult<GeneratedRoutineResponse>> {
        val prompt = AiPromptBuilder.buildRoutineGenerationPrompt(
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
        return executeStructured(
            modelPair = generatedRoutinePair,
            prompt = prompt,
            parse = parser::parseGeneratedRoutine,
            validate = { data ->
                validator.validateRoutine(
                    activities = data.activities,
                    maxAvailableMinutes = request.targetDurationMinutes.coerceAtLeast(10),
                    windowStart = request.startTime,
                    windowEnd = request.endTime
                )
            },
            normalize = { data ->
                data.copy(totalDurationMinutes = data.activities.sumOf { it.durationMinutes })
            }
        )
    }

    override suspend fun adjustRoutine(
        routineName: String,
        reason: AdjustmentReason,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        startTime: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<AdjustedRoutineResponse>> {
        val budget = remainingMinutes.coerceIn(10, 360)
        val prompt = AiPromptBuilder.buildAdjustmentPrompt(
            routineName = routineName,
            reason = reason,
            remainingMinutes = budget,
            energyLevel = energyLevel,
            currentTime = startTime,
            activities = activities
        )
        return executeStructured(
            modelPair = adjustedRoutinePair,
            prompt = prompt,
            parse = parser::parseAdjustedRoutine,
            validate = { data ->
                validator.validateRoutine(data.adjustedActivities, budget)
            },
            normalize = { data ->
                data.copy(totalDurationMinutes = data.adjustedActivities.sumOf { it.durationMinutes })
            }
        )
    }

    override suspend fun generateMinimumEffort(
        routineName: String,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<MinimumRoutineResponse>> {
        val prompt = AiPromptBuilder.buildMinimumEffortPrompt(routineName, energyLevel, activities)
        return executeStructured(
            modelPair = minimumRoutinePair,
            prompt = prompt,
            parse = parser::parseMinimumRoutine,
            validate = { data ->
                validator.validateRoutine(data.activities, null)
            },
            normalize = { data ->
                data.copy(totalDurationMinutes = data.activities.sumOf { it.durationMinutes })
            }
        )
    }

    override suspend fun simulateWhatIf(
        routineName: String,
        availableMinutes: Int,
        energyLevel: EnergyLevel,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<SimulatedRoutineResponse>> {
        val budget = availableMinutes.coerceIn(10, 360)
        val prompt = AiPromptBuilder.buildWhatIfSimulatorPrompt(routineName, budget, energyLevel, activities)
        return executeStructured(
            modelPair = simulatedRoutinePair,
            prompt = prompt,
            parse = parser::parseSimulatedRoutine,
            validate = { data ->
                validator.validateRoutine(data.simulatedActivities, budget)
            },
            normalize = { data ->
                data.copy(
                    availableMinutes = budget,
                    totalMinutesUsed = data.simulatedActivities.sumOf { it.durationMinutes }
                )
            }
        )
    }

    override suspend fun suggestSmartSwaps(
        activity: RoutineActivityEntity,
        energyLevel: EnergyLevel,
        availableMinutes: Int
    ): Result<AiExecutionResult<SmartSwapResponse>> {
        val budget = availableMinutes.coerceIn(5, 240)
        val prompt = AiPromptBuilder.buildSmartSwapPrompt(activity, energyLevel, budget)
        return executeStructured(
            modelPair = smartSwapPair,
            prompt = prompt,
            parse = parser::parseSmartSwap,
            validate = { data -> validator.validateSmartSwap(data, budget) }
        )
    }

    override suspend fun generateRoutineDnaAdvice(
        localStatsSummary: String
    ): Result<AiExecutionResult<RoutineDnaAdviceResponse>> {
        val prompt = AiPromptBuilder.buildRoutineDnaPrompt(localStatsSummary)
        return executeStructured(
            modelPair = dnaAdvicePair,
            prompt = prompt,
            parse = parser::parseRoutineDnaAdvice,
            validate = validator::validateRoutineDnaAdvice
        )
    }

    override suspend fun adjustDayWithContext(
        routineName: String,
        situationDescription: String,
        remainingMinutes: Int,
        energyLevel: EnergyLevel,
        startTime: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<AdjustedRoutineResponse>> {
        val budget = remainingMinutes.coerceIn(10, 360)
        val prompt = AiPromptBuilder.buildContextualAdjustmentPrompt(
            routineName = routineName,
            situationDescription = situationDescription,
            remainingMinutes = budget,
            energyLevel = energyLevel,
            currentTime = startTime,
            activities = activities
        )
        return executeStructured(
            modelPair = adjustedRoutinePair,
            prompt = prompt,
            parse = parser::parseAdjustedRoutine,
            validate = { data ->
                validator.validateRoutine(data.adjustedActivities, budget)
            },
            normalize = { data ->
                data.copy(totalDurationMinutes = data.adjustedActivities.sumOf { it.durationMinutes })
            }
        )
    }

    override suspend fun generatePriorityRescue(
        availableMinutes: Int,
        customTasksText: String,
        activities: List<RoutineActivityEntity>
    ): Result<AiExecutionResult<PriorityRescueResponse>> {
        val pending = activities.filter {
            !CompletionStatus.fromString(it.status).isDone &&
                CompletionStatus.fromString(it.status) != CompletionStatus.SKIPPED
        }
        val hasCustomTasks = customTasksText.split(",", "\n", ";").any { it.trim().isNotBlank() }
        if (pending.isEmpty() && !hasCustomTasks) {
            return Result.failure(
                IllegalArgumentException("Add at least one pending routine task or enter urgent tasks to prioritize.")
            )
        }
        val budget = availableMinutes.coerceIn(5, 360)
        val validIds = pending.map { it.id }.toSet()
        val prompt = AiPromptBuilder.buildPriorityRescuePrompt(budget, customTasksText, pending)
        return executeStructured(
            modelPair = priorityRescuePair,
            prompt = prompt,
            parse = parser::parsePriorityRescue,
            validate = { data -> validator.validatePriorityRescue(data, budget, validIds) },
            normalize = { data -> data.copy(availableMinutes = budget) }
        )
    }

    override suspend fun suggestWhatToDo(
        freeMinutes: Int,
        preference: String,
        previousTitles: List<String>
    ): Result<AiExecutionResult<WhatToDoResponse>> {
        val budget = freeMinutes.coerceIn(5, 240)
        val prompt = AiPromptBuilder.buildWhatToDoPrompt(budget, preference, previousTitles)
        return executeStructured(
            modelPair = whatToDoPair,
            prompt = prompt,
            parse = parser::parseWhatToDo,
            validate = { data -> validator.validateWhatToDo(data, budget) },
            normalize = { data -> data.copy(freeMinutes = budget, preference = preference) }
        )
    }

    override suspend fun generateBreakActivity(
        category: String,
        previousTitles: List<String>
    ): Result<AiExecutionResult<BreakActivitySuggestionResponse>> {
        val prompt = AiPromptBuilder.buildBreakActivityPrompt(category, previousTitles)
        return executeStructured(
            modelPair = breakActivityPair,
            prompt = prompt,
            parse = parser::parseBreakActivity,
            validate = validator::validateBreakActivity
        )
    }

    override suspend fun generateSketchPrompt(
        previousPrompts: List<String>
    ): Result<AiExecutionResult<SketchPromptResponse>> {
        val prompt = AiPromptBuilder.buildSketchPrompt(previousPrompts)
        return executeStructured(
            modelPair = sketchPromptPair,
            prompt = prompt,
            parse = parser::parseSketchPrompt,
            validate = validator::validateSketchPrompt
        )
    }

    override suspend fun generateDiscoverItem(
        previousTitles: List<String>
    ): Result<AiExecutionResult<DiscoverItemResponse>> {
        val prompt = AiPromptBuilder.buildDiscoverPrompt(previousTitles)
        return executeStructured(
            modelPair = discoverItemPair,
            prompt = prompt,
            parse = parser::parseDiscoverItem,
            validate = validator::validateDiscoverItem
        )
    }

    override suspend fun generateDareItem(
        previousTitles: List<String>
    ): Result<AiExecutionResult<DareItemResponse>> {
        val prompt = AiPromptBuilder.buildDarePrompt(previousTitles)
        return executeStructured(
            modelPair = dareItemPair,
            prompt = prompt,
            parse = parser::parseDareItem,
            validate = validator::validateDareItem
        )
    }

    private suspend fun <T> executeStructured(
        modelPair: ModelPair,
        prompt: String,
        parse: (String) -> Result<T>,
        validate: (T) -> ValidationResult,
        normalize: (T) -> T = { it }
    ): Result<AiExecutionResult<T>> {
        var activePrompt = prompt
        var lastError: Throwable? = null

        repeat(2) { attempt ->
            try {
                val rawJson = runWithFallback(modelPair) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(activePrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }
                if (rawJson.isBlank()) {
                    lastError = IllegalStateException("Gemini returned an empty response.")
                    activePrompt = "$prompt\n\nPREVIOUS ATTEMPT FAILED: Response was empty. Return valid JSON matching the schema."
                    return@repeat
                }
                val parsed = parse(rawJson).getOrElse { parseErr ->
                    Log.w(TAG, "JSON parse error on attempt ${attempt + 1}", parseErr)
                    lastError = parseErr
                    activePrompt = "$prompt\n\nPREVIOUS ATTEMPT FAILED JSON PARSING (${parseErr.localizedMessage}). Return strictly valid JSON matching all required schema fields."
                    return@repeat
                }
                val normalized = normalize(parsed)
                when (val validation = validate(normalized)) {
                    is ValidationResult.Valid -> {
                        return Result.success(
                            AiExecutionResult(
                                data = normalized,
                                isDemoMode = false,
                                notice = null
                            )
                        )
                    }
                    is ValidationResult.Invalid -> {
                        val issues = validation.errors.joinToString("; ")
                        Log.w(TAG, "Validation rejected AI output on attempt ${attempt + 1}: $issues")
                        lastError = IllegalStateException("AI response failed validation: $issues")
                        activePrompt = "$prompt\n\nFIX THESE VALIDATION ERRORS FROM YOUR PREVIOUS OUTPUT:\n${validation.errors.joinToString("\n") { "- $it" }}"
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Firebase AI generation timed out after fallback attempt", e)
                return Result.failure(
                    IllegalStateException("Gemini timed out before completing the request. Please check your connection and retry.", e)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                return Result.failure(IllegalStateException(mapAiExceptionMessage(e), e))
            }
        }

        val finalError = lastError ?: IllegalStateException("Could not validate Gemini response.")
        Log.e(TAG, "Structured AI validation failed after retry", finalError)
        return Result.failure(IllegalStateException(finalError.localizedMessage ?: "AI output did not meet schedule rules.", finalError))
    }

    private suspend fun <T> runWithFallback(
        pair: ModelPair,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(pair.primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(pair.fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun mapAiExceptionMessage(e: Exception): String {
        val raw = e.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                "Firebase App Check verification failed (HTTP 403). Please reopen the app with network access and retry."
            e is QuotaExceededException || "429" in lower || "quota" in lower ->
                "Gemini rate limit reached right now. Please wait a few seconds and try again."
            e is RequestTimeoutException ->
                "Request to Gemini timed out. Please check your internet connection and retry."
            else -> raw.ifBlank { "Unable to reach Gemini right now. Please try again." }
        }
    }
}
