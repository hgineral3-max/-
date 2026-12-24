package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrDao {
    @Query("SELECT * FROM dhikr_stats ORDER BY sortOrder ASC")
    fun observeAllDhikr(): Flow<List<DhikrStatEntity>>

    @Query("SELECT * FROM dhikr_stats WHERE id = :id LIMIT 1")
    fun observeDhikrById(id: Int): Flow<DhikrStatEntity?>

    @Query("SELECT * FROM dhikr_stats WHERE id = :id LIMIT 1")
    suspend fun getDhikrById(id: Int): DhikrStatEntity?

    @Query("SELECT * FROM dhikr_stats ORDER BY sortOrder ASC")
    suspend fun getAllDhikrOnce(): List<DhikrStatEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<DhikrStatEntity>)

    @Query(
        """
        UPDATE dhikr_stats
        SET currentCount = :newCount,
            totalCount = totalCount + 1,
            todayCount = todayCount + 1,
            goalsCompleted = goalsCompleted + :goalHitDelta,
            lastUpdatedMs = :timestamp
        WHERE id = :id
        """
    )
    suspend fun applyIncrement(
        id: Int,
        newCount: Int,
        goalHitDelta: Int,
        timestamp: Long
    )

    @Query("UPDATE dhikr_stats SET currentCount = 0, lastUpdatedMs = :timestamp WHERE id = :id")
    suspend fun resetCurrentCount(id: Int, timestamp: Long)

    @Query("UPDATE dhikr_stats SET selectedGoal = :goal, lastUpdatedMs = :timestamp WHERE id = :id")
    suspend fun updateGoal(id: Int, goal: Int, timestamp: Long)

    @Query("UPDATE dhikr_stats SET intervalMs = :intervalMs, lastUpdatedMs = :timestamp WHERE id = :id")
    suspend fun updateInterval(id: Int, intervalMs: Long, timestamp: Long)

    @Query("UPDATE dhikr_stats SET todayCount = 0")
    suspend fun resetAllTodayCounts()

    @Query(
        """
        UPDATE dhikr_stats
        SET currentCount = 0,
            totalCount = 0,
            todayCount = 0,
            goalsCompleted = 0,
            lastUpdatedMs = :timestamp
        WHERE id = :id
        """
    )
    suspend fun resetSingleDhikrStats(id: Int, timestamp: Long)

    @Query("DELETE FROM dhikr_daily_logs WHERE dhikrId = :id")
    suspend fun deleteLogsForDhikr(id: Int)

    @Query("SELECT * FROM dhikr_daily_logs WHERE dhikrId = :dhikrId AND dateKey = :dateKey LIMIT 1")
    suspend fun getDailyLog(dhikrId: Int, dateKey: String): DhikrDailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DhikrDailyLogEntity)

    @Query(
        """
        SELECT dateKey, SUM(count) as total
        FROM dhikr_daily_logs
        WHERE dateKey >= :sinceDateKey
        GROUP BY dateKey
        ORDER BY dateKey ASC
        """
    )
    fun observeDailyTotalsSince(sinceDateKey: String): Flow<List<DailyTotalRow>>

    @Transaction
    suspend fun incrementWithLog(
        id: Int,
        dateKey: String,
        newCount: Int,
        goalReached: Boolean,
        timestamp: Long
    ) {
        applyIncrement(
            id = id,
            newCount = newCount,
            goalHitDelta = if (goalReached) 1 else 0,
            timestamp = timestamp
        )
        val existing = getDailyLog(id, dateKey)
        if (existing == null) {
            upsertDailyLog(
                DhikrDailyLogEntity(
                    dhikrId = id,
                    dateKey = dateKey,
                    count = 1
                )
            )
        } else {
            upsertDailyLog(existing.copy(count = existing.count + 1))
        }
    }
}
