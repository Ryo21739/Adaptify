package com.example.domain.usecase

import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import java.time.Duration
import java.time.LocalTime

enum class BalanceIssueSeverity { INFO, WARNING, CRITICAL }

data class BalanceIssue(
    val title: String,
    val detail: String,
    val recommendation: String,
    val severity: BalanceIssueSeverity
)

data class RoutineBalanceReport(
    val score: Int,
    val statusLabel: String,
    val totalActivityMinutes: Int,
    val availableWindowMinutes: Int,
    val freeBufferMinutes: Int,
    val issues: List<BalanceIssue>,
    val strengths: List<String>
)

class RoutineBalanceChecker {

    fun analyze(
        activities: List<RoutineActivityEntity>,
        windowStart: String,
        windowEnd: String
    ): RoutineBalanceReport {
        if (activities.isEmpty()) {
            return RoutineBalanceReport(
                score = 0,
                statusLabel = "No Activities",
                totalActivityMinutes = 0,
                availableWindowMinutes = 0,
                freeBufferMinutes = 0,
                issues = listOf(
                    BalanceIssue(
                        title = "Empty Routine",
                        detail = "No activities are currently scheduled in this version.",
                        recommendation = "Add 2 to 4 realistic blocks or generate one with AI.",
                        severity = BalanceIssueSeverity.WARNING
                    )
                ),
                strengths = emptyList()
            )
        }

        var score = 100
        val issues = mutableListOf<BalanceIssue>()
        val strengths = mutableListOf<String>()

        val wStart = parseTime(windowStart)
        val wEnd = parseTime(windowEnd)
        val windowMinutes = if (wStart != null && wEnd != null && wEnd.isAfter(wStart)) {
            Duration.between(wStart, wEnd).toMinutes().toInt()
        } else {
            activities.sumOf { it.durationMinutes }
        }

        val totalActivityMinutes = activities.sumOf { it.durationMinutes.coerceAtLeast(0) }
        val freeBufferMinutes = (windowMinutes - totalActivityMinutes).coerceAtLeast(0)

        // 1. Too many activities
        if (activities.size > 6) {
            score -= 12
            issues.add(
                BalanceIssue(
                    title = "Too Many Activities (${activities.size})",
                    detail = "Packing more than 6 separate blocks increases decision fatigue.",
                    recommendation = "Group smaller tasks or move low-priority items to another day.",
                    severity = BalanceIssueSeverity.WARNING
                )
            )
        } else {
            strengths.add("Manageable activity count (${activities.size} focused blocks).")
        }

        // 2. Parse slots for overlap, rest gaps, and out-of-bounds checks
        val timed = activities.mapNotNull { act ->
            val s = parseTime(act.startTime)
            val e = parseTime(act.endTime)
            if (s != null && e != null && e.isAfter(s)) Triple(act, s, e) else null
        }.sortedBy { it.second }

        var overlapCount = 0
        var tightTransitionCount = 0
        for (i in 0 until timed.size - 1) {
            val cur = timed[i]
            val next = timed[i + 1]
            if (cur.third.isAfter(next.second)) {
                overlapCount++
            } else {
                val gap = Duration.between(cur.third, next.second).toMinutes()
                if (gap < 5) tightTransitionCount++
            }
        }

        if (overlapCount > 0) {
            score -= 25 * overlapCount
            issues.add(
                BalanceIssue(
                    title = "Overlapping Time Blocks ($overlapCount)",
                    detail = "Some activities overlap in time, making the schedule impossible to follow.",
                    recommendation = "Use Move or Edit Duration to space out overlapping items.",
                    severity = BalanceIssueSeverity.CRITICAL
                )
            )
        } else {
            strengths.add("Zero overlapping time blocks.")
        }

        if (tightTransitionCount > 0) {
            score -= (tightTransitionCount * 6).coerceAtMost(15)
            issues.add(
                BalanceIssue(
                    title = "Insufficient Transition Rest",
                    detail = "$tightTransitionCount transition(s) have less than 5 minutes of breathing room.",
                    recommendation = "Add a 5–10 minute buffer between sessions for water and reset.",
                    severity = BalanceIssueSeverity.INFO
                )
            )
        } else if (timed.size > 1) {
            strengths.add("Healthy transition buffers between activities.")
        }

        // 3. Unrealistic activity durations
        val tooLong = activities.filter { it.durationMinutes > 90 }
        val invalidDur = activities.filter { it.durationMinutes <= 0 }
        if (invalidDur.isNotEmpty()) {
            score -= 20
            issues.add(
                BalanceIssue(
                    title = "Invalid Activity Duration",
                    detail = "${invalidDur.joinToString { it.title }} has a non-positive duration.",
                    recommendation = "Set a realistic duration of at least 5 minutes.",
                    severity = BalanceIssueSeverity.CRITICAL
                )
            )
        }
        if (tooLong.isNotEmpty()) {
            score -= 10
            issues.add(
                BalanceIssue(
                    title = "Long Unbroken Block(s)",
                    detail = "${tooLong.joinToString { "${it.title} (${it.durationMinutes}m)" }} exceeds 90 minutes.",
                    recommendation = "Split blocks longer than 90m into two shorter sessions with a 10m break.",
                    severity = BalanceIssueSeverity.WARNING
                )
            )
        }

        // 4. Excessive demanding activities
        val demandingMinutes = activities
            .filter {
                val cat = ActivityCategory.fromString(it.category)
                val pri = ActivityPriority.fromString(it.priority)
                (cat == ActivityCategory.STUDY || cat == ActivityCategory.WORK || cat == ActivityCategory.FITNESS) &&
                    pri == ActivityPriority.HIGH
            }
            .sumOf { it.durationMinutes }

        if (demandingMinutes > 150) {
            score -= 12
            issues.add(
                BalanceIssue(
                    title = "Heavy High-Demand Load (${demandingMinutes}m)",
                    detail = "Over 2.5 hours of high-priority demanding work may trigger burnout.",
                    recommendation = "Balance heavy tasks with a 10–15 minute Relaxation or Personal break.",
                    severity = BalanceIssueSeverity.WARNING
                )
            )
        }

        // 5. Too little free time inside window
        if (windowMinutes > 0 && totalActivityMinutes > windowMinutes) {
            score -= 22
            issues.add(
                BalanceIssue(
                    title = "Exceeds Available Window",
                    detail = "Scheduled activities (${totalActivityMinutes}m) exceed your ${windowMinutes}m window.",
                    recommendation = "Switch to Shorter Version or run Adjust My Day.",
                    severity = BalanceIssueSeverity.CRITICAL
                )
            )
        } else if (windowMinutes > 0 && freeBufferMinutes < (windowMinutes * 0.08).toInt()) {
            score -= 8
            issues.add(
                BalanceIssue(
                    title = "Tight Free-Time Margin (${freeBufferMinutes}m)",
                    detail = "Nearly 100% of your window is booked with little room for life's surprises.",
                    recommendation = "Leave at least 10% unscheduled buffer for flexibility.",
                    severity = BalanceIssueSeverity.INFO
                )
            )
        } else if (windowMinutes > 0) {
            strengths.add("${freeBufferMinutes}m of flexible breathing room preserved.")
        }

        // 6. Outside available hours
        if (wStart != null && wEnd != null && wEnd.isAfter(wStart)) {
            val outside = timed.filter { (_, s, e) -> s.isBefore(wStart) || e.isAfter(wEnd) }
            if (outside.isNotEmpty()) {
                score -= 12
                issues.add(
                    BalanceIssue(
                        title = "Scheduled Outside Preferred Hours",
                        detail = "${outside.joinToString { it.first.title }} extends outside $windowStart–$windowEnd.",
                        recommendation = "Shift start times or adjust your preferred window.",
                        severity = BalanceIssueSeverity.WARNING
                    )
                )
            }
        }

        val finalScore = score.coerceIn(0, 100)
        val statusLabel = when {
            finalScore >= 85 -> "Well Balanced"
            finalScore >= 65 -> "Moderately Packed"
            finalScore >= 45 -> "Needs Breathing Room"
            else -> "Overloaded — Adapt Recommended"
        }

        return RoutineBalanceReport(
            score = finalScore,
            statusLabel = statusLabel,
            totalActivityMinutes = totalActivityMinutes,
            availableWindowMinutes = windowMinutes,
            freeBufferMinutes = freeBufferMinutes,
            issues = issues,
            strengths = strengths
        )
    }

    private fun parseTime(value: String): LocalTime? = try {
        val parts = value.trim().split(":")
        LocalTime.of(parts[0].toInt(), parts[1].toInt())
    } catch (_: Exception) {
        null
    }
}
