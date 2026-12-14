package com.example

import com.example.ai.AiActivityDto
import com.example.ai.AiResponseValidator
import com.example.ai.BreakActivitySuggestionResponse
import com.example.ai.DareItemResponse
import com.example.ai.DiscoverItemResponse
import com.example.ai.PriorityRescueItemDto
import com.example.ai.PriorityRescueResponse
import com.example.ai.RoutineDnaAdviceResponse
import com.example.ai.RoutineGenerationRequest
import com.example.ai.SampleAiRepository
import com.example.ai.SketchPromptResponse
import com.example.ai.SmartSwapResponse
import com.example.ai.SwapSuggestionDto
import com.example.ai.ValidationResult
import com.example.ai.WhatToDoResponse
import com.example.ai.WhatToDoSuggestionDto
import com.example.auth.AuthRepository
import com.example.auth.AuthValidator
import com.example.auth.LoginRateLimiter
import com.example.auth.PasswordHasher
import com.example.security.ActiveSessionRecord
import com.example.security.KeystoreCryptoManager
import com.example.security.MasterKeyProvider
import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.ActivityCompletionEntity
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.preferences.LifeRule
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.defaultLifeRules
import com.example.data.preferences.suggestedLifeRulePresets
import com.example.domain.model.ActivityCategory
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.CompletionStatus
import com.example.domain.model.DynamicSuggestedRoutineEngine
import com.example.domain.model.EnergyLevel
import com.example.domain.model.FeaturedRoutineCatalog
import com.example.domain.model.RoutineThemeVisual
import com.example.domain.model.RoutinesTabFilter
import com.example.domain.usecase.PersonalizedRoutineRecommender
import com.example.domain.usecase.RoutineBalanceChecker
import com.example.domain.usecase.RoutineDnaAnalyzer
import com.example.notifications.RoutineTimerManager
import com.example.notifications.RoutineTimerState
import com.example.ui.home.TimeOfDayPeriod
import com.example.ui.home.resolveGreetingSubtitle
import com.example.ui.home.resolveGreetingTitle
import com.example.ui.home.resolveTimeOfDayPeriod
import com.example.viewmodel.ActiveTimedActivity
import com.example.viewmodel.computeHomeRoutineAnalytics
import com.example.viewmodel.computeWindowFromDuration
import com.example.viewmodel.formatBuilderTime
import com.example.viewmodel.parseBuilderTimeOrNull
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AdaptifyCoreUnitTest {

    private val validator = AiResponseValidator()
    private val balanceChecker = RoutineBalanceChecker()
    private val dnaAnalyzer = RoutineDnaAnalyzer()
    private val aiRepository = SampleAiRepository()

    @Test
    fun validator_rejectsOverlappingActivitiesAndExceedingBudget() {
        val activities = listOf(
            AiActivityDto(
                title = "Study",
                description = "Read",
                category = "STUDY",
                durationMinutes = 40,
                priority = "HIGH",
                startTime = "18:00",
                endTime = "18:40",
                instructions = "Read chapter 1"
            ),
            AiActivityDto(
                title = "Workout",
                description = "Stretch",
                category = "FITNESS",
                durationMinutes = 30,
                priority = "MEDIUM",
                startTime = "18:30",
                endTime = "19:00",
                instructions = "Warm up"
            )
        )
        val result = validator.validateRoutine(activities, maxAvailableMinutes = 60)
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertTrue(errors.any { it.contains("Overlapping", ignoreCase = true) })
        assertTrue(errors.any { it.contains("exceeds available time", ignoreCase = true) })
    }

    @Test
    fun balanceChecker_detectsHealthyVsOverloadedSchedules() {
        val healthy = listOf(
            RoutineActivityEntity(
                routineId = 1, title = "Notes", description = "", category = "STUDY",
                durationMinutes = 30, priority = "HIGH", startTime = "18:00", endTime = "18:30",
                instructions = ""
            ),
            RoutineActivityEntity(
                routineId = 1, title = "Walk", description = "", category = "FITNESS",
                durationMinutes = 20, priority = "MEDIUM", startTime = "18:40", endTime = "19:00",
                instructions = ""
            )
        )
        val healthyReport = balanceChecker.analyze(healthy, "18:00", "20:00")
        assertTrue(healthyReport.score >= 85)

        val overloaded = listOf(
            RoutineActivityEntity(
                routineId = 1, title = "Marathon Study", description = "", category = "STUDY",
                durationMinutes = 130, priority = "HIGH", startTime = "18:00", endTime = "20:10",
                instructions = ""
            ),
            RoutineActivityEntity(
                routineId = 1, title = "Overlapping Task", description = "", category = "WORK",
                durationMinutes = 40, priority = "HIGH", startTime = "19:50", endTime = "20:30",
                instructions = ""
            )
        )
        val overloadedReport = balanceChecker.analyze(overloaded, "18:00", "20:00")
        assertTrue(overloadedReport.score < 60)
        assertTrue(overloadedReport.issues.isNotEmpty())
    }

    @Test
    fun sampleAiRepository_generatesAndAdjustsWithinAvailableTime() = runTest {
        val genResult = aiRepository.generateRoutine(
            RoutineGenerationRequest(
                routineName = "Evening Focus",
                goals = "Study and stretch",
                startTime = "18:00",
                endTime = "20:00",
                preferredActivities = "Review notes, Mobility stretch",
                commitments = "",
                categories = listOf(ActivityCategory.STUDY, ActivityCategory.FITNESS),
                preferredDays = listOf("MON", "WED"),
                energyLevel = EnergyLevel.MODERATE,
                targetDurationMinutes = 90
            )
        ).getOrThrow()

        assertTrue(genResult.isDemoMode)
        assertTrue(genResult.data.totalDurationMinutes <= 90)
        assertTrue(genResult.data.activities.isNotEmpty())

        val sourceActivities = listOf(
            RoutineActivityEntity(
                routineId = 1, title = "Study for Exam", description = "", category = "STUDY",
                durationMinutes = 120, priority = "HIGH", startTime = "18:00", endTime = "20:00",
                instructions = "Key chapters", sortOrder = 0
            ),
            RoutineActivityEntity(
                routineId = 1, title = "Full Workout", description = "", category = "FITNESS",
                durationMinutes = 30, priority = "MEDIUM", startTime = "20:05", endTime = "20:35",
                instructions = "Circuit", sortOrder = 1
            ),
            RoutineActivityEntity(
                routineId = 1, title = "Room Tidy", description = "", category = "HOUSEHOLD",
                durationMinutes = 30, priority = "LOW", startTime = "20:40", endTime = "21:10",
                instructions = "Desk", sortOrder = 2
            )
        )

        val adjusted = aiRepository.adjustRoutine(
            routineName = "Evening Focus",
            reason = AdjustmentReason.LESS_TIME,
            remainingMinutes = 60,
            energyLevel = EnergyLevel.LOW,
            startTime = "19:30",
            activities = sourceActivities
        ).getOrThrow()

        assertTrue(adjusted.data.totalDurationMinutes <= 60)
        assertTrue(adjusted.data.adjustedActivities.any { it.title.contains("Study", ignoreCase = true) })
    }

    @Test
    fun dnaAnalyzer_computesAccurateCompletionStats() {
        val today = LocalDate.of(2026, 12, 2)
        val completions = listOf(
            ActivityCompletionEntity(
                routineId = 1, activityId = 1, activityTitle = "Notes Review", category = "STUDY",
                versionType = "NORMAL", status = CompletionStatus.COMPLETED_NORMAL.name,
                plannedDurationMinutes = 20, actualDurationMinutes = 20,
                energyLevel = EnergyLevel.MODERATE.name, scheduledTimeSlot = "MORNING",
                dateIso = today.toString()
            ),
            ActivityCompletionEntity(
                routineId = 1, activityId = 2, activityTitle = "Stretch", category = "FITNESS",
                versionType = "MINIMUM", status = CompletionStatus.COMPLETED_MINIMUM.name,
                plannedDurationMinutes = 10, actualDurationMinutes = 10,
                energyLevel = EnergyLevel.LOW.name, scheduledTimeSlot = "MORNING",
                dateIso = today.toString()
            )
        )
        val snapshot = dnaAnalyzer.analyze(
            completions = completions,
            adjustments = emptyList(),
            routines = emptyList(),
            activeRoutine = null,
            today = today
        )
        assertEquals(2, snapshot.totalCompletedAllTime)
        assertEquals(1, snapshot.normalCompletionsCount)
        assertEquals(1, snapshot.minimumCompletionsCount)
        assertEquals("Morning", snapshot.preferredTimeSlot)
    }

    @Test
    fun sampleAiRepository_adaptiveToolsRespectConstraintsAndDeduplicate() = runTest {
        val tasks = listOf(
            RoutineActivityEntity(
                id = 10, routineId = 1, title = "Submit Capstone Draft", description = "",
                category = "WORK", durationMinutes = 40, priority = "HIGH",
                startTime = "17:00", endTime = "17:40", instructions = "Finalize intro",
                isFixedCommitment = true, sortOrder = 0
            ),
            RoutineActivityEntity(
                id = 11, routineId = 1, title = "Review Quiz Notes", description = "",
                category = "STUDY", durationMinutes = 25, priority = "MEDIUM",
                startTime = "17:45", endTime = "18:10", instructions = "Key chapters", sortOrder = 1
            ),
            RoutineActivityEntity(
                id = 12, routineId = 1, title = "Room Reset", description = "",
                category = "HOUSEHOLD", durationMinutes = 15, priority = "LOW",
                startTime = "18:15", endTime = "18:30", instructions = "Desk", sortOrder = 2
            )
        )

        val ctxAdj = aiRepository.adjustDayWithContext(
            routineName = "Evening Plan",
            situationDescription = "Unexpected family activity for 2 hours this afternoon",
            remainingMinutes = 55,
            energyLevel = EnergyLevel.MODERATE,
            startTime = "19:00",
            activities = tasks
        ).getOrThrow()
        assertTrue(ctxAdj.isDemoMode)
        assertTrue(ctxAdj.data.totalDurationMinutes <= 55)
        assertTrue(ctxAdj.data.tasksToCompleteFirst.isNotEmpty())
        assertTrue(ctxAdj.data.explanation.isNotBlank())
        assertTrue(validator.validateRoutine(ctxAdj.data.adjustedActivities, 55) is ValidationResult.Valid)

        val rescue = aiRepository.generatePriorityRescue(
            availableMinutes = 30,
            customTasksText = "",
            activities = tasks
        ).getOrThrow()
        assertTrue(rescue.data.selectedTasks.size in 1..2)
        assertTrue(rescue.data.selectedTasks.sumOf { it.durationMinutes } <= 30)
        assertEquals(10L, rescue.data.selectedTasks.first().activityId)

        val customRescue = aiRepository.generatePriorityRescue(
            availableMinutes = 20,
            customTasksText = "Prepare slides, Email mentor, Pack bag",
            activities = emptyList()
        ).getOrThrow()
        assertTrue(customRescue.data.selectedTasks.size in 1..2)
        assertTrue(customRescue.data.selectedTasks.sumOf { it.durationMinutes } <= 20)

        val what1 = aiRepository.suggestWhatToDo(freeMinutes = 15, preference = "Creative").getOrThrow()
        assertTrue(what1.data.suggestions.size in 2..3)
        assertTrue(what1.data.suggestions.all { it.durationMinutes <= 15 })

        val discover1 = aiRepository.generateDiscoverItem().getOrThrow().data
        val discover2 = aiRepository.generateDiscoverItem(listOf(discover1.title)).getOrThrow().data
        assertTrue(discover1.title != discover2.title)

        val dare1 = aiRepository.generateDareItem().getOrThrow().data
        val dare2 = aiRepository.generateDareItem(listOf(dare1.title)).getOrThrow().data
        assertTrue(dare1.title != dare2.title)

        val sketch1 = aiRepository.generateSketchPrompt().getOrThrow().data
        val sketch2 = aiRepository.generateSketchPrompt(listOf(sketch1.prompt)).getOrThrow().data
        assertTrue(sketch1.prompt != sketch2.prompt)

        val break1 = aiRepository.generateBreakActivity("Music").getOrThrow().data
        val break2 = aiRepository.generateBreakActivity("Music", listOf(break1.title)).getOrThrow().data
        assertTrue(break1.title != break2.title)
    }

    @Test
    fun featuredRoutines_generateDistinctSuggestionsAndPreventDuplicates() {
        val evening = FeaturedRoutineCatalog.findById("evening_study_recharge")
        val morning = FeaturedRoutineCatalog.findById("morning_productivity")
        val fitness = FeaturedRoutineCatalog.findById("fitness_energy")
        val relax = FeaturedRoutineCatalog.findById("relax_recharge")
        val weekend = FeaturedRoutineCatalog.findById("weekend_reset")

        val eveningSuggestions = DynamicSuggestedRoutineEngine.generateForFeatured(evening)
        val morningSuggestions = DynamicSuggestedRoutineEngine.generateForFeatured(morning)
        val fitnessSuggestions = DynamicSuggestedRoutineEngine.generateForFeatured(fitness)
        val relaxSuggestions = DynamicSuggestedRoutineEngine.generateForFeatured(relax)
        val weekendSuggestions = DynamicSuggestedRoutineEngine.generateForFeatured(weekend)

        assertTrue(eveningSuggestions.any { it.title.contains("Deep Focus", ignoreCase = true) })
        assertTrue(morningSuggestions.any { it.title.contains("Morning Stretch", ignoreCase = true) })
        assertTrue(fitnessSuggestions.any { it.title.contains("Workout", ignoreCase = true) })
        assertTrue(relaxSuggestions.any { it.title.contains("Meditation", ignoreCase = true) })
        assertTrue(weekendSuggestions.any { it.title.contains("Room Organization", ignoreCase = true) })

        val eveningTitles = eveningSuggestions.map { it.title }.toSet()
        val morningTitles = morningSuggestions.map { it.title }.toSet()
        assertTrue(eveningTitles.intersect(morningTitles).isEmpty())

        val bundle = DynamicSuggestedRoutineEngine.buildRoutineBundleFromSuggestion(eveningSuggestions.first())
        assertEquals(eveningSuggestions.first().title, bundle.routine.name)
        assertTrue(bundle.normalActivities.isNotEmpty())
        assertTrue(bundle.shorterActivities.isNotEmpty())
        assertTrue(bundle.minimumActivities.isNotEmpty())

        val wednesday = LocalDate.of(2026, 12, 2) // Wednesday -> WED
        val completedRoutine = RoutineWithDetails(
            routine = RoutineEntity(
                id = 1,
                name = "Deep Focus Session",
                goal = "Study",
                startTime = "18:00",
                endTime = "19:00",
                preferredDaysCsv = "MON,WED,FRI",
                isActiveToday = true
            ),
            versions = emptyList(),
            activities = listOf(
                RoutineActivityEntity(
                    id = 1, routineId = 1, versionType = "NORMAL", title = "Task 1",
                    description = "", category = "STUDY", durationMinutes = 30, priority = "HIGH",
                    startTime = "18:00", endTime = "18:30", instructions = "",
                    status = CompletionStatus.COMPLETED_NORMAL.name
                )
            )
        )
        val upcomingRoutine = RoutineWithDetails(
            routine = RoutineEntity(
                id = 2,
                name = "Weekend Reset",
                goal = "Organize",
                startTime = "10:00",
                endTime = "11:30",
                preferredDaysCsv = "SAT,SUN",
                isActiveToday = false
            ),
            versions = emptyList(),
            activities = listOf(
                RoutineActivityEntity(
                    id = 2, routineId = 2, versionType = "NORMAL", title = "Tidy",
                    description = "", category = "HOUSEHOLD", durationMinutes = 30, priority = "LOW",
                    startTime = "10:00", endTime = "10:30", instructions = "",
                    status = CompletionStatus.PENDING.name
                )
            )
        )
        val list = listOf(completedRoutine, upcomingRoutine)

        assertEquals(2, DynamicSuggestedRoutineEngine.filterPersonalRoutines(list, RoutinesTabFilter.ALL, wednesday).size)
        assertEquals(listOf(completedRoutine), DynamicSuggestedRoutineEngine.filterPersonalRoutines(list, RoutinesTabFilter.TODAY, wednesday))
        assertEquals(listOf(upcomingRoutine), DynamicSuggestedRoutineEngine.filterPersonalRoutines(list, RoutinesTabFilter.UPCOMING, wednesday))
        assertEquals(listOf(completedRoutine), DynamicSuggestedRoutineEngine.filterPersonalRoutines(list, RoutinesTabFilter.COMPLETED, wednesday))

        val dup = DynamicSuggestedRoutineEngine.findDuplicateRoutine(list, "  deep focus session  ")
        assertEquals(1L, dup?.routine?.id)
    }

    @Test
    fun personalizedRecommender_tailorsToStudyBusyFreeTimeAndEveningWithoutDuplicates() {
        val studyPrefs = UserPreferences(
            currentEnergyLevel = EnergyLevel.HIGH,
            defaultAvailableMinutes = 90,
            currentFocus = "Computer Science Study",
            quickGoalFocus = "Exam preparation"
        )
        val studyRecs = PersonalizedRoutineRecommender.recommendForUser(
            routines = emptyList(),
            preferences = studyPrefs,
            profile = null,
            nowTime = LocalTime.of(14, 0)
        )
        assertEquals(4, studyRecs.size)
        assertEquals(4, studyRecs.map { it.title }.distinct().size)
        assertTrue(studyRecs.any { it.title == "Deep Focus Study" })
        assertTrue(studyRecs.any { it.title == "Quick Review & Recall" })

        val busyPrefs = UserPreferences(
            currentEnergyLevel = EnergyLevel.LOW,
            defaultAvailableMinutes = 30,
            currentFocus = "Office deadline",
            quickGoalFocus = "Stay afloat"
        )
        val busyRecs = PersonalizedRoutineRecommender.recommendForUser(
            routines = emptyList(),
            preferences = busyPrefs,
            profile = null,
            nowTime = LocalTime.of(10, 0)
        )
        assertTrue(busyRecs.any { it.title == "Quick Reset" })
        assertTrue(busyRecs.any { it.title == "Priority Tasks Sprint" })

        val eveningRecs = PersonalizedRoutineRecommender.recommendForUser(
            routines = emptyList(),
            preferences = UserPreferences(
                currentEnergyLevel = EnergyLevel.MODERATE,
                defaultAvailableMinutes = 40,
                currentFocus = "Balance",
                quickGoalFocus = "Rest well"
            ),
            profile = null,
            nowTime = LocalTime.of(20, 0)
        )
        assertTrue(eveningRecs.any { it.title == "Evening Wind Down" || it.title == "Night Preparation" })

        val freeTimeRecs = PersonalizedRoutineRecommender.recommendForUser(
            routines = emptyList(),
            preferences = UserPreferences(
                currentEnergyLevel = EnergyLevel.HIGH,
                defaultAvailableMinutes = 150,
                currentFocus = "Balance",
                quickGoalFocus = "Recharge"
            ),
            profile = null,
            nowTime = LocalTime.of(11, 0)
        )
        assertTrue(freeTimeRecs.any { it.title == "Short Productivity Session" || it.title == "Relaxation & Mindful Break" })
    }

    @Test
    fun upcomingDisplayMeta_resolvesStatusDurationThemeAndPriority() {
        val details = RoutineWithDetails(
            routine = RoutineEntity(
                id = 5,
                name = "Evening Study & Recharge",
                goal = "Deep study before rest",
                startTime = "18:00",
                endTime = "20:00",
                preferredDaysCsv = "MON,WED,FRI",
                isActiveToday = true
            ),
            versions = emptyList(),
            activities = listOf(
                RoutineActivityEntity(
                    id = 1, routineId = 5, versionType = "NORMAL", title = "Focused Reading",
                    description = "", category = "STUDY", durationMinutes = 50, priority = "HIGH",
                    startTime = "18:00", endTime = "18:50", instructions = "",
                    status = CompletionStatus.PENDING.name
                ),
                RoutineActivityEntity(
                    id = 2, routineId = 5, versionType = "NORMAL", title = "Recall Check",
                    description = "", category = "STUDY", durationMinutes = 25, priority = "HIGH",
                    startTime = "18:55", endTime = "19:20", instructions = "",
                    status = CompletionStatus.COMPLETED_NORMAL.name
                )
            )
        )

        val meta = PersonalizedRoutineRecommender.resolveUpcomingDisplayMeta(
            details = details,
            nowDate = LocalDate.of(2026, 12, 2),
            nowTime = LocalTime.of(18, 15)
        )
        assertEquals(RoutineThemeVisual.EVENING_STUDY, meta.themeVisual)
        assertEquals("Deep Focus", meta.categoryLabel)
        assertEquals("1 hr 15 min", meta.durationLabel)
        assertEquals("In Progress", meta.statusLabel)
        assertEquals("High Priority", meta.priorityLabel)
        assertEquals(2, meta.stepCount)
        assertTrue(meta.scheduledDateTimeLabel.startsWith("Today"))
    }

    @Test
    fun lifeRules_provideDefaultBoundariesAndUniquePresets() {
        val prefs = UserPreferences()
        assertEquals(defaultLifeRules, prefs.lifeRules)
        assertTrue(prefs.lifeRules.all { it.isActive && it.text.isNotBlank() })
        assertEquals(3, suggestedLifeRulePresets.size)
        assertEquals(3, suggestedLifeRulePresets.distinct().size)

        val toggled = LifeRule(id = "r1", text = "No workouts after 9 PM", isActive = true).copy(isActive = false)
        assertEquals(false, toggled.isActive)
    }

    @Test
    fun greetingResolution_handlesMorningAfternoonAndEvening() {
        assertEquals(TimeOfDayPeriod.MORNING, resolveTimeOfDayPeriod(0))
        assertEquals(TimeOfDayPeriod.MORNING, resolveTimeOfDayPeriod(4))
        assertEquals("Good morning", resolveGreetingTitle(9))
        assertEquals("Good morning", resolveGreetingTitle(11))
        assertEquals(TimeOfDayPeriod.AFTERNOON, resolveTimeOfDayPeriod(12))
        assertEquals("Good afternoon", resolveGreetingTitle(14))
        assertEquals("Good afternoon", resolveGreetingTitle(16))
        assertEquals(TimeOfDayPeriod.EVENING, resolveTimeOfDayPeriod(17))
        assertEquals("Good evening", resolveGreetingTitle(19))
        assertEquals("Good evening", resolveGreetingTitle(23))
        assertTrue(resolveGreetingSubtitle(9).isNotBlank())
        assertTrue(resolveGreetingSubtitle(14).isNotBlank())
        assertTrue(resolveGreetingSubtitle(20).isNotBlank())
    }

    @Test
    fun routineBuilder_supportsTenMinuteMinimumAndExactTimeSync() = runTest {
        val tenMinResult = aiRepository.generateRoutine(
            RoutineGenerationRequest(
                routineName = "10-Min Quick Reset",
                goals = "Quick focus",
                startTime = "18:00",
                endTime = "18:10",
                preferredActivities = "Quick review",
                commitments = "",
                categories = listOf(ActivityCategory.STUDY),
                preferredDays = listOf("MON"),
                energyLevel = EnergyLevel.MODERATE,
                targetDurationMinutes = 10
            )
        ).getOrThrow()

        assertTrue(tenMinResult.data.activities.isNotEmpty())
        assertEquals(10, tenMinResult.data.totalDurationMinutes)
        assertTrue(
            validator.validateRoutine(
                tenMinResult.data.activities,
                maxAvailableMinutes = 10,
                windowStart = "18:00",
                windowEnd = "18:10"
            ) is ValidationResult.Valid
        )

        val parsed = parseBuilderTimeOrNull("18:00")!!
        val (s1, e1) = computeWindowFromDuration(parsed, 10)
        assertEquals("18:00", formatBuilderTime(s1))
        assertEquals("18:10", formatBuilderTime(e1))

        val (s2, e2) = computeWindowFromDuration(parsed, 5) // below minimum clamps to 10m
        assertEquals("18:00", formatBuilderTime(s2))
        assertEquals("18:10", formatBuilderTime(e2))
    }

    @Test
    fun authValidatorAndHasher_validateInputsAndVerifySaltedHashes() {
        assertTrue(AuthValidator.validateFullName("  ") != null)
        assertTrue(AuthValidator.validateFullName("A") != null)
        assertEquals(null, AuthValidator.validateFullName("Alex Rivera"))

        assertTrue(AuthValidator.validateEmail("bad-email") != null)
        assertEquals(null, AuthValidator.validateEmail("Alex.Rivera@example.com"))
        assertEquals("alex@example.com", AuthValidator.normalizeEmail("  Alex@Example.COM "))

        val weak = AuthValidator.inspectPassword("short")
        assertTrue(!weak.isValid)
        assertTrue(AuthValidator.validatePassword("onlyletters") != null)
        assertTrue(AuthValidator.validatePassword("12345678") != null)
        assertEquals(null, AuthValidator.validatePassword("Adaptify2026"))

        assertTrue(AuthValidator.validateConfirmPassword("Adaptify2026", "Mismatch1") != null)
        assertEquals(null, AuthValidator.validateConfirmPassword("Adaptify2026", "Adaptify2026"))

        val hashed1 = PasswordHasher.hashPassword("Adaptify2026")
        val hashed2 = PasswordHasher.hashPassword("Adaptify2026")
        assertTrue(hashed1.saltBase64 != hashed2.saltBase64)
        assertTrue(hashed1.hashBase64 != hashed2.hashBase64)
        assertTrue(PasswordHasher.verifyPassword("Adaptify2026", hashed1.saltBase64, hashed1.hashBase64))
        assertTrue(!PasswordHasher.verifyPassword("WrongPass1", hashed1.saltBase64, hashed1.hashBase64))
    }

    @Test
    fun homeRoutineAnalytics_computesTodayWeeklyTimeFitAndEnergy() {
        val today = LocalDate.of(2026, 12, 6)
        val activities = listOf(
            RoutineActivityEntity(
                id = 1, routineId = 1, versionType = "NORMAL", title = "Study",
                description = "", category = "STUDY", durationMinutes = 30, priority = "HIGH",
                startTime = "18:00", endTime = "18:30", instructions = "",
                status = CompletionStatus.COMPLETED_NORMAL.name
            ),
            RoutineActivityEntity(
                id = 2, routineId = 1, versionType = "NORMAL", title = "Stretch",
                description = "", category = "FITNESS", durationMinutes = 40, priority = "MEDIUM",
                startTime = "18:35", endTime = "19:15", instructions = "",
                status = CompletionStatus.PENDING.name
            )
        )
        val completions = listOf(
            ActivityCompletionEntity(
                routineId = 1, activityId = 1, activityTitle = "Study", category = "STUDY",
                versionType = "NORMAL", status = CompletionStatus.COMPLETED_NORMAL.name,
                plannedDurationMinutes = 30, actualDurationMinutes = 30,
                energyLevel = EnergyLevel.HIGH.name, scheduledTimeSlot = "EVENING",
                dateIso = today.toString()
            ),
            ActivityCompletionEntity(
                routineId = 1, activityId = 3, activityTitle = "Tidy", category = "HOUSEHOLD",
                versionType = "NORMAL", status = CompletionStatus.SKIPPED.name,
                plannedDurationMinutes = 15, actualDurationMinutes = 0,
                energyLevel = EnergyLevel.LOW.name, scheduledTimeSlot = "EVENING",
                dateIso = today.minusDays(1).toString()
            )
        )

        val analytics = computeHomeRoutineAnalytics(
            todayActivities = activities,
            allCompletions = completions,
            availableMinutes = 20, // 20m available for 40m remaining -> 50% time fit
            energyLevel = EnergyLevel.HIGH,
            today = today
        )
        assertEquals(50, analytics.todayCompletionPct)
        assertEquals(50, analytics.weeklyConsistencyPct)
        assertEquals(50, analytics.timeFitPct)
        assertEquals(95, analytics.energyReadinessPct)
    }

    @Test
    fun cryptoManager_encryptsDecryptsAndRejectsTamperedCiphertext() {
        val jvmKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val crypto = KeystoreCryptoManager(object : MasterKeyProvider {
            override fun getOrCreateKey(): SecretKey = jvmKey
        })
        val secretJson = """{"uid":"acc_1","token":"top_secret_value"}"""
        val encrypted1 = crypto.encryptString(secretJson)
        val encrypted2 = crypto.encryptString(secretJson)
        assertTrue(encrypted1 != encrypted2) // Randomized 12-byte IV per encryption
        assertEquals(secretJson, crypto.decryptString(encrypted1))
        assertEquals(secretJson, crypto.decryptString(encrypted2))

        // Flip a byte in the ciphertext/tag and confirm GCM authentication tag fails closed
        val raw = Base64.getDecoder().decode(encrypted1)
        raw[raw.lastIndex] = (raw.last().toInt() xor 0xFF).toByte()
        val tampered = Base64.getEncoder().encodeToString(raw)
        assertNull(crypto.decryptString(tampered))
    }

    @Test
    fun loginRateLimiter_enforcesProgressiveLockoutsAndResetsWindow() {
        val t0 = 1_000_000L
        var record = LoginRateLimiter.recordFailure(null, "user@example.com", t0)
        assertEquals(0L, LoginRateLimiter.remainingLockoutSeconds(record, t0))

        repeat(3) { idx ->
            record = LoginRateLimiter.recordFailure(record, "user@example.com", t0 + (idx + 1) * 1000L)
        }
        assertEquals(4, record.failedAttempts)
        assertEquals(0L, LoginRateLimiter.remainingLockoutSeconds(record, t0 + 5000L))

        // 5th attempt triggers 30s lockout
        record = LoginRateLimiter.recordFailure(record, "user@example.com", t0 + 6000L)
        assertEquals(30L, LoginRateLimiter.remainingLockoutSeconds(record, t0 + 6000L))

        // 6th attempt triggers 120s lockout; 7th triggers 300s lockout
        record = LoginRateLimiter.recordFailure(record, "user@example.com", t0 + 40_000L)
        assertEquals(120L, LoginRateLimiter.remainingLockoutSeconds(record, t0 + 40_000L))
        record = LoginRateLimiter.recordFailure(record, "user@example.com", t0 + 200_000L)
        assertEquals(300L, LoginRateLimiter.remainingLockoutSeconds(record, t0 + 200_000L))

        // Window expiration after >15 minutes resets attempt count cleanly
        val afterWindow = t0 + LoginRateLimiter.WINDOW_MS + 250_000L
        val resetRecord = LoginRateLimiter.recordFailure(record, "user@example.com", afterWindow)
        assertEquals(1, resetRecord.failedAttempts)
        assertEquals(0L, LoginRateLimiter.remainingLockoutSeconds(resetRecord, afterWindow))
    }

    @Test
    fun authValidatorAndSessionTimeout_enforceStrongInputsAndIdleExpiry() {
        assertTrue(AuthValidator.validateFullName("Alex<script>") != null)
        assertEquals("Clean Name", AuthValidator.sanitizeInput("  Clean\u0000\n Name  "))
        assertTrue(AuthValidator.validatePassword("lowercase123") != null)
        assertTrue(AuthValidator.validatePassword("UPPERCASE123") != null)
        assertTrue(AuthValidator.validatePassword("Password1") != null) // Blocked common password
        assertEquals(null, AuthValidator.validatePassword("Adaptify2026"))

        val baseMs = 5_000_000L
        val session = ActiveSessionRecord(
            sessionId = "sess_1",
            accountUid = "acc_1",
            tokenHash = "abc",
            deviceId = "dev_1",
            deviceName = "Pixel",
            createdAtMs = baseMs,
            lastActiveAtMs = baseMs,
            expiresAtMs = baseMs + AuthRepository.ABSOLUTE_SESSION_TTL_MS,
            rememberMe = true
        )
        assertFalse(AuthRepository.isSessionExpired(session, baseMs + 10L * 60L * 1000L))
        assertTrue(
            AuthRepository.isSessionExpired(
                session,
                baseMs + AuthRepository.SESSION_INACTIVITY_TIMEOUT_MS + 1000L
            )
        )
        val activeAtEnd = session.copy(lastActiveAtMs = baseMs + AuthRepository.ABSOLUTE_SESSION_TTL_MS + 500L)
        assertTrue(
            AuthRepository.isSessionExpired(
                activeAtEnd,
                baseMs + AuthRepository.ABSOLUTE_SESSION_TTL_MS + 1000L
            )
        )
    }

    @Test
    fun cloudMapper_enforcesRulesParityAndOmitsNullOrIdFields() {
        val prefs = UserPreferences(
            currentEnergyLevel = EnergyLevel.HIGH,
            defaultAvailableMinutes = 90,
            onboardingCompleted = true
        )
        val createUser = com.example.firebase.CloudMapper.toUserCreateMap(
            uid = "uid_123",
            displayName = "Gian",
            email = null,
            profile = null,
            prefs = prefs
        )
        assertFalse(createUser.containsKey("id"))
        assertFalse(createUser.containsKey("email"))
        assertEquals("uid_123", createUser["userId"])
        assertEquals("Gian", createUser["displayName"])
        assertTrue(createUser.containsKey("createdAt"))
        assertTrue(createUser.containsKey("updatedAt"))

        val updateUser = com.example.firebase.CloudMapper.toUserMutableMap(
            displayName = "Gian",
            email = "gian@example.com",
            profile = null,
            prefs = prefs
        )
        assertFalse(updateUser.containsKey("userId"))
        assertFalse(updateUser.containsKey("createdAt"))
        assertEquals("gian@example.com", updateUser["email"])

        val ruleMap = com.example.firebase.CloudMapper.toLifeRuleCreateMap(
            uid = "uid_123",
            rule = LifeRule(id = "r1", text = "No late workouts", isActive = true)
        )
        assertFalse(ruleMap.containsKey("id"))
        assertFalse(ruleMap.containsKey("isActive"))
        assertEquals(true, ruleMap["active"])
    }

    @Test
    fun upcomingDisplayMeta_staysStartingSoonBeforeUserStartsEvenDuringScheduledWindow() {
        val details = RoutineWithDetails(
            routine = RoutineEntity(
                id = 9,
                name = "Balanced Daily Flow",
                goal = "Stay steady",
                startTime = "18:00",
                endTime = "18:15",
                preferredDaysCsv = "MON,TUE,WED,THU,FRI",
                isActiveToday = true
            ),
            versions = emptyList(),
            activities = listOf(
                RoutineActivityEntity(
                    id = 11, routineId = 9, versionType = "NORMAL", title = "Focused Review",
                    description = "", category = "WORK", durationMinutes = 15, priority = "HIGH",
                    startTime = "18:00", endTime = "18:15", instructions = "",
                    status = CompletionStatus.PENDING.name
                )
            )
        )

        val beforeStart = PersonalizedRoutineRecommender.resolveUpcomingDisplayMeta(
            details = details,
            nowDate = LocalDate.of(2026, 12, 2),
            nowTime = LocalTime.of(18, 5),
            isSessionStarted = false
        )
        assertEquals("Starting Soon", beforeStart.statusLabel)

        val afterStart = PersonalizedRoutineRecommender.resolveUpcomingDisplayMeta(
            details = details,
            nowDate = LocalDate.of(2026, 12, 2),
            nowTime = LocalTime.of(15, 35),
            isSessionStarted = true
        )
        assertEquals("In Progress", afterStart.statusLabel)
    }

    @Test
    fun routineTimerState_computesEpochCountdownPauseAndExpiration() {
        val startMs = 1_000_000L
        val endMs = startMs + 15 * 60 * 1000L
        val running = RoutineTimerState(
            timerKey = "activity_1",
            activityId = 1L,
            routineId = 9L,
            routineName = "Balanced Daily Flow",
            activityTitle = "Focused Review",
            totalSeconds = 900,
            endEpochMillis = endMs,
            pausedRemainingSeconds = 900,
            isRunning = true,
            isCompleted = false,
            completionNotifiedAtMs = 0L
        )
        assertEquals("15:00", RoutineTimerManager.formatTimer(running.computeRemainingSeconds(startMs)))
        assertEquals("14:59", RoutineTimerManager.formatTimer(running.computeRemainingSeconds(startMs + 1000L)))
        assertFalse(running.isExpiredNow(startMs + 899_000L))
        assertTrue(running.isExpiredNow(endMs))

        val paused = running.copy(
            isRunning = false,
            endEpochMillis = 0L,
            pausedRemainingSeconds = 842
        )
        assertEquals(842, paused.computeRemainingSeconds(startMs + 500_000L))
        assertFalse(paused.isExpiredNow(startMs + 2_000_000L))
    }

    @Test
    fun validator_rejectsTimeSpanMismatchAndHallucinatedAdaptiveOutputs() {
        val mismatchedSpan = listOf(
            AiActivityDto(
                title = "Deep Study",
                description = "Read chapters",
                category = "STUDY",
                durationMinutes = 30,
                priority = "HIGH",
                startTime = "18:00",
                endTime = "18:20", // 20m span != 30m durationMinutes
                instructions = "Read carefully"
            )
        )
        val routineValidation = validator.validateRoutine(mismatchedSpan, maxAvailableMinutes = 60)
        assertTrue(routineValidation is ValidationResult.Invalid)
        assertTrue((routineValidation as ValidationResult.Invalid).errors.any {
            it.contains("does not match durationMinutes", ignoreCase = true)
        })

        val badRescue = PriorityRescueResponse(
            availableMinutes = 25,
            headline = "Focus",
            selectedTasks = listOf(
                PriorityRescueItemDto(
                    activityId = 999L, // Ungrounded ID
                    title = "Invented Task",
                    durationMinutes = 30, // Exceeds 25m budget
                    whyItMatters = "Matters",
                    timeAllocation = "30m",
                    instructions = "Do it",
                    category = "STUDY",
                    priority = "HIGH"
                )
            ),
            summary = "Summary"
        )
        val rescueValidation = validator.validatePriorityRescue(
            response = badRescue,
            requestedAvailableMinutes = 25,
            validActivityIds = setOf(10L, 11L)
        )
        assertTrue(rescueValidation is ValidationResult.Invalid)
        val rescueErrors = (rescueValidation as ValidationResult.Invalid).errors
        assertTrue(rescueErrors.any { it.contains("unknown activity ID", ignoreCase = true) })
        assertTrue(rescueErrors.any { it.contains("exceeds available time", ignoreCase = true) })

        val badWhatToDo = WhatToDoResponse(
            freeMinutes = 15,
            preference = "Creative",
            suggestions = listOf(
                WhatToDoSuggestionDto("Idea 1", 25, "PERSONAL", "Fun", "Start"),
                WhatToDoSuggestionDto("Idea 1", 10, "PERSONAL", "Dup", "Start")
            )
        )
        assertTrue(validator.validateWhatToDo(badWhatToDo, freeMinutes = 15) is ValidationResult.Invalid)

        val badSwap = SmartSwapResponse(
            originalTitle = "Run",
            suggestions = listOf(
                SwapSuggestionDto("Walk", "Desc", "FITNESS", 40, "Walk", "Easy")
            )
        )
        assertTrue(validator.validateSmartSwap(badSwap, maxMinutes = 15) is ValidationResult.Invalid)

        assertTrue(
            validator.validateRoutineDnaAdvice(
                RoutineDnaAdviceResponse("Headline", emptyList())
            ) is ValidationResult.Invalid
        )
        assertTrue(
            validator.validateBreakActivity(
                BreakActivitySuggestionResponse("Music", "Calm", "5 min", "Desc", emptyList(), "Music")
            ) is ValidationResult.Invalid
        )
        assertTrue(validator.validateSketchPrompt(SketchPromptResponse("", "Tip")) is ValidationResult.Invalid)
        assertTrue(validator.validateDiscoverItem(DiscoverItemResponse("Title", "", "Expl")) is ValidationResult.Invalid)
        assertTrue(validator.validateDareItem(DareItemResponse("Dare", "Do it", 45, "Easy")) is ValidationResult.Invalid)
    }

    @Test
    fun sampleAiRepository_rejectsEmptyRescueCombinesCustomAndClampsLateNightSchedule() = runTest {
        val emptyRescue = aiRepository.generatePriorityRescue(
            availableMinutes = 20,
            customTasksText = "   ",
            activities = emptyList()
        )
        assertTrue(emptyRescue.isFailure)

        val pending = listOf(
            RoutineActivityEntity(
                id = 21L,
                routineId = 2L,
                title = "Finish Lab Report",
                description = "",
                category = "STUDY",
                durationMinutes = 25,
                priority = "HIGH",
                startTime = "23:45",
                endTime = "23:59",
                instructions = "Complete conclusion",
                sortOrder = 0
            )
        )
        val combined = aiRepository.generatePriorityRescue(
            availableMinutes = 35,
            customTasksText = "Reply to advisor email",
            activities = pending
        ).getOrThrow().data
        assertEquals(2, combined.selectedTasks.size)
        assertTrue(combined.selectedTasks.any { it.activityId == 21L })
        assertTrue(combined.selectedTasks.any { it.title == "Reply to advisor email" && it.activityId == null })
        assertTrue(combined.selectedTasks.sumOf { it.durationMinutes } <= 35)

        val lateNightAdjusted = aiRepository.adjustRoutine(
            routineName = "Late Flow",
            reason = AdjustmentReason.RUNNING_LATE,
            remainingMinutes = 40,
            energyLevel = EnergyLevel.MODERATE,
            startTime = "23:45",
            activities = pending
        ).getOrThrow().data
        assertTrue(validator.validateRoutine(lateNightAdjusted.adjustedActivities, 40) is ValidationResult.Valid)
    }

    @Test
    fun activeTimedActivity_computesEpochCountdownAndFreezesOnPause() {
        val t0 = 2_000_000L
        val running = ActiveTimedActivity(
            title = "Priority Sprint",
            totalMinutes = 10,
            remainingSeconds = 600,
            isRunning = true,
            endEpochMillis = t0 + 600_000L
        )
        assertEquals(600, running.computeRemainingSeconds(t0))
        assertEquals(585, running.computeRemainingSeconds(t0 + 15_000L))
        assertEquals(0, running.computeRemainingSeconds(t0 + 605_000L))

        val paused = running.copy(
            isRunning = false,
            remainingSeconds = 412,
            endEpochMillis = 0L
        )
        assertEquals(412, paused.computeRemainingSeconds(t0 + 900_000L))
    }

    @Test
    fun minimumEffort_generatesCondensedValidStepsForActiveTimer() = runTest {
        val normalActivities = listOf(
            RoutineActivityEntity(
                id = 1L,
                routineId = 4L,
                title = "Deep Study Session",
                description = "Chapter review",
                category = "STUDY",
                durationMinutes = 45,
                priority = "HIGH",
                startTime = "18:00",
                endTime = "18:45",
                instructions = "Review slides",
                sortOrder = 0
            ),
            RoutineActivityEntity(
                id = 2L,
                routineId = 4L,
                title = "Strength Workout",
                description = "Bodyweight circuit",
                category = "FITNESS",
                durationMinutes = 30,
                priority = "MEDIUM",
                startTime = "18:50",
                endTime = "19:20",
                instructions = "3 sets",
                sortOrder = 1
            )
        )

        val minimum = aiRepository.generateMinimumEffort(
            routineName = "Evening Recharge",
            energyLevel = EnergyLevel.VERY_LOW,
            activities = normalActivities
        ).getOrThrow().data

        assertTrue(minimum.activities.isNotEmpty())
        assertTrue(minimum.totalDurationMinutes in 5..35)
        assertTrue(minimum.activities.all { it.durationMinutes >= 1 })
        assertTrue(minimum.encouragement.isNotBlank())
    }
}
