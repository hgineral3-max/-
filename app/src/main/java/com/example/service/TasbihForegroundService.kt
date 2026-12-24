package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadata
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.TasbihApplication
import com.example.data.model.CounterStatus
import com.example.data.model.CountingMode
import com.example.data.model.MilestoneEvent
import com.example.data.model.MilestoneType
import com.example.data.model.TasbihSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service driving:
 * 1. Hands-free background counting (Auto-cadence with WakeLock OR Proximity sensor).
 * 2. Persistent lock-screen notification (VISIBILITY_PUBLIC) with Pause/Resume, Reset, Stop actions.
 * 3. Floating numeric bubble overlay over other apps.
 * 4. Hardware Volume-Up button Pause/Resume toggle via active MediaSession + VolumeProvider.
 * 5. Distinct louder synthesized chimes at every 100 dhikr and on goal completion.
 */
class TasbihForegroundService : Service(), SensorEventListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val app by lazy { application as TasbihApplication }
    private val repository by lazy { app.container.repository }
    private val soundEngine by lazy { app.container.soundEngine }

    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }
    private val sensorManager by lazy {
        getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    private val powerManager by lazy {
        getSystemService(Context.POWER_SERVICE) as PowerManager
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private var counterJob: Job? = null
    private var silentAudioJob: Job? = null
    private var mediaSession: MediaSession? = null
    private var bubbleController: FloatingBubbleController? = null

    private var currentSettings: TasbihSettings = TasbihSettings()
    private var isNearProximity: Boolean = false
    private var lastProximityTickMs: Long = 0L
    private var lastVolumeToggleMs: Long = 0L
    private var isForegroundStarted: Boolean = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        bubbleController = FloatingBubbleController(
            context = this,
            onTogglePause = { togglePauseResume(fromVolumeKey = false) },
            onManualIncrement = { performIncrement(fromManualTap = true) },
            onNextDhikr = { switchToNextDhikr() },
            onOpenApp = { openMainActivity() },
            onCloseBubble = { hideBubble() }
        )

        setupMediaSession()

        serviceScope.launch {
            repository.settings.collect { settings ->
                val modeChanged = currentSettings.countingMode != settings.countingMode
                val volCtrlChanged = currentSettings.volumeKeyControlEnabled != settings.volumeKeyControlEnabled
                currentSettings = settings
                TasbihStateHub.update { it.copy(countingMode = settings.countingMode) }
                if (modeChanged) {
                    applyActiveCountingPipeline()
                }
                if (volCtrlChanged) {
                    if (settings.volumeKeyControlEnabled && isForegroundStarted) {
                        startSilentKeepAliveIfNeeded()
                    } else {
                        stopSilentKeepAlive()
                    }
                }
                updateNotificationAndBubble()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        ensureForeground()

        serviceScope.launch {
            repository.ensureInitialized()
            currentSettings = repository.getSettingsOnce()
            syncActiveDhikrIntoState(currentSettings.activeDhikrId)

            when (action) {
                ACTION_START -> {
                    TasbihStateHub.update {
                        it.copy(
                            serviceRunning = true,
                            status = CounterStatus.COUNTING,
                            countingMode = currentSettings.countingMode
                        )
                    }
                    if (currentSettings.autoShowBubble && Settings.canDrawOverlays(this@TasbihForegroundService)) {
                        showBubbleInternal()
                    }
                    applyActiveCountingPipeline()
                    startSilentKeepAliveIfNeeded()
                }

                ACTION_RESUME -> {
                    TasbihStateHub.update { it.copy(serviceRunning = true, status = CounterStatus.COUNTING) }
                    applyActiveCountingPipeline()
                    startSilentKeepAliveIfNeeded()
                }

                ACTION_PAUSE -> {
                    TasbihStateHub.update { it.copy(serviceRunning = true, status = CounterStatus.PAUSED) }
                    applyActiveCountingPipeline()
                }

                ACTION_TOGGLE_PAUSE -> {
                    val fromVol = intent?.getBooleanExtra(EXTRA_FROM_VOLUME, false) ?: false
                    togglePauseResume(fromVolumeKey = fromVol)
                }

                ACTION_MANUAL_INCREMENT -> {
                    performIncrement(fromManualTap = true)
                }

                ACTION_RESET -> {
                    val id = TasbihStateHub.current().activeDhikrId
                    repository.resetCurrentCount(id)
                    TasbihStateHub.update { it.copy(currentCount = 0) }
                }

                ACTION_SELECT_DHIKR -> {
                    val dhikrId = intent?.getIntExtra(EXTRA_DHIKR_ID, currentSettings.activeDhikrId)
                        ?: currentSettings.activeDhikrId
                    repository.setActiveDhikrId(dhikrId)
                    syncActiveDhikrIntoState(dhikrId)
                }

                ACTION_NEXT_DHIKR -> {
                    switchToNextDhikrInternal()
                }

                ACTION_UPDATE_GOAL -> {
                    val goal = intent?.getIntExtra(EXTRA_GOAL, 33) ?: 33
                    val id = TasbihStateHub.current().activeDhikrId
                    repository.updateGoal(id, goal)
                    TasbihStateHub.update { it.copy(goal = goal) }
                }

                ACTION_UPDATE_INTERVAL -> {
                    val intervalMs = intent?.getLongExtra(EXTRA_INTERVAL_MS, 1500L) ?: 1500L
                    val id = TasbihStateHub.current().activeDhikrId
                    repository.updateInterval(id, intervalMs)
                    TasbihStateHub.update { it.copy(intervalMs = intervalMs) }
                    applyActiveCountingPipeline()
                }

                ACTION_SHOW_BUBBLE -> {
                    TasbihStateHub.update { it.copy(serviceRunning = true) }
                    showBubbleInternal()
                    startSilentKeepAliveIfNeeded()
                }

                ACTION_HIDE_BUBBLE -> {
                    hideBubble()
                }

                ACTION_PREPARE_BACKGROUND -> {
                    TasbihStateHub.update { it.copy(serviceRunning = true) }
                    startSilentKeepAliveIfNeeded()
                }

                ACTION_STOP -> {
                    stopSelfCleanly()
                    return@launch
                }
            }

            updateNotificationAndBubble()
            updateMediaSessionState()
        }

        return START_STICKY
    }

    private fun ensureForeground() {
        val notification = buildPersistentNotification(TasbihStateHub.current())
        if (!isForegroundStarted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundStarted = true
        } else {
            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun syncActiveDhikrIntoState(dhikrId: Int) {
        val dhikr = repository.getDhikr(dhikrId) ?: return
        TasbihStateHub.update {
            it.copy(
                activeDhikrId = dhikr.id,
                activeDhikrTitle = dhikr.title,
                currentCount = dhikr.currentCount,
                goal = dhikr.selectedGoal,
                intervalMs = dhikr.intervalMs,
                countingMode = currentSettings.countingMode
            )
        }
    }

    private fun togglePauseResume(fromVolumeKey: Boolean) {
        val now = System.currentTimeMillis()
        if (fromVolumeKey) {
            if (now - lastVolumeToggleMs < 350L) return
            lastVolumeToggleMs = now
        }

        val current = TasbihStateHub.current()
        val nextStatus = if (current.status == CounterStatus.COUNTING) {
            CounterStatus.PAUSED
        } else {
            CounterStatus.COUNTING
        }

        TasbihStateHub.update {
            it.copy(
                serviceRunning = true,
                status = nextStatus,
                lastVolumeToggleAt = if (fromVolumeKey) now else it.lastVolumeToggleAt
            )
        }

        if (currentSettings.tickSoundEnabled || fromVolumeKey) {
            soundEngine.playPauseResumeCue(resumed = nextStatus == CounterStatus.COUNTING)
        }
        if (currentSettings.vibrationEnabled) {
            soundEngine.vibrateToggle()
        }

        applyActiveCountingPipeline()
        updateNotificationAndBubble()
        updateMediaSessionState()
    }

    private fun applyActiveCountingPipeline() {
        counterJob?.cancel()
        counterJob = null
        unregisterProximitySensor()

        val state = TasbihStateHub.current()
        if (!state.serviceRunning || state.status != CounterStatus.COUNTING) {
            releaseWakeLock()
            return
        }

        acquireWakeLock()

        when (currentSettings.countingMode) {
            CountingMode.AUTO -> {
                counterJob = serviceScope.launch {
                    while (isActive) {
                        val live = TasbihStateHub.current()
                        if (!live.serviceRunning || live.status != CounterStatus.COUNTING) break
                        delay(live.intervalMs.coerceIn(500L, 12000L))
                        val check = TasbihStateHub.current()
                        if (check.serviceRunning && check.status == CounterStatus.COUNTING) {
                            performIncrementInternal()
                        }
                    }
                }
            }

            CountingMode.PROXIMITY -> {
                registerProximitySensor()
            }
        }
    }

    private fun performIncrement(fromManualTap: Boolean) {
        serviceScope.launch {
            performIncrementInternal(fromManualTap)
        }
    }

    private suspend fun performIncrementInternal(fromManualTap: Boolean = false) {
        val id = TasbihStateHub.current().activeDhikrId
        val result = repository.incrementActiveDhikr(id)

        val milestoneEvent = result.milestoneType?.let {
            MilestoneEvent(
                type = it,
                count = result.newCount,
                dhikrTitle = result.title
            )
        }

        TasbihStateHub.update {
            it.copy(
                activeDhikrId = result.dhikrId,
                activeDhikrTitle = result.title,
                currentCount = result.newCount,
                goal = result.goal,
                lastMilestoneEvent = milestoneEvent ?: it.lastMilestoneEvent
            )
        }

        // Play distinct audio cues
        when (result.milestoneType) {
            MilestoneType.GOAL_COMPLETE -> {
                if (currentSettings.milestoneSoundEnabled) {
                    soundEngine.playGoalComplete(currentSettings.milestoneVolume)
                }
                if (currentSettings.vibrationEnabled) {
                    soundEngine.vibrateGoalComplete()
                }
                postMilestoneNotification(
                    title = "ما شاء الله! اكتمل الهدف",
                    body = "${result.title} — تم إتمام ${result.newCount} تسبيحة"
                )
            }

            MilestoneType.HUNDRED -> {
                if (currentSettings.milestoneSoundEnabled) {
                    soundEngine.playHundredMilestone(currentSettings.milestoneVolume)
                }
                if (currentSettings.vibrationEnabled) {
                    soundEngine.vibrateHundred()
                }
                postMilestoneNotification(
                    title = "تم إتمام ${result.newCount} تسبيحة",
                    body = "${result.title} — استمر بذكر الله"
                )
            }

            null -> {
                if (currentSettings.tickSoundEnabled) {
                    soundEngine.playTick(currentSettings.tickVolume)
                }
                if (currentSettings.vibrationEnabled && fromManualTap) {
                    soundEngine.vibrateTick()
                }
            }
        }

        updateNotificationAndBubble()
        updateMediaSessionState()
    }

    private fun switchToNextDhikr() {
        serviceScope.launch {
            switchToNextDhikrInternal()
            updateNotificationAndBubble()
            updateMediaSessionState()
        }
    }

    private suspend fun switchToNextDhikrInternal() {
        val list = repository.getAllDhikrOnce()
        if (list.isEmpty()) return
        val currentId = TasbihStateHub.current().activeDhikrId
        val idx = list.indexOfFirst { it.id == currentId }
        val next = list[(idx + 1) % list.size]
        repository.setActiveDhikrId(next.id)
        syncActiveDhikrIntoState(next.id)
    }

    private fun showBubbleInternal() {
        if (Settings.canDrawOverlays(this)) {
            bubbleController?.show(TasbihStateHub.current())
            TasbihStateHub.update { it.copy(bubbleVisible = true) }
        }
    }

    private fun hideBubble() {
        bubbleController?.hide()
        TasbihStateHub.update { it.copy(bubbleVisible = false) }
    }

    private fun openMainActivity() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(launchIntent)
    }

    private fun updateNotificationAndBubble() {
        val state = TasbihStateHub.current()
        if (isForegroundStarted) {
            notificationManager.notify(NOTIFICATION_ID, buildPersistentNotification(state))
        }
        bubbleController?.update(state)
    }

    private fun setupMediaSession() {
        runCatching {
            val session = MediaSession(this, "TasbihNoorMediaSession")
            session.setPlaybackToRemote(object : VolumeProvider(
                VOLUME_CONTROL_RELATIVE,
                100,
                50
            ) {
                override fun onAdjustVolume(direction: Int) {
                    if (direction > 0 && currentSettings.volumeKeyControlEnabled) {
                        togglePauseResume(fromVolumeKey = true)
                    }
                }
            })
            session.setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (TasbihStateHub.current().status != CounterStatus.COUNTING) {
                        togglePauseResume(fromVolumeKey = false)
                    }
                }

                override fun onPause() {
                    if (TasbihStateHub.current().status == CounterStatus.COUNTING) {
                        togglePauseResume(fromVolumeKey = false)
                    }
                }

                override fun onSkipToNext() {
                    switchToNextDhikr()
                }
            })
            session.isActive = true
            mediaSession = session
            updateMediaSessionState()
        }
    }

    private fun updateMediaSessionState() {
        val session = mediaSession ?: return
        val state = TasbihStateHub.current()
        runCatching {
            val playbackState = PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT
                )
                .setState(
                    if (state.status == CounterStatus.COUNTING) {
                        PlaybackState.STATE_PLAYING
                    } else {
                        PlaybackState.STATE_PAUSED
                    },
                    state.currentCount.toLong(),
                    if (state.status == CounterStatus.COUNTING) 1f else 0f
                )
                .build()
            session.setPlaybackState(playbackState)
            session.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, state.activeDhikrTitle)
                    .putString(
                        MediaMetadata.METADATA_KEY_ARTIST,
                        "${state.currentCount} / ${state.goal} • ${state.status.labelAr}"
                    )
                    .build()
            )
            session.isActive = state.serviceRunning
        }
    }

    /**
     * Gentle near-zero silent PCM loop while the service runs with Volume-Up control enabled
     * so Android keeps routing lock-screen Volume-Up button presses to our MediaSession.
     */
    private fun startSilentKeepAliveIfNeeded() {
        if (!currentSettings.volumeKeyControlEnabled || silentAudioJob?.isActive == true) return
        silentAudioJob = serviceScope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val sampleRate = 8000
                val bufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(1600)
                val silence = ByteArray(bufferSize)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()
                while (isActive && currentSettings.volumeKeyControlEnabled) {
                    track.write(silence, 0, silence.size)
                }
            } catch (_: Exception) {
                // Non-fatal on restricted audio devices
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    private fun stopSilentKeepAlive() {
        silentAudioJob?.cancel()
        silentAudioJob = null
    }

    private fun registerProximitySensor() {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY) ?: return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun unregisterProximitySensor() {
        runCatching { sensorManager.unregisterListener(this) }
        isNearProximity = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_PROXIMITY) return
        val maxRange = event.sensor.maximumRange
        val distance = event.values.firstOrNull() ?: return
        val nowNear = distance < minOf(maxRange, 4f)
        if (nowNear && !isNearProximity) {
            isNearProximity = true
            val now = System.currentTimeMillis()
            if (now - lastProximityTickMs >= 420L) {
                lastProximityTickMs = now
                if (TasbihStateHub.current().status == CounterStatus.COUNTING) {
                    performIncrement(fromManualTap = true)
                }
            }
        } else if (!nowNear) {
            isNearProximity = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        runCatching {
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "TasbihNoor::CountingWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(6L * 60L * 60L * 1000L) // Safe 6-hour max cap
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val counterChannel = NotificationChannel(
                CHANNEL_COUNTER_ID,
                getString(R.string.notification_channel_counter),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_counter_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            val milestoneChannel = NotificationChannel(
                CHANNEL_MILESTONE_ID,
                getString(R.string.notification_channel_milestones),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_milestones_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null) // Sound handled by TasbihSoundEngine with distinct chimes
                enableVibration(false)
            }
            notificationManager.createNotificationChannel(counterChannel)
            notificationManager.createNotificationChannel(milestoneChannel)
        }
    }

    private fun buildPersistentNotification(state: com.example.data.model.TasbihLiveState): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val togglePending = serviceActionPendingIntent(101, ACTION_TOGGLE_PAUSE)
        val resetPending = serviceActionPendingIntent(102, ACTION_RESET)
        val stopPending = serviceActionPendingIntent(103, ACTION_STOP)

        val toggleLabel = if (state.status == CounterStatus.COUNTING) {
            getString(R.string.action_pause)
        } else {
            getString(R.string.action_resume)
        }
        val toggleIcon = if (state.status == CounterStatus.COUNTING) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }

        val percent = if (state.goal > 0) {
            ((state.currentCount.toFloat() / state.goal.toFloat()) * 100).toInt().coerceIn(0, 100)
        } else {
            0
        }

        return NotificationCompat.Builder(this, CHANNEL_COUNTER_ID)
            .setSmallIcon(R.drawable.ic_stat_tasbih)
            .setContentTitle("${state.activeDhikrTitle}  •  ${state.currentCount} / ${state.goal}")
            .setContentText("${state.status.labelAr} (${state.countingMode.labelAr}) • زر رفع الصوت للإيقاف/الاستكمال")
            .setSubText("$percent%")
            .setProgress(state.goal.coerceAtLeast(1), state.currentCount.coerceAtMost(state.goal.coerceAtLeast(1)), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setColor(0xFF0E9B93.toInt())
            .setContentIntent(openPending)
            .addAction(toggleIcon, toggleLabel, togglePending)
            .addAction(android.R.drawable.ic_menu_revert, getString(R.string.action_reset), resetPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.action_stop), stopPending)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    private fun postMilestoneNotification(title: String, body: String) {
        val openPending = PendingIntent.getActivity(
            this,
            200,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_MILESTONE_ID)
            .setSmallIcon(R.drawable.ic_stat_tasbih)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFF13241C.toInt())
            .setContentIntent(openPending)
            .build()
        notificationManager.notify(MILESTONE_NOTIFICATION_ID, notif)
    }

    private fun serviceActionPendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(this, TasbihForegroundService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopSelfCleanly() {
        counterJob?.cancel()
        counterJob = null
        stopSilentKeepAlive()
        unregisterProximitySensor()
        releaseWakeLock()
        hideBubble()
        mediaSession?.isActive = false
        TasbihStateHub.update {
            it.copy(
                serviceRunning = false,
                status = CounterStatus.IDLE,
                bubbleVisible = false
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        isForegroundStarted = false
        stopSelf()
    }

    override fun onDestroy() {
        counterJob?.cancel()
        stopSilentKeepAlive()
        unregisterProximitySensor()
        releaseWakeLock()
        bubbleController?.hide()
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        serviceScope.cancel()
        TasbihStateHub.update {
            it.copy(serviceRunning = false, status = CounterStatus.IDLE, bubbleVisible = false)
        }
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_COUNTER_ID = "tasbih_persistent_counter"
        private const val CHANNEL_MILESTONE_ID = "tasbih_milestones"
        private const val NOTIFICATION_ID = 7001
        private const val MILESTONE_NOTIFICATION_ID = 7002

        const val ACTION_START = "com.example.tasbih.ACTION_START"
        const val ACTION_PAUSE = "com.example.tasbih.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.tasbih.ACTION_RESUME"
        const val ACTION_TOGGLE_PAUSE = "com.example.tasbih.ACTION_TOGGLE_PAUSE"
        const val ACTION_MANUAL_INCREMENT = "com.example.tasbih.ACTION_MANUAL_INCREMENT"
        const val ACTION_RESET = "com.example.tasbih.ACTION_RESET"
        const val ACTION_STOP = "com.example.tasbih.ACTION_STOP"
        const val ACTION_SELECT_DHIKR = "com.example.tasbih.ACTION_SELECT_DHIKR"
        const val ACTION_NEXT_DHIKR = "com.example.tasbih.ACTION_NEXT_DHIKR"
        const val ACTION_UPDATE_GOAL = "com.example.tasbih.ACTION_UPDATE_GOAL"
        const val ACTION_UPDATE_INTERVAL = "com.example.tasbih.ACTION_UPDATE_INTERVAL"
        const val ACTION_SHOW_BUBBLE = "com.example.tasbih.ACTION_SHOW_BUBBLE"
        const val ACTION_HIDE_BUBBLE = "com.example.tasbih.ACTION_HIDE_BUBBLE"
        const val ACTION_PREPARE_BACKGROUND = "com.example.tasbih.ACTION_PREPARE_BACKGROUND"

        const val EXTRA_DHIKR_ID = "extra_dhikr_id"
        const val EXTRA_GOAL = "extra_goal"
        const val EXTRA_INTERVAL_MS = "extra_interval_ms"
        const val EXTRA_FROM_VOLUME = "extra_from_volume"

        fun sendCommand(
            context: Context,
            action: String,
            extras: (Intent.() -> Unit)? = null
        ) {
            val intent = Intent(context, TasbihForegroundService::class.java).apply {
                this.action = action
                extras?.invoke(this)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
