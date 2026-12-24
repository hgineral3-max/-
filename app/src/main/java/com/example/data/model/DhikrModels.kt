package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CountingMode(val labelAr: String, val subtitleAr: String) {
    AUTO(
        labelAr = "تلقائي بدون لمس",
        subtitleAr = "يعد تلقائياً بسرعة محددة حتى والشاشة مغلقة"
    ),
    PROXIMITY(
        labelAr = "حساس القرب",
        subtitleAr = "مرّر يدك بالقرب من أعلى الهاتف لكل تسبيحة"
    )
}

enum class CounterStatus(val labelAr: String) {
    IDLE("جاهز للبدء"),
    COUNTING("يعمل الآن"),
    PAUSED("متوقف مؤقتاً")
}

object TasbihGoals {
    val ALL: List<Int> = listOf(
        33,
        99,
        100,
        1000,
        2000,
        5000,
        10000,
        20000,
        30000,
        40000,
        50000
    )

    fun formatCompact(value: Int): String = when {
        value >= 1000 && value % 1000 == 0 -> "${value / 1000} ألف"
        else -> value.toString()
    }
}

data class DhikrSeed(
    val id: Int,
    val title: String,
    val fullText: String,
    val virtue: String,
    val defaultGoal: Int,
    val defaultIntervalMs: Long,
    val sortOrder: Int
)

object DefaultAdhkar {
    val list: List<DhikrSeed> = listOf(
        DhikrSeed(
            id = 1,
            title = "سبحان الله",
            fullText = "سُبْحَانَ اللَّهِ",
            virtue = "تغرس بها نخلة في الجنة وتُثقل الميزان",
            defaultGoal = 33,
            defaultIntervalMs = 1500L,
            sortOrder = 1
        ),
        DhikrSeed(
            id = 2,
            title = "الحمد لله",
            fullText = "الْحَمْدُ لِلَّهِ",
            virtue = "تملأ الميزان شكراً وامتناناً لنعم الله",
            defaultGoal = 33,
            defaultIntervalMs = 1500L,
            sortOrder = 2
        ),
        DhikrSeed(
            id = 3,
            title = "لا إله إلا الله",
            fullText = "لَا إِلَٰهَ إِلَّا اللَّهُ",
            virtue = "أفضل الذكر ومفتاح التوحيد والطمأنينة",
            defaultGoal = 100,
            defaultIntervalMs = 2000L,
            sortOrder = 3
        ),
        DhikrSeed(
            id = 4,
            title = "الله أكبر",
            fullText = "اللَّهُ أَكْبَرُ",
            virtue = "تملأ ما بين السماوات والأرض تعظيماً للخالق",
            defaultGoal = 33,
            defaultIntervalMs = 1500L,
            sortOrder = 4
        ),
        DhikrSeed(
            id = 5,
            title = "لا حول ولا قوة إلا بالله",
            fullText = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            virtue = "كنز من كنوز الجنة وفرج لكل هم وضيق",
            defaultGoal = 100,
            defaultIntervalMs = 2800L,
            sortOrder = 5
        ),
        DhikrSeed(
            id = 6,
            title = "استغفر الله",
            fullText = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ",
            virtue = "سبب للمغفرة والرزق وتفريج الكروب",
            defaultGoal = 100,
            defaultIntervalMs = 1800L,
            sortOrder = 6
        ),
        DhikrSeed(
            id = 7,
            title = "الصلاة الإبراهيمية",
            fullText = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
            virtue = "أكمل صيغ الصلاة على النبي ﷺ كما علمها لأصحابه",
            defaultGoal = 100,
            defaultIntervalMs = 6500L,
            sortOrder = 7
        ),
        DhikrSeed(
            id = 8,
            title = "اللهم صل على نبينا محمد",
            fullText = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            virtue = "من صلى عليه صلاة صلى الله عليه بها عشراً",
            defaultGoal = 1000,
            defaultIntervalMs = 2600L,
            sortOrder = 8
        )
    )
}

data class MilestoneEvent(
    val id: Long = System.nanoTime(),
    val type: MilestoneType,
    val count: Int,
    val dhikrTitle: String
)

enum class MilestoneType {
    HUNDRED,
    GOAL_COMPLETE
}

data class TasbihSettings(
    val activeDhikrId: Int = 1,
    val countingMode: CountingMode = CountingMode.AUTO,
    val tickSoundEnabled: Boolean = true,
    val milestoneSoundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val volumeKeyControlEnabled: Boolean = true,
    val autoShowBubble: Boolean = true,
    val darkThemeEnabled: Boolean = false,
    val tickVolume: Float = 0.65f,
    val milestoneVolume: Float = 1.0f
)

data class TasbihLiveState(
    val serviceRunning: Boolean = false,
    val status: CounterStatus = CounterStatus.IDLE,
    val activeDhikrId: Int = 1,
    val activeDhikrTitle: String = "سبحان الله",
    val currentCount: Int = 0,
    val goal: Int = 33,
    val intervalMs: Long = 1500L,
    val countingMode: CountingMode = CountingMode.AUTO,
    val bubbleVisible: Boolean = false,
    val lastMilestoneEvent: MilestoneEvent? = null,
    val lastVolumeToggleAt: Long = 0L
)

object DateKeyUtil {
    fun today(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun recentDays(count: Int = 7): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        return (count - 1 downTo 0).map { offset ->
            fmt.format(Date(now - offset * dayMs))
        }
    }

    fun shortArabicDay(dateKey: String): String {
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
            SimpleDateFormat("EEE", Locale.forLanguageTag("ar")).format(date)
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }
}
