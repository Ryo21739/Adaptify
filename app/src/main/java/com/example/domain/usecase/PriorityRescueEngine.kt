package com.example.domain.usecase

import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityPriority
import com.example.domain.model.CompletionStatus

data class PriorityRescueRecommendation(
    val title: String,
    val rescueMessage: String,
    val selectedActivities: List<RoutineActivityEntity>,
    val totalRescueMinutes: Int
)

class PriorityRescueEngine {

    fun rescue(activities: List<RoutineActivityEntity>, availableMinutes: Int): PriorityRescueRecommendation {
        val pending = activities.filter { CompletionStatus.fromString(it.status) == CompletionStatus.PENDING }
        if (pending.isEmpty()) {
            return PriorityRescueRecommendation(
                title = "All Caught Up!",
                rescueMessage = "You've finished your pending tasks for this routine. Take a well-deserved breather or do something restorative.",
                selectedActivities = emptyList(),
                totalRescueMinutes = 0
            )
        }

        // Sort by priority weight descending, then shortest duration
        val sorted = pending.sortedWith(
            compareByDescending<RoutineActivityEntity> { ActivityPriority.fromString(it.priority).weight }
                .thenBy { it.durationMinutes }
        )

        val chosen = mutableListOf<RoutineActivityEntity>()
        var accumulated = 0

        for (act in sorted) {
            if (accumulated + act.durationMinutes <= availableMinutes || chosen.isEmpty()) {
                chosen.add(act)
                accumulated += act.durationMinutes
                if (chosen.size >= 2) break
            }
        }

        val primary = chosen.firstOrNull()
        val rescueMsg = if (primary != null) {
            "With only $availableMinutes minutes left, focus entirely on '${primary.title}' (${primary.durationMinutes}m). This packs the highest impact for your day without rushing."
        } else {
            "Pick one small task to complete gently."
        }

        return PriorityRescueRecommendation(
            title = "Priority Rescue (${availableMinutes}m Window)",
            rescueMessage = rescueMsg,
            selectedActivities = chosen,
            totalRescueMinutes = accumulated
        )
    }
}
