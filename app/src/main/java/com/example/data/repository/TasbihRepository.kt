package com.example.data.repository

import com.example.data.local.DailyTotalRow
import com.example.data.local.DhikrStatEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.TasbihDatabase
import com.example.data.model.CountingMode
import com.example.data.model.DateKeyUtil
import com.example.data.model.MilestoneType
import com.example.data.model.TasbihSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class IncrementResult(
    val dhikrId: Int,
    val title: String,
    val newCount: Int,
    val goal: Int,
    val milestoneType: MilestoneType?
)

class TasbihRepository(
    private val database: TasbihDatabase,
    private val preferences: PreferencesRepository
) {
    private val dao = database.dhikrDao()
    private val seedMutex = Mutex()
    @Volatile
    private var seeded = false

    val allDhikr: Flow<List<DhikrStatEntity>> = dao.observeAllDhikr()
    val settings: Flow<TasbihSettings> = preferences.settingsFlow

    fun observeDailyTotals(days: Int = 7): Flow<List<DailyTotalRow>> {
        val since = DateKeyUtil.recentDays(days).first()
        return dao.observeDailyTotalsSince(since)
    }

    suspend fun ensureInitialized() {
        if (!seeded) {
            seedMutex.withLock {
                if (!seeded) {
                    TasbihDatabase.ensureSeeded(database)
                    if (preferences.checkAndUpdateDayRollover()) {
                        dao.resetAllTodayCounts()
                    }
                    seeded = true
                }
            }
        }
    }

    suspend fun getDhikr(id: Int): DhikrStatEntity? {
        ensureInitialized()
        return dao.getDhikrById(id) ?: dao.getAllDhikrOnce().firstOrNull()
    }

    suspend fun getAllDhikrOnce(): List<DhikrStatEntity> {
        ensureInitialized()
        return dao.getAllDhikrOnce()
    }

    suspend fun getSettingsOnce(): TasbihSettings = preferences.getSettingsOnce()

    suspend fun incrementActiveDhikr(dhikrId: Int): IncrementResult {
        ensureInitialized()
        if (preferences.checkAndUpdateDayRollover()) {
            dao.resetAllTodayCounts()
        }
        val current = dao.getDhikrById(dhikrId) ?: dao.getAllDhikrOnce().first()
        val nextCount = current.currentCount + 1
        val goalHit = current.selectedGoal > 0 && nextCount == current.selectedGoal
        val isHundred = nextCount > 0 && nextCount % 100 == 0

        val milestone = when {
            goalHit -> MilestoneType.GOAL_COMPLETE
            isHundred -> MilestoneType.HUNDRED
            else -> null
        }

        dao.incrementWithLog(
            id = current.id,
            dateKey = DateKeyUtil.today(),
            newCount = nextCount,
            goalReached = goalHit,
            timestamp = System.currentTimeMillis()
        )

        return IncrementResult(
            dhikrId = current.id,
            title = current.title,
            newCount = nextCount,
            goal = current.selectedGoal,
            milestoneType = milestone
        )
    }

    suspend fun resetCurrentCount(dhikrId: Int) {
        ensureInitialized()
        dao.resetCurrentCount(dhikrId, System.currentTimeMillis())
    }

    suspend fun updateGoal(dhikrId: Int, goal: Int) {
        ensureInitialized()
        dao.updateGoal(dhikrId, goal, System.currentTimeMillis())
    }

    suspend fun updateInterval(dhikrId: Int, intervalMs: Long) {
        ensureInitialized()
        dao.updateInterval(dhikrId, intervalMs.coerceIn(500L, 12000L), System.currentTimeMillis())
    }

    suspend fun resetDhikrAllStats(dhikrId: Int) {
        ensureInitialized()
        dao.resetSingleDhikrStats(dhikrId, System.currentTimeMillis())
        dao.deleteLogsForDhikr(dhikrId)
    }

    suspend fun setActiveDhikrId(id: Int) = preferences.setActiveDhikrId(id)
    suspend fun setCountingMode(mode: CountingMode) = preferences.setCountingMode(mode)
    suspend fun setTickSoundEnabled(enabled: Boolean) = preferences.setTickSoundEnabled(enabled)
    suspend fun setMilestoneSoundEnabled(enabled: Boolean) = preferences.setMilestoneSoundEnabled(enabled)
    suspend fun setVibrationEnabled(enabled: Boolean) = preferences.setVibrationEnabled(enabled)
    suspend fun setVolumeKeyControlEnabled(enabled: Boolean) = preferences.setVolumeKeyControlEnabled(enabled)
    suspend fun setAutoShowBubble(enabled: Boolean) = preferences.setAutoShowBubble(enabled)
    suspend fun setDarkThemeEnabled(enabled: Boolean) = preferences.setDarkThemeEnabled(enabled)
    suspend fun setTickVolume(volume: Float) = preferences.setTickVolume(volume)
    suspend fun setMilestoneVolume(volume: Float) = preferences.setMilestoneVolume(volume)
}
