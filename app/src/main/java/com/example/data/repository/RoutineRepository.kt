package com.example.data.repository

import com.example.data.local.dao.AdjustmentHistoryDao
import com.example.data.local.dao.CompletionDao
import com.example.data.local.dao.DailyRealityCheckDao
import com.example.data.local.dao.ExperimentDao
import com.example.data.local.dao.ExperimentWithResults
import com.example.data.local.dao.RoutineDao
import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.entity.ActivityCompletionEntity
import com.example.data.local.entity.DailyRealityCheckEntity
import com.example.data.local.entity.ExperimentResultEntity
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.RoutineAdjustmentHistoryEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.local.entity.RoutineExperimentEntity
import com.example.data.local.entity.RoutineVersionEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.model.ExperimentStatus
import com.example.domain.model.RoutineVersionType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

data class WorkspaceDataSnapshot(
    val profile: UserProfileEntity? = null,
    val routines: List<RoutineWithDetails> = emptyList(),
    val completions: List<ActivityCompletionEntity> = emptyList(),
    val adjustmentHistory: List<RoutineAdjustmentHistoryEntity> = emptyList(),
    val experiments: List<ExperimentWithResults> = emptyList(),
    val realityChecks: List<DailyRealityCheckEntity> = emptyList()
)

data class MigrationSummary(
    val routineCount: Int,
    val completedActivitiesCount: Int
)

