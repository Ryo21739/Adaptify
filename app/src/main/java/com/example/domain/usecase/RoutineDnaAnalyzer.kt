package com.example.domain.usecase

import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.ActivityCompletionEntity
import com.example.data.local.entity.RoutineAdjustmentHistoryEntity
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class DailyTrendPoint(
    val dateIso: String,
    val dayLabel: String,
    val completedCount: Int,
    val minimumCount: Int,
    val skippedCount: Int
) {
    val totalLogged: Int get() = completedCount + minimumCount + skippedCount
    val completionRate: Float
        get() = if (totalLogged == 0) 0f else (completedCount + minimumCount).toFloat() / totalLogged
}

data class RoutineAnalyticsSnapshot(
    val todayCompletedCount: Int,
    val todayPlannedCount: Int,
    val dailyCompletionRate: Float,
    val weeklyCompletionRate: Float,
    val totalCompletedAllTime: Int,
    val normalCompletionsCount: Int,
    val minimumCompletionsCount: Int,
    val skippedCount: Int,
    val mostConsistentRoutineName: String?,
    val weeklyTrend: List<DailyTrendPoint>,
    val topCompletedActivities: List<Pair<String, Int>>,
    val frequentlySkippedActivities: List<Pair<String, Int>>,
    val averageCompletionMinutes: Int,
    val preferredDurationMinutes: Int,
    val preferredTimeSlot: String?,
    val mostSuccessfulEnergyLevel: EnergyLevel?,
    val mostCommonAdjustmentReason: AdjustmentReason?,
    val supportiveInsights: List<String>
) {
    fun toSummaryString(): String = buildString {
        appendLine("Daily completion rate: ${(dailyCompletionRate * 100).toInt()}%")
        appendLine("Weekly completion rate: ${(weeklyCompletionRate * 100).toInt()}%")
        appendLine("Normal completions: $normalCompletionsCount, Minimum completions: $minimumCompletionsCount, Skipped: $skippedCount")
        appendLine("Preferred time slot: ${preferredTimeSlot ?: "Not enough data"}")
        appendLine("Most successful energy level: ${mostSuccessfulEnergyLevel?.label ?: "Not enough data"}")
        appendLine("Average completed duration: ${averageCompletionMinutes}m")
    }
}

class RoutineDnaAnalyzer {

    fun analyze(
        completions: List<ActivityCompletionEntity>,
        adjustments: List<RoutineAdjustmentHistoryEntity>,
        routines: List<RoutineWithDetails>,
        activeRoutine: RoutineWithDetails?,
        today: LocalDate = LocalDate.now()
    ): RoutineAnalyticsSnapshot {
        val todayStr = today.toString()

        // Today's active routine planned vs completed
        val activeActivities = activeRoutine?.let { details ->
            details.activities.filter { it.versionType == details.routine.activeVersionType }
        }.orEmpty()
        val todayPlannedCount = activeActivities.size
        val todayDoneFromRoutine = activeActivities.count {
            CompletionStatus.fromString(it.status).isDone
        }
        val todayCompletions = completions.filter { it.dateIso == todayStr }
        val todayDoneCount = maxOf(
            todayDoneFromRoutine,
            todayCompletions.count { CompletionStatus.fromString(it.status).isDone }
        )
        val dailyRate = if (todayPlannedCount > 0) {
            (todayDoneCount.toFloat() / todayPlannedCount).coerceIn(0f, 1f)
        } else {
            val tTotal = todayCompletions.size
            if (tTotal == 0) 0f else todayCompletions.count { CompletionStatus.fromString(it.status).isDone }.toFloat() / tTotal
        }

        // Last 7 days trend (oldest -> today)
        val last7Days = (6 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
        val weeklyTrend = last7Days.map { date ->
            val iso = date.toString()
            val dayRecords = completions.filter { it.dateIso == iso }
            DailyTrendPoint(
                dateIso = iso,
                dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                completedCount = dayRecords.count { it.status == CompletionStatus.COMPLETED_NORMAL.name },
                minimumCount = dayRecords.count { it.status == CompletionStatus.COMPLETED_MINIMUM.name },
                skippedCount = dayRecords.count { it.status == CompletionStatus.SKIPPED.name }
            )
        }

        val last7IsoSet = last7Days.map { it.toString() }.toSet()
        val weekRecords = completions.filter { it.dateIso in last7IsoSet }
        val weekDone = weekRecords.count { CompletionStatus.fromString(it.status).isDone }
        val weeklyRate = if (weekRecords.isEmpty()) 0f else weekDone.toFloat() / weekRecords.size

        val doneRecords = completions.filter { CompletionStatus.fromString(it.status).isDone }
        val normalCount = completions.count { it.status == CompletionStatus.COMPLETED_NORMAL.name }
        val minimumCount = completions.count { it.status == CompletionStatus.COMPLETED_MINIMUM.name }
        val skippedCount = completions.count { it.status == CompletionStatus.SKIPPED.name }

        // Most consistent routine by completion count
        val routineNameMap = routines.associate { it.routine.id to it.routine.name }
        val topRoutineId = doneRecords
            .groupingBy { it.routineId }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        val mostConsistentRoutine = topRoutineId?.let { routineNameMap[it] }

        // Top completed & frequently skipped
        val topCompleted = doneRecords
            .groupingBy { it.activityTitle }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key to it.value }

        val frequentlySkipped = completions
            .filter { it.status == CompletionStatus.SKIPPED.name }
            .groupingBy { it.activityTitle }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key to it.value }

