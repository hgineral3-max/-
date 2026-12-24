package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CounterStatus
import com.example.data.model.CountingMode
import com.example.data.model.MilestoneType
import com.example.data.model.TasbihGoals
import com.example.ui.TasbihUiState
import com.example.ui.components.TasbihRingGauge
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.ForestBlackGreen
import com.example.ui.theme.LocalTasbihColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmWhiteBg
import java.util.Locale

@Composable
fun CounterScreen(
    state: TasbihUiState,
    onStartOrToggle: () -> Unit,
    onStopService: () -> Unit,
    onManualIncrement: () -> Unit,
    onReset: () -> Unit,
    onNextDhikr: () -> Unit,
    onSelectGoal: (Int) -> Unit,
    onSelectMode: (CountingMode) -> Unit,
    onIntervalChange: (Long) -> Unit,
    onToggleBubble: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onDismissMilestone: () -> Unit,
    onOpenAdhkarTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTasbihColors.current
    val cs = MaterialTheme.colorScheme
    val activeDhikr = state.activeDhikr
    val currentCount = if (state.live.serviceRunning || state.live.activeDhikrId == activeDhikr?.id) {
        state.live.currentCount
    } else {
        activeDhikr?.currentCount ?: 0
    }
    val goal = activeDhikr?.selectedGoal ?: state.live.goal
    val intervalMs = activeDhikr?.intervalMs ?: state.live.intervalMs
    val title = activeDhikr?.title ?: state.live.activeDhikrTitle
    val fullText = activeDhikr?.fullText ?: title

    val status = state.live.status
    val isCounting = status == CounterStatus.COUNTING
    val isPaused = status == CounterStatus.PAUSED
    val isRunning = state.live.serviceRunning

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Editorial Arch Hero Card with Warm Off-White, Soft Light Brown, Turquoise & Greenish-Black
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(28.dp),
            color = cs.surface,
            border = BorderStroke(1.2.dp, ext.cardBorder),
            shadowElevation = if (ext.isDark) 0.dp else 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_tasbih_banner_warm)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_tasbih_banner_warm,
                    contentDescription = stringResource(R.string.cd_banner_art),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(162.dp)
                )
                // Soft veil ensuring razor-sharp contrast in both warm light & deep forest dark modes
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            if (ext.isDark) {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ForestBlackGreen.copy(alpha = 0.68f),
                                        ForestBlackGreen.copy(alpha = 0.88f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        WarmWhiteBg.copy(alpha = 0.56f),
                                        WarmWhiteBg.copy(alpha = 0.86f)
                                    )
                                )
                            }
                        )
                )

                val heroInk = if (ext.isDark) PureWhite else ForestBlackGreen
                val heroSubInk = if (ext.isDark) PureWhite.copy(alpha = 0.85f) else ForestBlackGreen.copy(alpha = 0.78f)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (ext.isDark) {
                                ForestBlackGreen.copy(alpha = 0.65f)
                            } else {
                                PureWhite.copy(alpha = 0.88f)
                            },
                            border = BorderStroke(
                                1.2.dp,
                                when {
                                    isCounting -> ext.accentTurquoise
                                    isPaused -> ext.pausedAmber
                                    else -> ext.cardBorder
                                }
                            ),
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCounting -> ext.accentTurquoise
                                                isPaused -> ext.pausedAmber
                                                else -> ext.accentPrimary
                                            }
                                        )
                                )
                                Text(
                                    text = status.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroInk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        TextButton(
                            onClick = onOpenAdhkarTab,
                            modifier = Modifier.testTag("change_dhikr_button")
                        ) {
                            Text(
                                text = "تغيير الذكر",
                                color = ext.accentTurquoise,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = heroInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (fullText != title) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = fullText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = heroSubInk,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Milestone celebration banner
        AnimatedVisibility(
            visible = state.activeMilestoneBanner != null,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            state.activeMilestoneBanner?.let { event ->
                val isGoal = event.type == MilestoneType.GOAL_COMPLETE
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isGoal) cs.secondaryContainer else ext.warmSandContainer,
                    border = BorderStroke(1.2.dp, if (isGoal) ext.accentTurquoise else ext.accentPrimary)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isGoal) Icons.Rounded.Celebration else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isGoal) ext.accentTurquoise else ext.accentPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGoal) "ما شاء الله! اكتمل الهدف" else "تم إتمام مائة جديدة",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface
                            )
                            Text(
                                text = "${event.dhikrTitle} • ${formatArabicNumber(event.count)} تسبيحة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onDismissMilestone,
                            modifier = Modifier.testTag("dismiss_milestone_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق التنبيه",
                                tint = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Volume key toggle pulse badge
        AnimatedVisibility(visible = state.volumeFeedbackVisible) {
            Surface(
                modifier = Modifier.padding(top = 10.dp),
                shape = CircleShape,
                color = cs.secondaryContainer,
                border = BorderStroke(1.dp, ext.accentTurquoise)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = ext.accentTurquoise,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isCounting) "تم الاستكمال بزر رفع الصوت" else "تم الإيقاف المؤقت بزر رفع الصوت",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Main circular Tasbih Ring Gauge
        TasbihRingGauge(
            count = currentCount,
            goal = goal,
            status = status,
            dhikrTitle = title,
            onTap = onManualIncrement
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Primary Start / Pause / Resume Control Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onStartOrToggle,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("primary_toggle_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCounting) ext.accentTurquoise else ext.accentPrimary,
                    contentColor = if (isCounting) PureWhite else ext.onAccentPrimary
                )
            ) {
                Icon(
                    imageVector = if (isCounting) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_toggle_pause),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = when {
                        isCounting -> "إيقاف مؤقت"
                        isPaused -> "استكمال العد"
                        else -> "ابدأ بدون لمس"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isRunning) {
                Surface(
                    onClick = onStopService,
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.2.dp, ext.cardBorder),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("stop_service_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.action_stop),
                            tint = cs.error,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Secondary action pills: +1, Reset, Next, Floating Bubble
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionTileButton(
                icon = Icons.Rounded.Add,
                label = "عد +١",
                accent = ext.accentTurquoise,
                onClick = onManualIncrement,
                testTag = "manual_increment_button",
                modifier = Modifier.weight(1f)
            )
            ActionTileButton(
                icon = Icons.Rounded.Refresh,
                label = "تصفير",
                accent = cs.onSurfaceVariant,
                onClick = onReset,
                testTag = "reset_counter_button",
                modifier = Modifier.weight(1f)
            )
            ActionTileButton(
                icon = Icons.Rounded.SkipNext,
                label = "التالي",
                accent = ext.accentPrimary,
                onClick = onNextDhikr,
                testTag = "next_dhikr_button",
                modifier = Modifier.weight(1f)
            )
            ActionTileButton(
                icon = Icons.Rounded.BubbleChart,
                label = if (state.live.bubbleVisible) "إخفاء" else "الفقاعة",
                accent = if (state.live.bubbleVisible) ext.accentTurquoise else ext.accentPrimary,
                onClick = onToggleBubble,
                testTag = "bubble_toggle_button",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Goal selector card (exact 11 goals)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(vertical = 14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الهدف المطلوب",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = "${formatArabicNumber(goal)} تسبيحة",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.accentTurquoise,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TasbihGoals.ALL) { target ->
                        val selected = target == goal
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGoal(target) },
                            modifier = Modifier.testTag("goal_chip_$target"),
                            label = {
                                Text(
                                    text = formatArabicNumber(target),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.accentPrimary,
                                selectedLabelColor = ext.onAccentPrimary,
                                containerColor = ext.warmSandContainer,
                                labelColor = cs.onSurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ext.cardBorder,
                                selectedBorderColor = ext.accentPrimary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hands-free Counting Mode & Speed Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = ext.accentTurquoise,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "وضع العد بدون لمس",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountingMode.entries.forEach { mode ->
                        val selected = state.settings.countingMode == mode
                        Surface(
                            onClick = { onSelectMode(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_${mode.name.lowercase(Locale.US)}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) cs.secondaryContainer else ext.warmSandContainer,
                            border = BorderStroke(
                                1.2.dp,
                                if (selected) ext.accentTurquoise else ext.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (mode == CountingMode.AUTO) {
                                        Icons.Rounded.Speed
                                    } else {
                                        Icons.Rounded.Sensors
                                    },
                                    contentDescription = null,
                                    tint = if (selected) ext.accentTurquoise else cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = mode.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (state.settings.countingMode == CountingMode.AUTO) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val sec = intervalMs / 1000f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "المدة بين كل تسبيحة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f ثانية", sec),
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.accentTurquoise
                        )
                    }
                    Slider(
                        value = sec.coerceIn(0.6f, 10f),
                        onValueChange = { onIntervalChange((it * 1000f).toLong()) },
                        valueRange = 0.6f..10f,
                        steps = 18,
                        modifier = Modifier.testTag("speed_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = ext.accentTurquoise,
                            activeTrackColor = ext.accentTurquoise,
                            inactiveTrackColor = ext.ringTrack
                        )
                    )
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = CountingMode.PROXIMITY.subtitleAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.warmSandContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = ext.accentTurquoise,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "ضغطة واحدة على الفقاعة العائمة أو زر رفع الصوت للإيقاف المؤقت / الاستكمال",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurface
                        )
                    }
                }
            }
        }

        // Quick readiness reminder cards if Overlay or Battery Optimization needs setup
        if (!state.system.overlayGranted || !state.system.batteryIgnored) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, ext.accentTurquoise.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "لتشغيل الفقاعة والعمل دون توقف في الخلفية:",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.accentTurquoise
                    )
                    if (!state.system.overlayGranted) {
                        OutlinedButton(
                            onClick = onRequestOverlayPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_overlay_perm_button"),
                            border = BorderStroke(1.dp, ext.accentPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = ext.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "تفعيل إذن الفقاعة العائمة فوق التطبيقات",
                                color = cs.onSurface
                            )
                        }
                    }
                    if (!state.system.batteryIgnored) {
                        OutlinedButton(
                            onClick = onRequestBatteryExemption,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_battery_perm_button"),
                            border = BorderStroke(1.dp, ext.accentTurquoise)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = ext.accentTurquoise,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "تخطي تحسين البطارية للعمل المستمر",
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun ActionTileButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
