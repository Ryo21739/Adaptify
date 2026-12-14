package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.AdjustmentHistoryDao
import com.example.data.local.dao.CompletionDao
import com.example.data.local.dao.DailyRealityCheckDao
import com.example.data.local.dao.ExperimentDao
import com.example.data.local.dao.RoutineDao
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

@Database(
    entities = [
        UserProfileEntity::class,
        RoutineEntity::class,
        RoutineVersionEntity::class,
        RoutineActivityEntity::class,
        ActivityCompletionEntity::class,
        RoutineAdjustmentHistoryEntity::class,
        RoutineExperimentEntity::class,
        ExperimentResultEntity::class,
        DailyRealityCheckEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AdaptifyDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun routineDao(): RoutineDao
    abstract fun completionDao(): CompletionDao
    abstract fun adjustmentHistoryDao(): AdjustmentHistoryDao
    abstract fun experimentDao(): ExperimentDao
    abstract fun realityCheckDao(): DailyRealityCheckDao

    companion object {
        @Volatile
        private var INSTANCE: AdaptifyDatabase? = null

        fun getInstance(context: Context): AdaptifyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AdaptifyDatabase::class.java,
                    "adaptify_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