        val avgDuration = if (doneRecords.isEmpty()) 0 else {
            doneRecords.map { it.actualDurationMinutes }.average().toInt()
        }
        val preferredDuration = if (doneRecords.isEmpty()) 0 else {
            doneRecords
                .groupingBy { (it.actualDurationMinutes / 5) * 5 }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key ?: avgDuration
        }

        val preferredSlot = doneRecords
            .groupingBy { it.scheduledTimeSlot }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.lowercase()
            ?.replaceFirstChar { it.uppercase() }

        val bestEnergy = doneRecords
            .groupingBy { it.energyLevel }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.let { EnergyLevel.fromString(it) }

        val topAdjustment = adjustments
            .groupingBy { it.reason }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.let { AdjustmentReason.fromString(it) }

        val insights = buildSupportiveInsights(
            todayDoneCount = todayDoneCount,
            todayPlannedCount = todayPlannedCount,
            normalCount = normalCount,
            minimumCount = minimumCount,
            preferredSlot = preferredSlot,
            bestEnergy = bestEnergy,
            topSkipped = frequentlySkipped.firstOrNull(),
            topAdjustment = topAdjustment
        )

        return RoutineAnalyticsSnapshot(
            todayCompletedCount = todayDoneCount,
            todayPlannedCount = todayPlannedCount,
            dailyCompletionRate = dailyRate,
            weeklyCompletionRate = weeklyRate,
            totalCompletedAllTime = doneRecords.size,
            normalCompletionsCount = normalCount,
            minimumCompletionsCount = minimumCount,
            skippedCount = skippedCount,
            mostConsistentRoutineName = mostConsistentRoutine,
            weeklyTrend = weeklyTrend,
            topCompletedActivities = topCompleted,
            frequentlySkippedActivities = frequentlySkipped,
            averageCompletionMinutes = avgDuration,
            preferredDurationMinutes = preferredDuration,
            preferredTimeSlot = preferredSlot,
            mostSuccessfulEnergyLevel = bestEnergy,
            mostCommonAdjustmentReason = topAdjustment,
            supportiveInsights = insights
        )
    }

    private fun buildSupportiveInsights(
        todayDoneCount: Int,
        todayPlannedCount: Int,
        normalCount: Int,
        minimumCount: Int,
        preferredSlot: String?,
        bestEnergy: EnergyLevel?,
        topSkipped: Pair<String, Int>?,
        topAdjustment: AdjustmentReason?
    ): List<String> {
        val insights = mutableListOf<String>()

        if (todayPlannedCount > 0) {
            insights.add("You completed $todayDoneCount out of $todayPlannedCount planned activities today.")
        }
        if (preferredSlot != null) {
            insights.add("You complete routines most consistently during the $preferredSlot window. Consider placing top-priority tasks there.")
        }
        if (minimumCount > 0) {
            insights.add("You protected momentum $minimumCount time(s) using Minimum Effort completions—every small session counts.")
        }
        if (bestEnergy != null) {
            insights.add("Your highest completion pattern happens when your energy is ${bestEnergy.label}.")
        }
        if (topSkipped != null && topSkipped.second >= 2) {
            insights.add("'${topSkipped.first}' was skipped ${topSkipped.second} times recently. Try Smart Swap or shortening its duration.")
        }
        if (topAdjustment != null) {
            insights.add("Most frequent plan shift: '${topAdjustment.label}'. Keeping a Shorter Version ready helps you adapt faster.")
        }
        if (insights.isEmpty()) {
            insights.add("Complete or adjust a few activities today—Adaptify builds your Routine DNA strictly from your real local history.")
        }
        return insights
    }
}
