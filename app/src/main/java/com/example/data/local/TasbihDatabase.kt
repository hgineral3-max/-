package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.DefaultAdhkar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DhikrStatEntity::class, DhikrDailyLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TasbihDatabase : RoomDatabase() {
    abstract fun dhikrDao(): DhikrDao

    companion object {
        @Volatile
        private var INSTANCE: TasbihDatabase? = null

        fun getInstance(context: Context): TasbihDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TasbihDatabase::class.java,
                    "tasbih_noor.db"
                ).build().also { db ->
                    INSTANCE = db
                }
            }
        }

        suspend fun ensureSeeded(db: TasbihDatabase) {
            val entities = DefaultAdhkar.list.map { seed ->
                DhikrStatEntity(
                    id = seed.id,
                    title = seed.title,
                    fullText = seed.fullText,
                    virtue = seed.virtue,
                    currentCount = 0,
                    selectedGoal = seed.defaultGoal,
                    totalCount = 0L,
                    todayCount = 0,
                    goalsCompleted = 0,
                    intervalMs = seed.defaultIntervalMs,
                    lastUpdatedMs = 0L,
                    sortOrder = seed.sortOrder
                )
            }
            db.dhikrDao().insertAllIgnore(entities)
        }

        fun seedAsync(db: TasbihDatabase) {
            CoroutineScope(Dispatchers.IO).launch {
                ensureSeeded(db)
            }
        }
    }
}