class RoutineRepository(
    private val userProfileDao: UserProfileDao,
    private val routineDao: RoutineDao,
    private val completionDao: CompletionDao,
    private val adjustmentHistoryDao: AdjustmentHistoryDao,
    private val experimentDao: ExperimentDao,
    private val realityCheckDao: DailyRealityCheckDao
) {
    val profileFlow: Flow<UserProfileEntity?> = userProfileDao.observeProfile()
    val allRoutinesFlow: Flow<List<RoutineWithDetails>> = routineDao.observeAllRoutinesWithDetails()
    val activeRoutineFlow: Flow<RoutineWithDetails?> = routineDao.observeActiveRoutineWithDetails()
    val completionsFlow: Flow<List<ActivityCompletionEntity>> = completionDao.observeAllCompletions()
    val adjustmentHistoryFlow: Flow<List<RoutineAdjustmentHistoryEntity>> = adjustmentHistoryDao.observeHistory()
    val experimentsFlow: Flow<List<ExperimentWithResults>> = experimentDao.observeExperimentsWithResults()
    val realityChecksFlow: Flow<List<DailyRealityCheckEntity>> = realityCheckDao.observeRealityChecks()

    fun observeRoutine(routineId: Long): Flow<RoutineWithDetails?> =
        routineDao.observeRoutineWithDetails(routineId)

    suspend fun getActiveRoutineOnce(): RoutineWithDetails? =
        routineDao.getActiveRoutineWithDetailsOnce()

    suspend fun getRoutineOnce(routineId: Long): RoutineWithDetails? =
        routineDao.getRoutineWithDetailsOnce(routineId)

    suspend fun saveProfile(profile: UserProfileEntity) {
        userProfileDao.upsertProfile(profile)
    }

    suspend fun ensureSeeded() {
        if (userProfileDao.getProfileOnce() == null) {
            userProfileDao.upsertProfile(
                UserProfileEntity(
                    id = 1,
                    displayName = "Guest",
                    primaryGoal = "Stay consistent with study, movement, and rest without burnout",
                    preferredStartTime = "18:00",
                    preferredEndTime = "21:30",
                    defaultEnergyLevel = EnergyLevel.MODERATE.name
                )
            )
        }

        if (routineDao.countRoutines() == 0) {
            seedStarterRoutines()
        }

        if (experimentDao.countExperiments() == 0) {
            seedStarterExperiment()
        }
    }

    private suspend fun seedStarterRoutines() {
        // Starter Routine 1: Evening Study & Reset (Active Today)
        val studyId = routineDao.insertRoutine(
            RoutineEntity(
                name = "Evening Study & Reset",
                goal = "Make steady progress on coursework, move your body, and wind down calmly",
                startTime = "18:00",
                endTime = "20:45",
                preferredDaysCsv = "MON,TUE,WED,THU,FRI",
                activeVersionType = RoutineVersionType.NORMAL.name,
                isActiveToday = true
            )
        )

        routineDao.insertVersions(
            listOf(
                RoutineVersionEntity(
                    routineId = studyId,
                    versionType = RoutineVersionType.NORMAL.name,
                    label = "Normal Flow",
                    summary = "Balanced study blocks, 30-min movement, and evening reset.",
                    totalDurationMinutes = 140
                ),
                RoutineVersionEntity(
                    routineId = studyId,
                    versionType = RoutineVersionType.SHORTER.name,
                    label = "Shorter Flow",
                    summary = "Focused 75-minute compact routine when arriving home late.",
                    totalDurationMinutes = 75
                ),
                RoutineVersionEntity(
                    routineId = studyId,
                    versionType = RoutineVersionType.MINIMUM.name,
                    label = "Minimum Effort",
                    summary = "Gentle 25-minute essentials so progress continues without pressure.",
                    totalDurationMinutes = 25
                )
            )
        )

        val starterActivities = listOf(
            // NORMAL
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.NORMAL.name,
                title = "Review Lesson Notes", description = "Revisit today's key concepts and highlight questions.",
                category = "STUDY", durationMinutes = 20, priority = "HIGH",
                startTime = "18:00", endTime = "18:20",
                instructions = "Skim headings and write 3 summary bullets.", sortOrder = 0
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.NORMAL.name,
                title = "Assignment Deep Focus", description = "Work through the highest-priority assignment section.",
                category = "STUDY", durationMinutes = 50, priority = "HIGH",
                startTime = "18:25", endTime = "19:15",
                instructions = "Silence non-urgent notifications and complete one milestone.", sortOrder = 1
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.NORMAL.name,
                title = "Beginner Strength & Mobility", description = "Light bodyweight circuit to release desk tension.",
                category = "FITNESS", durationMinutes = 30, priority = "MEDIUM",
                startTime = "19:25", endTime = "19:55",
                instructions = "Warm up 5 min, 2 gentle rounds of squats, wall pushups, and stretch.", sortOrder = 2
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.NORMAL.name,
                title = "10-Min Room Reset", description = "Clear desk and prep tomorrow's essentials.",
                category = "HOUSEHOLD", durationMinutes = 15, priority = "LOW",
                startTime = "20:00", endTime = "20:15",
                instructions = "Clear desk surface and pack bag for tomorrow.", sortOrder = 3
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.NORMAL.name,
                title = "Calm Wind-Down Reading", description = "Screen-free reading or breathing before sleep.",
                category = "RELAXATION", durationMinutes = 25, priority = "MEDIUM",
                startTime = "20:20", endTime = "20:45",
                instructions = "Read 8-10 pages with dim lighting.", sortOrder = 4
            ),

            // SHORTER
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.SHORTER.name,
                title = "Quick Concept Review", description = "Focus strictly on core definitions and formulas.",
                category = "STUDY", durationMinutes = 15, priority = "HIGH",
                startTime = "18:00", endTime = "18:15",
                instructions = "Review your top 3 flashcards or highlights.", sortOrder = 0
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.SHORTER.name,
                title = "Focused Assignment Sprint", description = "Complete one concrete deliverable.",
                category = "STUDY", durationMinutes = 30, priority = "HIGH",
                startTime = "18:20", endTime = "18:50",
                instructions = "Pick the smallest sub-task and finish it cleanly.", sortOrder = 1
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.SHORTER.name,
                title = "15-Min Energizing Stretch", description = "Short mobility flow to refresh posture.",
                category = "FITNESS", durationMinutes = 15, priority = "MEDIUM",
                startTime = "18:55", endTime = "19:10",
                instructions = "Neck, shoulder, and hip mobility stretches.", sortOrder = 2
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.SHORTER.name,
                title = "Evening Wind-Down", description = "Brief breathwork & tomorrow prep.",
                category = "RELAXATION", durationMinutes = 15, priority = "MEDIUM",
                startTime = "19:15", endTime = "19:30",
                instructions = "Write one win from today and rest.", sortOrder = 3
            ),

            // MINIMUM
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.MINIMUM.name,
                title = "5-Min Key Notes Glance", description = "Keep study momentum alive with zero overwhelm.",
                category = "STUDY", durationMinutes = 10, priority = "HIGH",
                startTime = "18:00", endTime = "18:10",
                instructions = "Open notes, read one summary page, and close.", sortOrder = 0
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.MINIMUM.name,
                title = "5-Min Gentle Movement", description = "Stand, stretch, and take deep breaths.",
                category = "FITNESS", durationMinutes = 5, priority = "MEDIUM",
                startTime = "18:15", endTime = "18:20",
                instructions = "Slow shoulder rolls and 5 minutes of gentle walking or stretching.", sortOrder = 1
            ),
            RoutineActivityEntity(
                routineId = studyId, versionType = RoutineVersionType.MINIMUM.name,
                title = "3-Page Calm Reading", description = "Gentle signal that your day is complete.",
                category = "RELAXATION", durationMinutes = 10, priority = "MEDIUM",
                startTime = "18:25", endTime = "18:35",
                instructions = "Read 3 pages or do 3 minutes of calm breathing.", sortOrder = 2
            )
        )
        routineDao.insertActivities(starterActivities)

        // Starter Routine 2: Morning Productivity Launch
        val morningId = routineDao.insertRoutine(
            RoutineEntity(
                name = "Morning Focus Launch",
                goal = "Start workdays energized with clear priorities before meetings",
                startTime = "07:30",
                endTime = "09:00",
                preferredDaysCsv = "MON,TUE,WED,THU,FRI",
                activeVersionType = RoutineVersionType.NORMAL.name,
                isActiveToday = false
            )
        )
        routineDao.insertVersions(
            listOf(
                RoutineVersionEntity(
                    routineId = morningId, versionType = RoutineVersionType.NORMAL.name,
                    label = "Normal Flow", summary = "Hydration, brisk walk, and top-priority work block.",
                    totalDurationMinutes = 80
                ),
                RoutineVersionEntity(
                    routineId = morningId, versionType = RoutineVersionType.SHORTER.name,
                    label = "Shorter Flow", summary = "45-minute focused start for busy mornings.",
                    totalDurationMinutes = 45
                ),
                RoutineVersionEntity(
                    routineId = morningId, versionType = RoutineVersionType.MINIMUM.name,
                    label = "Minimum Effort", summary = "15-minute gentle launch.",
                    totalDurationMinutes = 15
                )
            )
        )
        routineDao.insertActivities(
            listOf(
                RoutineActivityEntity(
                    routineId = morningId, versionType = RoutineVersionType.NORMAL.name,
                    title = "Hydrate & Sunlight", description = "Drink water and step near natural light.",
                    category = "PERSONAL", durationMinutes = 15, priority = "HIGH",
                    startTime = "07:30", endTime = "07:45",
                    instructions = "One glass of water and 5 minutes of daylight.", sortOrder = 0
                ),
                RoutineActivityEntity(
                    routineId = morningId, versionType = RoutineVersionType.NORMAL.name,
                    title = "Brisk Morning Walk", description = "Wake up your body gently.",
                    category = "FITNESS", durationMinutes = 20, priority = "MEDIUM",
                    startTime = "07:50", endTime = "08:10",
                    instructions = "Comfortable pace outdoors or indoor marching.", sortOrder = 1
                ),
                RoutineActivityEntity(
                    routineId = morningId, versionType = RoutineVersionType.NORMAL.name,
                    title = "Top-1 Priority Sprint", description = "Tackle your most meaningful task first.",
                    category = "WORK", durationMinutes = 45, priority = "HIGH",
                    startTime = "08:15", endTime = "09:00",
                    instructions = "Define a single finish line before opening email.", sortOrder = 2
                ),
                RoutineActivityEntity(
                    routineId = morningId, versionType = RoutineVersionType.SHORTER.name,
                    title = "Hydrate & Top-3 Plan", description = "Set 3 gentle priorities for today.",
                    category = "PERSONAL", durationMinutes = 15, priority = "HIGH",
                    startTime = "07:30", endTime = "07:45",
                    instructions = "Write down only 3 realistic outcomes.", sortOrder = 0
                ),
                RoutineActivityEntity(
                    routineId = morningId, versionType = RoutineVersionType.SHORTER.name,
                    title = "Focused Work Block", description = "30 minutes on your top task.",
                    category = "WORK", durationMinutes = 30, priority = "HIGH",
                    startTime = "07:50", endTime = "08:20",
                    instructions = "Single-task for 30 minutes.", sortOrder = 1
                ),
                RoutineActivityEntity(
                    routineId = morningId, versionType = RoutineVersionType.MINIMUM.name,
                    title = "5-Min Water & Intention", description = "Pick one realistic win for today.",
                    category = "PERSONAL", durationMinutes = 5, priority = "HIGH",
                    startTime = "07:30", endTime = "07:35",
                    instructions = "Hydrate and pick 1 focus item.", sortOrder = 0
                ),
                RoutineActivityEntity(
                    routineId = morningId, versionType = RoutineVersionType.MINIMUM.name,
                    title = "10-Min First Step", description = "Just begin your main task for 10 minutes.",
                    category = "WORK", durationMinutes = 10, priority = "HIGH",
                    startTime = "07:40", endTime = "07:50",
                    instructions = "Open the document and write a rough outline.", sortOrder = 1
                )
            )
        )
    }

    private suspend fun seedStarterExperiment() {
        experimentDao.insertExperiment(
            RoutineExperimentEntity(
                title = "Morning Study vs Evening Study",
                hypothesis = "Testing whether studying earlier in the day leads to higher completion and steadier energy.",
                versionALabel = "Morning (7:00 AM - 8:00 AM)",
                versionBLabel = "Evening (8:00 PM - 9:00 PM)",
                currentActiveVersion = "A",
                status = ExperimentStatus.ACTIVE.name,
                targetDays = 7
            )
        )
    }

    suspend fun createOrUpdateRoutineWithVersions(
        routine: RoutineEntity,
        normalActivities: List<RoutineActivityEntity>,
        shorterActivities: List<RoutineActivityEntity>,
        minimumActivities: List<RoutineActivityEntity>,
        normalSummary: String,
        shorterSummary: String,
        minimumSummary: String,
        setAsActiveToday: Boolean = true
    ): Long {
        val routineId = routineDao.insertRoutine(routine.copy(isActiveToday = setAsActiveToday))
        if (setAsActiveToday) {
            routineDao.setActiveTodayRoutine(routineId)
        }

        val versions = listOf(
            RoutineVersionEntity(
                routineId = routineId,
                versionType = RoutineVersionType.NORMAL.name,
                label = "Normal Flow",
                summary = normalSummary,
                totalDurationMinutes = normalActivities.sumOf { it.durationMinutes }
            ),
            RoutineVersionEntity(
                routineId = routineId,
                versionType = RoutineVersionType.SHORTER.name,
                label = "Shorter Flow",
                summary = shorterSummary,
                totalDurationMinutes = shorterActivities.sumOf { it.durationMinutes }
            ),
            RoutineVersionEntity(
                routineId = routineId,
                versionType = RoutineVersionType.MINIMUM.name,
                label = "Minimum Effort",
                summary = minimumSummary,
                totalDurationMinutes = minimumActivities.sumOf { it.durationMinutes }
            )
        )
        routineDao.insertVersions(versions)

        val allActs = normalActivities.mapIndexed { idx, a ->
            a.copy(routineId = routineId, versionType = RoutineVersionType.NORMAL.name, sortOrder = idx)
        } + shorterActivities.mapIndexed { idx, a ->
            a.copy(routineId = routineId, versionType = RoutineVersionType.SHORTER.name, sortOrder = idx)
        } + minimumActivities.mapIndexed { idx, a ->
            a.copy(routineId = routineId, versionType = RoutineVersionType.MINIMUM.name, sortOrder = idx)
        }
        routineDao.insertActivities(allActs)
        return routineId
    }

    suspend fun setActiveToday(routineId: Long) {
        routineDao.setActiveTodayRoutine(routineId)
    }

    suspend fun switchRoutineVersion(routineId: Long, versionType: RoutineVersionType) {
        routineDao.updateActiveVersion(routineId, versionType.name)
    }

    suspend fun updateRoutineMeta(
        routineId: Long,
        name: String,
        goal: String,
        startTime: String,
        endTime: String
    ) {
        val current = routineDao.getRoutineWithDetailsOnce(routineId)?.routine ?: return
        val cleanName = name.trim().ifBlank { current.name }
        val cleanGoal = goal.trim().ifBlank { current.goal }
        val cleanStart = startTime.trim().takeIf { runCatching { LocalTime.parse(it) }.isSuccess } ?: current.startTime
        val cleanEnd = endTime.trim().takeIf { runCatching { LocalTime.parse(it) }.isSuccess } ?: current.endTime
        routineDao.updateRoutine(
            current.copy(
                name = cleanName,
                goal = cleanGoal,
                startTime = cleanStart,
                endTime = cleanEnd,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateActivityStatus(
        activity: RoutineActivityEntity,
        newStatus: CompletionStatus,
        energyLevel: EnergyLevel,
        actualDurationMinutes: Int = activity.durationMinutes
    ) {
        routineDao.updateActivity(activity.copy(status = newStatus.name))
        val today = LocalDate.now().toString()
        completionDao.deleteCompletionForActivityToday(activity.id, today)

        if (newStatus != CompletionStatus.PENDING) {
            completionDao.insertCompletion(
                ActivityCompletionEntity(
                    routineId = activity.routineId,
                    activityId = activity.id,
                    activityTitle = activity.title,
                    category = activity.category,
                    versionType = activity.versionType,
                    status = newStatus.name,
                    plannedDurationMinutes = activity.durationMinutes,
                    actualDurationMinutes = if (newStatus == CompletionStatus.SKIPPED) 0 else actualDurationMinutes,
                    energyLevel = energyLevel.name,
                    scheduledTimeSlot = timeSlotFor(activity.startTime),
                    dateIso = today
                )
            )
        }
    }

    suspend fun updateActivity(activity: RoutineActivityEntity) {
        routineDao.updateActivity(activity)
        recalculateVersionDuration(activity.routineId, activity.versionType)
    }

    suspend fun addActivity(activity: RoutineActivityEntity) {
        routineDao.insertActivity(activity)
        recalculateVersionDuration(activity.routineId, activity.versionType)
    }

    suspend fun deleteActivity(activity: RoutineActivityEntity) {
        routineDao.deleteActivityById(activity.id)
        recalculateVersionDuration(activity.routineId, activity.versionType)
    }

    suspend fun moveActivity(routineId: Long, versionType: String, activityId: Long, moveUp: Boolean) {
        val details = routineDao.getRoutineWithDetailsOnce(routineId) ?: return
        val list = details.activities
            .filter { it.versionType == versionType }
            .sortedBy { it.sortOrder }
            .toMutableList()
        val index = list.indexOfFirst { it.id == activityId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in list.indices) return

        val swapped = list[index]
        list[index] = list[targetIndex]
        list[targetIndex] = swapped

        // Recalculate sequential times cleanly from the first activity's start time
        var cursor = parseTimeOrDefault(list.first().startTime, LocalTime.of(18, 0))
        list.forEachIndexed { idx, item ->
            val startStr = formatTime(cursor)
            val end = cursor.plusMinutes(item.durationMinutes.toLong())
            val endStr = formatTime(end)
            routineDao.updateActivity(
                item.copy(
                    sortOrder = idx,
                    startTime = startStr,
                    endTime = endStr
                )
            )
            cursor = end.plusMinutes(5)
        }
    }

    suspend fun replaceVersionActivities(
        routineId: Long,
        versionType: RoutineVersionType,
        summary: String,
        newActivities: List<RoutineActivityEntity>
    ) {
        routineDao.deleteActivitiesForVersion(routineId, versionType.name)
        routineDao.deleteVersion(routineId, versionType.name)
        routineDao.insertVersions(
            listOf(
                RoutineVersionEntity(
                    routineId = routineId,
                    versionType = versionType.name,
                    label = versionType.label,
                    summary = summary,
                    totalDurationMinutes = newActivities.sumOf { it.durationMinutes }
                )
            )
        )
        routineDao.insertActivities(
            newActivities.mapIndexed { idx, item ->
                item.copy(
                    id = 0,
                    routineId = routineId,
                    versionType = versionType.name,
                    sortOrder = idx
                )
            }
        )
        routineDao.updateActiveVersion(routineId, versionType.name)
    }

    suspend fun resetTodayRoutineStatuses(routineId: Long, versionType: RoutineVersionType) {
        routineDao.resetActivityStatuses(routineId, versionType.name)
    }

    suspend fun deleteRoutine(routineId: Long) {
        routineDao.deleteRoutine(routineId)
        val remaining = routineDao.getRoutineWithDetailsOnce(routineId)
        if (remaining == null && routineDao.getActiveRoutineWithDetailsOnce() == null) {
            routineDao.getAllRoutinesWithDetailsOnce()
                .firstOrNull()
                ?.routine
                ?.id
                ?.let { nextActiveId ->
                    routineDao.setActiveTodayRoutine(nextActiveId)
                }
        }
    }

    suspend fun recordAdjustment(history: RoutineAdjustmentHistoryEntity) {
        adjustmentHistoryDao.insertHistory(history)
    }

    suspend fun saveRealityCheck(mood: String, energy: String, reflection: String) {
        realityCheckDao.upsertRealityCheck(
            DailyRealityCheckEntity(
                dateIso = LocalDate.now().toString(),
                mood = mood,
                energyRealized = energy,
                reflectionText = reflection
            )
        )
    }

    suspend fun createExperiment(
        title: String,
        hypothesis: String,
        versionALabel: String,
        versionBLabel: String
    ) {
        experimentDao.insertExperiment(
            RoutineExperimentEntity(
                title = title,
                hypothesis = hypothesis,
                versionALabel = versionALabel,
                versionBLabel = versionBLabel,
                currentActiveVersion = "A",
                status = ExperimentStatus.ACTIVE.name,
                targetDays = 7
            )
        )
    }

    suspend fun updateExperimentStatus(experiment: RoutineExperimentEntity, status: ExperimentStatus) {
        experimentDao.updateExperiment(
            experiment.copy(
                status = status.name,
                completedAt = if (status == ExperimentStatus.COMPLETED) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun switchExperimentActiveVersion(experiment: RoutineExperimentEntity, version: String) {
        experimentDao.updateExperiment(experiment.copy(currentActiveVersion = version))
    }

    suspend fun logExperimentResult(
        experimentId: Long,
        versionChoice: String,
        completed: Boolean,
        energyAfter: EnergyLevel,
        notes: String
    ) {
        experimentDao.insertResult(
            ExperimentResultEntity(
                experimentId = experimentId,
                versionChoice = versionChoice,
                dateIso = LocalDate.now().toString(),
                completed = completed,
                energyAfter = energyAfter.name,
                notes = notes
            )
        )
    }

    private suspend fun recalculateVersionDuration(routineId: Long, versionType: String) {
        val details = routineDao.getRoutineWithDetailsOnce(routineId) ?: return
        val total = details.activities.filter { it.versionType == versionType }.sumOf { it.durationMinutes }
        val existingVersion = details.versions.firstOrNull { it.versionType == versionType }
        if (existingVersion != null) {
            routineDao.insertVersions(listOf(existingVersion.copy(totalDurationMinutes = total)))
        }
    }

    private fun timeSlotFor(startTime: String): String {
        val hour = startTime.substringBefore(":").toIntOrNull() ?: 12
        return when {
            hour < 12 -> "MORNING"
            hour < 17 -> "AFTERNOON"
            else -> "EVENING"
        }
    }

    private fun parseTimeOrDefault(timeStr: String, fallback: LocalTime): LocalTime {
        return try {
            val parts = timeStr.split(":")
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        } catch (_: Exception) {
            fallback
        }
    }

    private fun formatTime(time: LocalTime): String =
        "%02d:%02d".format(time.hour, time.minute)

    suspend fun exportWorkspaceSnapshot(): WorkspaceDataSnapshot {
        return WorkspaceDataSnapshot(
            profile = userProfileDao.getProfileOnce(),
            routines = routineDao.getAllRoutinesWithDetailsOnce(),
            completions = completionDao.getAllCompletionsOnce(),
            adjustmentHistory = adjustmentHistoryDao.getAllHistoryOnce(),
            experiments = experimentDao.getAllExperimentsWithResultsOnce(),
            realityChecks = realityCheckDao.getAllRealityChecksOnce()
        )
    }

    suspend fun restoreWorkspaceSnapshot(snapshot: WorkspaceDataSnapshot) {
        routineDao.deleteAllRoutines()
        completionDao.deleteAllCompletions()
        adjustmentHistoryDao.deleteAllHistory()
        experimentDao.deleteAllExperiments()
        realityCheckDao.deleteAllRealityChecks()
        userProfileDao.clearProfile()

        snapshot.profile?.let { userProfileDao.upsertProfile(it) }

        snapshot.routines.forEach { details ->
            val insertedId = routineDao.insertRoutine(details.routine)
            val versions = details.versions.map { it.copy(routineId = insertedId) }
            val activities = details.activities.map { it.copy(routineId = insertedId) }
            if (versions.isNotEmpty()) routineDao.insertVersions(versions)
            if (activities.isNotEmpty()) routineDao.insertActivities(activities)
        }

        snapshot.completions.forEach { completionDao.insertCompletion(it) }
        snapshot.adjustmentHistory.forEach { adjustmentHistoryDao.insertHistory(it) }
        snapshot.experiments.forEach { expWithResults ->
            val expId = experimentDao.insertExperiment(expWithResults.experiment)
            expWithResults.results.forEach { res ->
                experimentDao.insertResult(res.copy(experimentId = expId))
            }
        }
        snapshot.realityChecks.forEach { realityCheckDao.upsertRealityCheck(it) }
    }

    suspend fun migrateGuestWorkspaceToAccount(fullName: String): MigrationSummary {
        ensureSeeded()
        val existingProfile = userProfileDao.getProfileOnce()
        val cleanName = fullName.trim().ifBlank { existingProfile?.displayName ?: "Friend" }
        userProfileDao.upsertProfile(
            UserProfileEntity(
                id = 1,
                displayName = cleanName,
                primaryGoal = existingProfile?.primaryGoal
                    ?: "Stay consistent with study, movement, and rest without burnout",
                preferredStartTime = existingProfile?.preferredStartTime ?: "18:00",
                preferredEndTime = existingProfile?.preferredEndTime ?: "21:30",
                defaultEnergyLevel = existingProfile?.defaultEnergyLevel ?: EnergyLevel.MODERATE.name,
                createdAt = existingProfile?.createdAt ?: System.currentTimeMillis()
            )
        )
        val allRoutines = routineDao.getAllRoutinesWithDetailsOnce()
        val completedCount = allRoutines.sumOf { details ->
            details.activities.count { CompletionStatus.fromString(it.status).isDone }
        }
        return MigrationSummary(
            routineCount = allRoutines.size,
            completedActivitiesCount = completedCount
        )
    }

    suspend fun clearAllWorkspaceData(reseedGuestDefaults: Boolean) {
        routineDao.deleteAllRoutines()
        completionDao.deleteAllCompletions()
        adjustmentHistoryDao.deleteAllHistory()
        experimentDao.deleteAllExperiments()
        realityCheckDao.deleteAllRealityChecks()
        userProfileDao.clearProfile()
        if (reseedGuestDefaults) {
            ensureSeeded()
        }
    }
}
