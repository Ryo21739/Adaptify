package com.example.domain.usecase

import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.UserProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.model.FeaturedRoutineCatalog
import com.example.domain.model.FeaturedRoutineTemplate
import com.example.domain.model.RoutineThemeVisual
import com.example.domain.model.RoutineVersionType
import com.example.domain.model.UpcomingRoutineDisplayMeta
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object PersonalizedRoutineRecommender {

    fun recommendForUser(
        routines: List<RoutineWithDetails>,
        preferences: UserPreferences,
        profile: UserProfileEntity?,
        nowTime: LocalTime = LocalTime.now()
    ): List<FeaturedRoutineTemplate> {
        val allActivities = routines.flatMap { it.activities }
        val combinedText = buildString {
            append(profile?.primaryGoal.orEmpty()).append(' ')
            append(preferences.currentFocus).append(' ')
            append(preferences.quickGoalFocus).append(' ')
            routines.forEach {
                append(it.routine.name).append(' ').append(it.routine.goal).append(' ')
            }
            allActivities.forEach {
                append(it.title).append(' ').append(it.category).append(' ')
            }
        }.lowercase(Locale.ROOT)

        val hasStudy = allActivities.any {
            ActivityCategory.fromString(it.category) == ActivityCategory.STUDY
        } || containsAny(combinedText, "study", "exam", "course", "assignment", "read", "notes", "learn")

        val hasEvening = nowTime.hour >= 17 ||
            routines.any { parseHour(it.routine.startTime) >= 17 || parseHour(it.routine.endTime) >= 19 } ||
            parseHour(profile?.preferredEndTime ?: "21:00") >= 19

        val totalPlannedTodayMinutes = routines
            .firstOrNull { it.routine.isActiveToday }
            ?.let { active ->
                active.activities.filter { it.versionType == active.routine.activeVersionType }
                    .sumOf { it.durationMinutes }
            } ?: 0

        val isBusy = preferences.defaultAvailableMinutes <= 45 ||
            totalPlannedTodayMinutes >= 120 ||
            preferences.currentEnergyLevel in setOf(EnergyLevel.VERY_LOW, EnergyLevel.LOW)

        val hasFreeTime = preferences.defaultAvailableMinutes >= 60

        val hasFitness = allActivities.any {
            ActivityCategory.fromString(it.category) == ActivityCategory.FITNESS
        } || containsAny(combinedText, "fitness", "workout", "stretch", "walk", "mobility")

        val byId = FeaturedRoutineCatalog.personalizedTemplates.associateBy { it.id }
        val ordered = LinkedHashMap<String, FeaturedRoutineTemplate>()

        fun addIfPresent(id: String) {
            byId[id]?.let { ordered[it.id] = it }
        }

        if (hasStudy) {
            addIfPresent("rec_deep_focus_study")
            addIfPresent("rec_quick_review")
        }

        if (isBusy) {
            addIfPresent("rec_quick_reset")
            addIfPresent("rec_priority_tasks")
        }

        if (hasFreeTime) {
            addIfPresent("rec_short_productivity")
            addIfPresent("rec_relaxation_break")
        }

        if (hasEvening) {
            addIfPresent("rec_evening_wind_down")
            addIfPresent("rec_night_preparation")
        }

        if (hasFitness) {
            addIfPresent("rec_energizing_mobility")
        }

        // Fill remaining slots from curated personalized pool without duplicating titles
        val existingNames = routines.map { it.routine.name.trim().lowercase(Locale.ROOT) }.toSet()
        val unaddedFirst = FeaturedRoutineCatalog.personalizedTemplates.sortedBy {
            if (it.title.trim().lowercase(Locale.ROOT) in existingNames) 1 else 0
        }
        for (candidate in unaddedFirst) {
            if (ordered.size >= 6) break
            ordered.putIfAbsent(candidate.id, candidate)
        }

        // Prioritize fresh (not yet added) routines first while still returning relevant picks
        return ordered.values
            .sortedBy { if (it.title.trim().lowercase(Locale.ROOT) in existingNames) 1 else 0 }
            .take(4)
    }

    fun resolveUpcomingDisplayMeta(
        details: RoutineWithDetails,
        nowDate: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now(),
        isSessionStarted: Boolean = false
    ): UpcomingRoutineDisplayMeta {
        val routine = details.routine
        val activeVer = RoutineVersionType.fromString(routine.activeVersionType)
        val activeActivities = details.activities
            .filter { it.versionType == activeVer.name }
            .ifEmpty { details.activities }

        val durationMins = activeActivities.sumOf { it.durationMinutes }.coerceAtLeast(15)
        val durationLabel = formatDurationBadge(durationMins)

        val primaryCategory = activeActivities
            .groupingBy { ActivityCategory.fromString(it.category) }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: ActivityCategory.WORK

        val text = "${routine.name} ${routine.goal}".lowercase(Locale.ROOT)
        val themeVisual = when {
            containsAny(text, "study", "exam", "course", "recall", "reading") ||
                primaryCategory == ActivityCategory.STUDY -> RoutineThemeVisual.EVENING_STUDY
            containsAny(text, "fitness", "strength", "walk", "stretch", "mobility", "workout") ||
                primaryCategory == ActivityCategory.FITNESS -> RoutineThemeVisual.FITNESS_ENERGY
            containsAny(text, "relax", "calm", "wind", "sleep", "meditat", "recharge") ||
                primaryCategory == ActivityCategory.RELAXATION -> RoutineThemeVisual.RELAX_RECHARGE
            containsAny(text, "weekend", "reset", "tidy", "room", "organize") ||
                primaryCategory == ActivityCategory.HOUSEHOLD -> RoutineThemeVisual.WEEKEND_RESET
            else -> RoutineThemeVisual.MORNING_FOCUS
        }

        val categoryLabel = when (primaryCategory) {
            ActivityCategory.STUDY -> "Deep Focus"
            ActivityCategory.WORK -> "Productivity"
            ActivityCategory.FITNESS -> "Fitness"
            ActivityCategory.RELAXATION -> "Relaxation"
            ActivityCategory.HOUSEHOLD -> "Balanced Reset"
            ActivityCategory.PERSONAL -> "Personal Flow"
        }

        val startTime = parseLocalTime(routine.startTime, LocalTime.of(18, 0))
        val endTime = parseLocalTime(routine.endTime, startTime.plusMinutes(durationMins.toLong()))
        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        val timeRangeLabel = "${startTime.format(timeFormatter)} – ${endTime.format(timeFormatter)}"

        val scheduledDayLabel = resolveNextScheduledDayLabel(
            preferredDaysCsv = routine.preferredDaysCsv,
            isActiveToday = routine.isActiveToday,
            nowDate = nowDate
        )
        val scheduledDateTimeLabel = "$scheduledDayLabel • $timeRangeLabel"

        val totalActs = activeActivities.size
        val doneCount = activeActivities.count { CompletionStatus.fromString(it.status).isDone }
        val allDone = totalActs > 0 && doneCount == totalActs

        val statusLabel = when {
            allDone -> "Completed"
            isSessionStarted || (routine.isActiveToday && doneCount > 0) -> "In Progress"
            scheduledDayLabel == "Today" && ChronoUnit.MINUTES.between(nowTime, startTime) in 0..120 -> "Starting Soon"
            routine.isActiveToday -> "Starting Soon"
            else -> "Upcoming"
        }

        val highCount = activeActivities.count { ActivityPriority.fromString(it.priority) == ActivityPriority.HIGH }
        val priorityLabel = when {
            highCount >= 2 || (totalActs > 0 && highCount * 2 >= totalActs) -> "High Priority"
            highCount == 1 -> "Balanced Priority"
            else -> "Gentle Priority"
        }

        return UpcomingRoutineDisplayMeta(
            themeVisual = themeVisual,
            categoryLabel = categoryLabel,
            scheduledDateTimeLabel = scheduledDateTimeLabel,
            timeRangeLabel = timeRangeLabel,
            durationMinutes = durationMins,
            durationLabel = durationLabel,
            statusLabel = statusLabel,
            priorityLabel = priorityLabel,
            stepCount = activeActivities.size
        )
    }

    fun resolveNextScheduledDayLabel(
        preferredDaysCsv: String,
        isActiveToday: Boolean,
        nowDate: LocalDate = LocalDate.now()
    ): String {
        if (isActiveToday) return "Today"
        val dayCodes = preferredDaysCsv
            .split(",")
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .toSet()

        if (dayCodes.isEmpty()) return "Today"

        for (offset in 0..6) {
            val candidate = nowDate.plusDays(offset.toLong())
            if (dayCode(candidate.dayOfWeek) in dayCodes) {
                return when (offset) {
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> candidate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
                }
            }
        }
        return "Today"
    }

    fun formatDurationBadge(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        val hours = safe / 60
        val rem = safe % 60
        return when {
            hours > 0 && rem > 0 -> "$hours hr $rem min"
            hours > 0 -> "$hours hr"
            else -> "$rem min"
        }
    }

    private fun dayCode(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "MON"
        DayOfWeek.TUESDAY -> "TUE"
        DayOfWeek.WEDNESDAY -> "WED"
        DayOfWeek.THURSDAY -> "THU"
        DayOfWeek.FRIDAY -> "FRI"
        DayOfWeek.SATURDAY -> "SAT"
        DayOfWeek.SUNDAY -> "SUN"
    }

    private fun parseLocalTime(raw: String, fallback: LocalTime): LocalTime = try {
        val parts = raw.split(":")
        LocalTime.of(parts[0].toInt(), parts[1].toInt())
    } catch (_: Exception) {
        fallback
    }

    private fun parseHour(raw: String): Int =
        raw.substringBefore(":").trim().toIntOrNull() ?: 12

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
