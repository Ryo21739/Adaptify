package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.ActivityCompletionEntity
import com.example.data.local.entity.ExperimentResultEntity
import com.example.data.local.entity.RoutineActivityEntity
import com.example.data.local.entity.RoutineAdjustmentHistoryEntity
import com.example.data.local.entity.RoutineEntity
import com.example.data.local.entity.RoutineExperimentEntity
import com.example.data.local.entity.RoutineVersionEntity
import com.example.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

data class RoutineWithDetails(
    @Embedded val routine: RoutineEntity,
    @Relation(parentColumn = "id", entityColumn = "routineId")
    val versions: List<RoutineVersionEntity>,
    @Relation(parentColumn = "id", entityColumn = "routineId")
    val activities: List<RoutineActivityEntity>
)

data class ExperimentWithResults(
    @Embedded val experiment: RoutineExperimentEntity,
    @Relation(parentColumn = "id", entityColumn = "experimentId")
    val results: List<ExperimentResultEntity>
)

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}

@Dao
interface RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines ORDER BY isActiveToday DESC, updatedAt DESC")
    fun observeAllRoutinesWithDetails(): Flow<List<RoutineWithDetails>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId LIMIT 1")
    fun observeRoutineWithDetails(routineId: Long): Flow<RoutineWithDetails?>

    @Transaction
    @Query("SELECT * FROM routines WHERE isActiveToday = 1 LIMIT 1")
    fun observeActiveRoutineWithDetails(): Flow<RoutineWithDetails?>

    @Transaction
    @Query("SELECT * FROM routines WHERE isActiveToday = 1 LIMIT 1")
    suspend fun getActiveRoutineWithDetailsOnce(): RoutineWithDetails?

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId LIMIT 1")
    suspend fun getRoutineWithDetailsOnce(routineId: Long): RoutineWithDetails?

    @Query("SELECT COUNT(*) FROM routines")
    suspend fun countRoutines(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Query("UPDATE routines SET isActiveToday = CASE WHEN id = :routineId THEN 1 ELSE 0 END")
    suspend fun setActiveTodayRoutine(routineId: Long)

    @Query("UPDATE routines SET activeVersionType = :versionType, updatedAt = :updatedAt WHERE id = :routineId")
    suspend fun updateActiveVersion(routineId: Long, versionType: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutine(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersions(versions: List<RoutineVersionEntity>)

    @Query("DELETE FROM routine_versions WHERE routineId = :routineId AND versionType = :versionType")
    suspend fun deleteVersion(routineId: Long, versionType: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<RoutineActivityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: RoutineActivityEntity): Long

    @Update
    suspend fun updateActivity(activity: RoutineActivityEntity)

    @Query("DELETE FROM routine_activities WHERE routineId = :routineId AND versionType = :versionType")
    suspend fun deleteActivitiesForVersion(routineId: Long, versionType: String)

    @Query("DELETE FROM routine_activities WHERE id = :activityId")
    suspend fun deleteActivityById(activityId: Long)

    @Transaction
    @Query("SELECT * FROM routines ORDER BY isActiveToday DESC, updatedAt DESC")
    suspend fun getAllRoutinesWithDetailsOnce(): List<RoutineWithDetails>

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Query("UPDATE routine_activities SET status = 'PENDING' WHERE routineId = :routineId AND versionType = :versionType")
    suspend fun resetActivityStatuses(routineId: Long, versionType: String)
}

@Dao
interface CompletionDao {
    @Query("SELECT * FROM activity_completions ORDER BY completedAt DESC")
    fun observeAllCompletions(): Flow<List<ActivityCompletionEntity>>

    @Query("SELECT * FROM activity_completions WHERE dateIso = :dateIso ORDER BY completedAt DESC")
    fun observeCompletionsByDate(dateIso: String): Flow<List<ActivityCompletionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: ActivityCompletionEntity): Long

    @Query("SELECT * FROM activity_completions ORDER BY completedAt DESC")
    suspend fun getAllCompletionsOnce(): List<ActivityCompletionEntity>

    @Query("DELETE FROM activity_completions")
    suspend fun deleteAllCompletions()

    @Query("DELETE FROM activity_completions WHERE activityId = :activityId AND dateIso = :dateIso")
    suspend fun deleteCompletionForActivityToday(activityId: Long, dateIso: String)
}

@Dao
interface AdjustmentHistoryDao {
    @Query("SELECT * FROM routine_adjustment_history ORDER BY createdAt DESC LIMIT 30")
    fun observeHistory(): Flow<List<RoutineAdjustmentHistoryEntity>>

    @Query("SELECT * FROM routine_adjustment_history ORDER BY createdAt DESC")
    suspend fun getAllHistoryOnce(): List<RoutineAdjustmentHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: RoutineAdjustmentHistoryEntity): Long

    @Query("DELETE FROM routine_adjustment_history")
    suspend fun deleteAllHistory()
}

@Dao
interface ExperimentDao {
    @Transaction
    @Query("SELECT * FROM routine_experiments ORDER BY startedAt DESC")
    fun observeExperimentsWithResults(): Flow<List<ExperimentWithResults>>

    @Transaction
    @Query("SELECT * FROM routine_experiments ORDER BY startedAt DESC")
    suspend fun getAllExperimentsWithResultsOnce(): List<ExperimentWithResults>

    @Query("SELECT COUNT(*) FROM routine_experiments")
    suspend fun countExperiments(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExperiment(experiment: RoutineExperimentEntity): Long

    @Update
    suspend fun updateExperiment(experiment: RoutineExperimentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: ExperimentResultEntity): Long

    @Query("DELETE FROM routine_experiments")
    suspend fun deleteAllExperiments()
}
