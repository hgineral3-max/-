package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TasbihApplication
import com.example.data.local.DailyTotalRow
import com.example.data.local.DhikrStatEntity
import com.example.data.model.CounterStatus
import com.example.data.model.CountingMode
import com.example.data.model.DateKeyUtil
import com.example.data.model.MilestoneEvent
import com.example.data.model.MilestoneType
import com.example.data.model.TasbihLiveState
import com.example.data.model.TasbihSettings
import com.example.service.TasbihForegroundService
import com.example.service.TasbihStateHub
import com.example.util.SystemPermissionsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SystemStatusState(
    val overlayGranted: Boolean = false,
    val batteryIgnored: Boolean = false,
    val notificationGranted: Boolean = false
)

data class DayBarPoint(
    val dateKey: String,
    val dayLabel: String,
    val count: Int,
    val isToday: Boolean
)

data class TasbihUiState(
    val adhkar: List<DhikrStatEntity> = emptyList(),
    val activeDhikr: DhikrStatEntity? = null,
    val settings: TasbihSettings = TasbihSettings(),
    val live: TasbihLiveState = TasbihLiveState(),
    val system: SystemStatusState = SystemStatusState(),
    val weeklyTrend: List<DayBarPoint> = emptyList(),
    val totalAllTime: Long = 0L,
    val totalToday: Int = 0,
    val totalGoalsCompleted: Int = 0,
    val lastHandledMilestoneId: Long = 0L,
    val activeMilestoneBanner: MilestoneEvent? = null,
    val volumeFeedbackVisible: Boolean = false
)

class TasbihViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TasbihApplication
    private val repository = app.container.repository
    private val soundEngine = app.container.soundEngine

    private val systemStatus = MutableStateFlow(readSystemStatus(application))
    private val dismissedMilestoneId = MutableStateFlow(0L)
    private val activeBanner = MutableStateFlow<MilestoneEvent?>(null)
    private val volumePulse = MutableStateFlow(false)

    private val baseData = combine(
        repository.allDhikr,
        repository.settings,
        TasbihStateHub.state,
        repository.observeDailyTotals(7),
        systemStatus
    ) { adhkar, settings, live, dailyRows, sys ->
        val active = adhkar.firstOrNull { it.id == settings.activeDhikrId } ?: adhkar.firstOrNull()
        val todayKey = DateKeyUtil.today()
        val rowMap = dailyRows.associateBy(DailyTotalRow::dateKey)
        val trend = DateKeyUtil.recentDays(7).map { key ->
            DayBarPoint(
                dateKey = key,
                dayLabel = if (key == todayKey) "اليوم" else DateKeyUtil.shortArabicDay(key),
                count = rowMap[key]?.total ?: 0,
                isToday = key == todayKey
            )
        }
        TasbihUiState(
            adhkar = adhkar,
            activeDhikr = active,
            settings = settings,
            live = live,
            system = sys,
            weeklyTrend = trend,
            totalAllTime = adhkar.sumOf { it.totalCount },
            totalToday = adhkar.sumOf { it.todayCount },
            totalGoalsCompleted = adhkar.sumOf { it.goalsCompleted }
        )
    }

    val uiState: StateFlow<TasbihUiState> = combine(
        baseData,
        activeBanner,
        volumePulse
    ) { base, banner, volPulse ->
        base.copy(
            activeMilestoneBanner = banner,
            volumeFeedbackVisible = volPulse
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasbihUiState(system = systemStatus.value)
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val settings = repository.getSettingsOnce()
            val active = repository.getDhikr(settings.activeDhikrId)
            if (active != null && !TasbihStateHub.current().serviceRunning) {
                TasbihStateHub.update {
                    it.copy(
                        activeDhikrId = active.id,
                        activeDhikrTitle = active.title,
                        currentCount = active.currentCount,
                        goal = active.selectedGoal,
                        intervalMs = active.intervalMs,
                        countingMode = settings.countingMode
                    )
                }
            }
        }

        // Watch milestone events from service / manual increments
        viewModelScope.launch {
            TasbihStateHub.state.collect { live ->
                val event = live.lastMilestoneEvent
                if (event != null && event.id != dismissedMilestoneId.value) {
                    dismissedMilestoneId.value = event.id
                    activeBanner.value = event
                }
            }
        }
    }

    fun refreshSystemStatus() {
        systemStatus.value = readSystemStatus(getApplication())
    }

    fun dismissMilestoneBanner() {
        activeBanner.value = null
    }

    fun startOrToggleCounting() {
        val ctx = getApplication<Application>()
        val live = TasbihStateHub.current()
        when {
            !live.serviceRunning -> {
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_START)
            }
            live.status == CounterStatus.COUNTING -> {
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_PAUSE)
            }
            else -> {
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_RESUME)
            }
        }
    }

    fun handleVolumeUpToggle(): Boolean {
        val state = uiState.value
        if (!state.settings.volumeKeyControlEnabled) return false
        val ctx = getApplication<Application>()
        TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_TOGGLE_PAUSE) {
            putExtra(TasbihForegroundService.EXTRA_FROM_VOLUME, true)
        }
        viewModelScope.launch {
            volumePulse.value = true
            kotlinx.coroutines.delay(1600L)
            volumePulse.value = false
        }
        return true
    }

    fun stopService() {
        val ctx = getApplication<Application>()
        if (TasbihStateHub.current().serviceRunning) {
            TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_STOP)
        }
    }

    fun manualIncrement() {
        val ctx = getApplication<Application>()
        if (TasbihStateHub.current().serviceRunning) {
            TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_MANUAL_INCREMENT)
        } else {
            viewModelScope.launch {
                val activeId = uiState.value.activeDhikr?.id ?: uiState.value.settings.activeDhikrId
                val res = repository.incrementActiveDhikr(activeId)
                val settings = repository.getSettingsOnce()
                val event = res.milestoneType?.let {
                    MilestoneEvent(type = it, count = res.newCount, dhikrTitle = res.title)
                }
                TasbihStateHub.update {
                    it.copy(
                        activeDhikrId = res.dhikrId,
                        activeDhikrTitle = res.title,
                        currentCount = res.newCount,
                        goal = res.goal,
                        lastMilestoneEvent = event ?: it.lastMilestoneEvent
                    )
                }
                when (res.milestoneType) {
                    MilestoneType.GOAL_COMPLETE -> {
                        if (settings.milestoneSoundEnabled) soundEngine.playGoalComplete(settings.milestoneVolume)
                        if (settings.vibrationEnabled) soundEngine.vibrateGoalComplete()
                    }
                    MilestoneType.HUNDRED -> {
                        if (settings.milestoneSoundEnabled) soundEngine.playHundredMilestone(settings.milestoneVolume)
                        if (settings.vibrationEnabled) soundEngine.vibrateHundred()
                    }
                    null -> {
                        if (settings.tickSoundEnabled) soundEngine.playTick(settings.tickVolume)
                        if (settings.vibrationEnabled) soundEngine.vibrateTick()
                    }
                }
            }
        }
    }

    fun resetCurrentCount() {
        val ctx = getApplication<Application>()
        val activeId = uiState.value.activeDhikr?.id ?: uiState.value.settings.activeDhikrId
        if (TasbihStateHub.current().serviceRunning) {
            TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_RESET)
        } else {
            viewModelScope.launch {
                repository.resetCurrentCount(activeId)
                TasbihStateHub.update { it.copy(currentCount = 0) }
            }
        }
    }

    fun selectDhikr(dhikr: DhikrStatEntity, startImmediately: Boolean = false) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            repository.setActiveDhikrId(dhikr.id)
            TasbihStateHub.update {
                it.copy(
                    activeDhikrId = dhikr.id,
                    activeDhikrTitle = dhikr.title,
                    currentCount = dhikr.currentCount,
                    goal = dhikr.selectedGoal,
                    intervalMs = dhikr.intervalMs
                )
            }
            if (startImmediately) {
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_SELECT_DHIKR) {
                    putExtra(TasbihForegroundService.EXTRA_DHIKR_ID, dhikr.id)
                }
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_START)
            } else if (TasbihStateHub.current().serviceRunning) {
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_SELECT_DHIKR) {
                    putExtra(TasbihForegroundService.EXTRA_DHIKR_ID, dhikr.id)
                }
            }
        }
    }

    fun nextDhikr() {
        val list = uiState.value.adhkar
        if (list.isEmpty()) return
        val currentId = uiState.value.activeDhikr?.id ?: uiState.value.settings.activeDhikrId
        val idx = list.indexOfFirst { it.id == currentId }
        val next = list[(idx + 1) % list.size]
        selectDhikr(next, startImmediately = false)
    }

    fun updateGoal(goal: Int) {
        val activeId = uiState.value.activeDhikr?.id ?: uiState.value.settings.activeDhikrId
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            repository.updateGoal(activeId, goal)
            TasbihStateHub.update { it.copy(goal = goal) }
            if (TasbihStateHub.current().serviceRunning) {
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_UPDATE_GOAL) {
                    putExtra(TasbihForegroundService.EXTRA_GOAL, goal)
                }
            }
        }
    }

    fun updateIntervalMs(intervalMs: Long) {
        val activeId = uiState.value.activeDhikr?.id ?: uiState.value.settings.activeDhikrId
        val ctx = getApplication<Application>()
        val clamped = intervalMs.coerceIn(500L, 12000L)
        viewModelScope.launch {
            repository.updateInterval(activeId, clamped)
            TasbihStateHub.update { it.copy(intervalMs = clamped) }
            if (TasbihStateHub.current().serviceRunning) {
                TasbihForegroundService.sendCommand(ctx, TasbihForegroundService.ACTION_UPDATE_INTERVAL) {
                    putExtra(TasbihForegroundService.EXTRA_INTERVAL_MS, clamped)
                }
            }
        }
    }

    fun setCountingMode(mode: CountingMode) {
        viewModelScope.launch {
            repository.setCountingMode(mode)
            TasbihStateHub.update { it.copy(countingMode = mode) }
        }
    }

    fun toggleBubble(show: Boolean) {
        val ctx = getApplication<Application>()
        if (show && !SystemPermissionsHelper.canDrawOverlays(ctx)) return
        val action = if (show) {
            TasbihForegroundService.ACTION_SHOW_BUBBLE
        } else {
            TasbihForegroundService.ACTION_HIDE_BUBBLE
        }
        TasbihForegroundService.sendCommand(ctx, action)
    }

    fun resetSingleDhikrStats(dhikrId: Int) {
        viewModelScope.launch {
            repository.resetDhikrAllStats(dhikrId)
            if (TasbihStateHub.current().activeDhikrId == dhikrId) {
                TasbihStateHub.update { it.copy(currentCount = 0) }
            }
        }
    }

    fun setTickSoundEnabled(enabled: Boolean) = viewModelScope.launch { repository.setTickSoundEnabled(enabled) }
    fun setMilestoneSoundEnabled(enabled: Boolean) = viewModelScope.launch { repository.setMilestoneSoundEnabled(enabled) }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    fun setVolumeKeyControlEnabled(enabled: Boolean) = viewModelScope.launch { repository.setVolumeKeyControlEnabled(enabled) }
    fun setAutoShowBubble(enabled: Boolean) = viewModelScope.launch { repository.setAutoShowBubble(enabled) }
    fun setDarkThemeEnabled(enabled: Boolean) = viewModelScope.launch { repository.setDarkThemeEnabled(enabled) }
    fun setTickVolume(volume: Float) = viewModelScope.launch { repository.setTickVolume(volume) }
    fun setMilestoneVolume(volume: Float) = viewModelScope.launch { repository.setMilestoneVolume(volume) }

    fun testTickSound() {
        soundEngine.playTick(uiState.value.settings.tickVolume)
        if (uiState.value.settings.vibrationEnabled) soundEngine.vibrateTick()
    }

    fun testHundredSound() {
        soundEngine.playHundredMilestone(uiState.value.settings.milestoneVolume)
        if (uiState.value.settings.vibrationEnabled) soundEngine.vibrateHundred()
    }

    fun testGoalCompleteSound() {
        soundEngine.playGoalComplete(uiState.value.settings.milestoneVolume)
        if (uiState.value.settings.vibrationEnabled) soundEngine.vibrateGoalComplete()
    }

    private fun readSystemStatus(context: Context): SystemStatusState {
        return SystemStatusState(
            overlayGranted = SystemPermissionsHelper.canDrawOverlays(context),
            batteryIgnored = SystemPermissionsHelper.isIgnoringBatteryOptimizations(context),
            notificationGranted = SystemPermissionsHelper.hasNotificationPermission(context)
        )
    }
}
