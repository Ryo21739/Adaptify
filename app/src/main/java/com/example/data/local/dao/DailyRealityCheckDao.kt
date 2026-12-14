package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.DailyRealityCheckEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyRealityCheckDao {
    @Query("SELECT * FROM daily_reality_check ORDER BY timestamp DESC")
    fun observeRealityChecks(): Flow<List<DailyRealityCheckEntity>>

    @Query("SELECT * FROM daily_reality_check WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getCheckForDate(dateIso: String): DailyRealityCheckEntity?

    @Query("SELECT * FROM daily_reality_check ORDER BY timestamp DESC")
    suspend fun getAllRealityChecksOnce(): List<DailyRealityCheckEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRealityCheck(check: DailyRealityCheckEntity)

    @Query("DELETE FROM daily_reality_check")
    suspend fun deleteAllRealityChecks()
}
