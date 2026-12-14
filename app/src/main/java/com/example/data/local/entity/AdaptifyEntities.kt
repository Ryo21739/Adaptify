package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String,
    val primaryGoal: String,
    val preferredStartTime: String,
    val preferredEndTime: String,
    val defaultEnergyLevel: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val goal: String,
    val startTime: String,
    val endTime: String,
    val preferredDaysCsv: String,
    val activeVersionType: String = "NORMAL",
    val isActiveToday: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routine_versions",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId")]
)
data class RoutineVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val versionType: String,
    val label: String,
    val summary: String,
    val totalDurationMinutes: Int
)

@Entity(
    tableName = "routine_activities",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId")]
)
data class RoutineActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val versionType: String = "NORMAL",
    val title: String,
    val description: String,
    val category: String,
    val durationMinutes: Int,
    val priority: String,
    val startTime: String,
    val endTime: String,
    val instructions: String,
    val status: String = "PENDING",
    val sortOrder: Int = 0,
    val isFixedCommitment: Boolean = false
)

@Entity(tableName = "activity_completions")
data class ActivityCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val activityId: Long,
    val activityTitle: String,
    val category: String,
    val versionType: String,
    val status: String,
    val plannedDurationMinutes: Int,
    val actualDurationMinutes: Int,
    val energyLevel: String,
    val scheduledTimeSlot: String,
    val dateIso: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routine_adjustment_history")
data class RoutineAdjustmentHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val routineName: String,
    val reason: String,
    val availableMinutes: Int,
    val energyLevel: String,
    val summary: String,
    val preservedCount: Int,
    val shortenedCount: Int,
    val movedCount: Int,
    val replacedCount: Int,
    val postponedCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routine_experiments")
data class RoutineExperimentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val hypothesis: String,
    val versionALabel: String,
    val versionBLabel: String,
    val currentActiveVersion: String = "A",
    val status: String = "ACTIVE",
    val targetDays: Int = 7,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(
    tableName = "experiment_results",
    foreignKeys = [
        ForeignKey(
            entity = RoutineExperimentEntity::class,
            parentColumns = ["id"],
            childColumns = ["experimentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("experimentId")]
)
data class ExperimentResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val experimentId: Long,
    val versionChoice: String,
    val dateIso: String,
    val completed: Boolean,
    val energyAfter: String,
    val notes: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)
