package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_reality_check")
data class DailyRealityCheckEntity(
    @PrimaryKey val dateIso: String,
    val mood: String,
    val energyRealized: String,
    val reflectionText: String,
    val timestamp: Long = System.currentTimeMillis()
)
