package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "dhikr_stats")
data class DhikrStatEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val fullText: String,
    val virtue: String,
    val currentCount: Int = 0,
    val selectedGoal: Int = 33,
    val totalCount: Long = 0L,
    val todayCount: Int = 0,
    val goalsCompleted: Int = 0,
    val intervalMs: Long = 1500L,
    val lastUpdatedMs: Long = 0L,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "dhikr_daily_logs",
    indices = [
        Index(value = ["dhikrId", "dateKey"], unique = true),
        Index(value = ["dateKey"])
    ]
)
data class DhikrDailyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dhikrId: Int,
    val dateKey: String,
    val count: Int
)

data class DailyTotalRow(
    val dateKey: String,
    val total: Int
)
