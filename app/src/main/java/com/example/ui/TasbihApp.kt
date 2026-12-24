package com.example.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.CounterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalTasbihColors
import com.example.ui.theme.TasbihNoorTheme
import com.example.util.SystemPermissionsHelper

private enum class TasbihTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    COUNTER(R.string.nav_tasbih, Icons.Rounded.RadioButtonChecked, Icons.Outlined.RadioButtonChecked, "nav_counter"),
    ADHKAR(R.string.nav_adhkar, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_adhkar"),
    STATS(R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings")
}

@Composable
fun TasbihApp(viewModel: TasbihViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentTab by rememberSaveable { mutableStateOf(TasbihTab.COUNTER) }

    // Refresh overlay / battery / notification permissions when returning from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemStatus()
        if (!granted) {
            Toast.makeText(
                context,
                "يرجى تفعيل الإشعارات لعرض العداد دائماً على شاشة القفل",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SystemPermissionsHelper.hasNotificationPermission(context)
        ) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshSystemStatus()
        }
    }

    val openOverlaySettings: () -> Unit = {
        runCatching {
            context.startActivity(SystemPermissionsHelper.createOverlayPermissionIntent(context))
        }.onFailure {
            Toast.makeText(context, "افتح إعدادات التطبيق لتفعيل العرض فوق التطبيقات", Toast.LENGTH_SHORT).show()
        }
    }

    val openBatteryOptimization: () -> Unit = {
        runCatching {
            context.startActivity(SystemPermissionsHelper.createBatteryOptimizationIntent(context))
        }.onFailure {
            runCatching {
                context.startActivity(SystemPermissionsHelper.createBatterySettingsFallbackIntent())
            }
        }
    }

    val handleToggleBubble: () -> Unit = {
        if (!SystemPermissionsHelper.canDrawOverlays(context)) {
            Toast.makeText(context, "فعّل إذن الظهور فوق التطبيقات أولاً", Toast.LENGTH_SHORT).show()
            openOverlaySettings()
        } else {
            val nextShow = !uiState.live.bubbleVisible
            viewModel.toggleBubble(nextShow)
        }
    }

    val handleStartOrToggle: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SystemPermissionsHelper.hasNotificationPermission(context)
        ) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.startOrToggleCounting()
    }

    // Back gesture from secondary tabs returns to Home counter tab
    BackHandler(enabled = currentTab != TasbihTab.COUNTER) {
        currentTab = TasbihTab.COUNTER
    }

    TasbihNoorTheme(darkTheme = uiState.settings.darkThemeEnabled) {
        val cs = MaterialTheme.colorScheme
        val ext = LocalTasbihColors.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = cs.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = cs.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            TasbihTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ext.onAccentPrimary,
                                        selectedTextColor = ext.accentPrimary,
                                        indicatorColor = ext.accentPrimary,
                                        unselectedIconColor = cs.onSurfaceVariant,
                                        unselectedTextColor = cs.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = cs.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            TasbihTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ext.onAccentPrimary,
                                        selectedTextColor = ext.accentPrimary,
                                        indicatorColor = ext.accentPrimary,
                                        unselectedIconColor = cs.onSurfaceVariant,
                                        unselectedTextColor = cs.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                TasbihTab.COUNTER -> CounterScreen(
                                    state = uiState,
                                    onStartOrToggle = handleStartOrToggle,
                                    onStopService = viewModel::stopService,
                                    onManualIncrement = viewModel::manualIncrement,
                                    onReset = viewModel::resetCurrentCount,
                                    onNextDhikr = viewModel::nextDhikr,
                                    onSelectGoal = viewModel::updateGoal,
                                    onSelectMode = viewModel::setCountingMode,
                                    onIntervalChange = viewModel::updateIntervalMs,
                                    onToggleBubble = handleToggleBubble,
                                    onRequestOverlayPermission = openOverlaySettings,
                                    onRequestBatteryExemption = openBatteryOptimization,
                                    onDismissMilestone = viewModel::dismissMilestoneBanner,
                                    onOpenAdhkarTab = { currentTab = TasbihTab.ADHKAR }
                                )

                                TasbihTab.ADHKAR -> AdhkarScreen(
                                    state = uiState,
                                    onSelectDhikr = { dhikr, startNow ->
                                        viewModel.selectDhikr(dhikr, startImmediately = startNow)
                                        currentTab = TasbihTab.COUNTER
                                    }
                                )

                                TasbihTab.STATS -> StatsScreen(
                                    state = uiState,
                                    onResetDhikrStats = viewModel::resetSingleDhikrStats
                                )

                                TasbihTab.SETTINGS -> SettingsScreen(
                                    state = uiState,
                                    onRequestOverlayPermission = openOverlaySettings,
                                    onRequestBatteryExemption = openBatteryOptimization,
                                    onRequestNotificationPermission = requestNotifications,
                                    onToggleBubbleNow = handleToggleBubble,
                                    onAutoShowBubbleChange = viewModel::setAutoShowBubble,
                                    onVolumeKeyChange = viewModel::setVolumeKeyControlEnabled,
                                    onTickSoundChange = viewModel::setTickSoundEnabled,
                                    onMilestoneSoundChange = viewModel::setMilestoneSoundEnabled,
                                    onVibrationChange = viewModel::setVibrationEnabled,
                                    onTickVolumeChange = viewModel::setTickVolume,
                                    onMilestoneVolumeChange = viewModel::setMilestoneVolume,
                                    onTestTickSound = viewModel::testTickSound,
                                    onTestHundredSound = viewModel::testHundredSound,
                                    onTestGoalSound = viewModel::testGoalCompleteSound,
                                    onDarkThemeChange = viewModel::setDarkThemeEnabled
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
