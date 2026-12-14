package com.example.domain.model

enum class ActivityCategory(val label: String) {
    STUDY("Study"),
    WORK("Work"),
    FITNESS("Fitness"),
    PERSONAL("Personal"),
    HOUSEHOLD("Household"),
    RELAXATION("Relaxation");

    companion object {
        fun fromString(value: String?): ActivityCategory =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: PERSONAL
    }
}

enum class ActivityPriority(val label: String, val weight: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1);

    companion object {
        fun fromString(value: String?): ActivityPriority =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

enum class EnergyLevel(val label: String, val description: String, val levelScore: Int) {
    VERY_LOW("Very Low", "Gentle essentials only", 1),
    LOW("Low", "Light pace & short wins", 2),
    MODERATE("Moderate", "Steady & balanced", 3),
    HIGH("High", "Ready for deeper focus", 4);

    companion object {
        fun fromString(value: String?): EnergyLevel =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: MODERATE
    }
}

enum class RoutineVersionType(val label: String, val subtitle: String) {
    NORMAL("Normal", "Full planned routine"),
    SHORTER("Shorter", "Compact focused version"),
    MINIMUM("Minimum", "Smallest realistic effort");

    companion object {
        fun fromString(value: String?): RoutineVersionType =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

enum class CompletionStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED_NORMAL("Completed"),
    COMPLETED_MINIMUM("Minimum Done"),
    SKIPPED("Skipped");

    val isDone: Boolean
        get() = this == COMPLETED_NORMAL || this == COMPLETED_MINIMUM

    companion object {
        fun fromString(value: String?): CompletionStatus =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: PENDING
    }
}

enum class AdjustmentReason(val label: String, val helperText: String) {
    RUNNING_LATE("I'm running late", "Compress or shift activities to fit what's left."),
    LESS_TIME("I have less available time", "Prioritize high-impact tasks for your remaining window."),
    FEELING_TIRED("I'm feeling tired", "Soften intensity and swap heavy tasks for gentle wins."),
    UNEXPECTED_TASK("I have an unexpected task", "Make room without dropping your core goals."),
    MISSED_ACTIVITY("I missed an activity", "Recover smoothly from right now—no guilt."),
    LIGHTER_ROUTINE("I want a lighter routine", "Create breathing room and reduce pace.");

    companion object {
        fun fromString(value: String?): AdjustmentReason =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: LESS_TIME
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

enum class ExperimentStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed");

    companion object {
        fun fromString(value: String?): ExperimentStatus =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: ACTIVE
    }
}
