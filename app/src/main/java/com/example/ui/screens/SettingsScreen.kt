package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.TasbihUiState
import com.example.ui.theme.LocalTasbihColors
import com.example.ui.theme.PureWhite

@Composable
fun SettingsScreen(
    state: TasbihUiState,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onToggleBubbleNow: () -> Unit,
    onAutoShowBubbleChange: (Boolean) -> Unit,
    onVolumeKeyChange: (Boolean) -> Unit,
    onTickSoundChange: (Boolean) -> Unit,
    onMilestoneSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onTickVolumeChange: (Float) -> Unit,
    onMilestoneVolumeChange: (Float) -> Unit,
    onTestTickSound: () -> Unit,
    onTestHundredSound: () -> Unit,
    onTestGoalSound: () -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = "الإعدادات والأذونات",
                    style = MaterialTheme.typography.headlineLarge,
                    color = cs.onSurface
                )
                Text(
                    text = "ضمان العمل في الخلفية والفقاعة العائمة والأصوات المميزة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // 1. Background Continuity & Permissions
        item {
            SectionCard(title = "العمل في الخلفية والفقاعة العائمة") {
                PermissionRow(
                    icon = Icons.Rounded.BubbleChart,
                    title = "الفقاعة العائمة فوق التطبيقات",
                    subtitle = if (state.system.overlayGranted) {
                        "الإذن مفعّل — ضغطة واحدة على الفقاعة للإيقاف أو الاستكمال"
                    } else {
                        "يتطلب إذن العرض فوق التطبيقات الأخرى"
                    },
                    granted = state.system.overlayGranted,
                    actionLabel = if (state.system.overlayGranted) {
                        if (state.live.bubbleVisible) "إخفاء الآن" else "إظهار الآن"
                    } else {
                        "تفعيل الإذن"
                    },
                    onClick = {
                        if (state.system.overlayGranted) onToggleBubbleNow() else onRequestOverlayPermission()
                    },
                    testTag = "settings_overlay_button"
                )

                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "تخطي تحسين البطارية",
                    subtitle = if (state.system.batteryIgnored) {
                        "تم الاستثناء بنجاح — يستمر العد دون توقف"
                    } else {
                        "استثنِ التطبيق حتى لا يوقفه النظام عند قفل الشاشة"
                    },
                    granted = state.system.batteryIgnored,
                    actionLabel = if (state.system.batteryIgnored) "مُفعّل" else "استثناء",
                    onClick = onRequestBatteryExemption,
                    testTag = "settings_battery_button"
                )

                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "الإشعار الدائم (شاشة القفل)",
                    subtitle = if (state.system.notificationGranted) {
                        "يعرض الذكر والعداد حتى عندما تكون الشاشة مغلقة"
                    } else {
                        "امنح إذن الإشعارات لعرض العداد دائماً"
                    },
                    granted = state.system.notificationGranted,
                    actionLabel = if (state.system.notificationGranted) "مُفعّل" else "سماح",
                    onClick = onRequestNotificationPermission,
                    testTag = "settings_notification_button"
                )

                Spacer(modifier = Modifier.height(8.dp))

                ToggleSettingRow(
                    icon = Icons.Rounded.BubbleChart,
                    title = "إظهار الفقاعة تلقائياً عند البدء",
                    subtitle = "تفتح الفقاعة العائمة فور تشغيل التسبيح",
                    checked = state.settings.autoShowBubble,
                    onCheckedChange = onAutoShowBubbleChange,
                    testTag = "toggle_auto_bubble"
                )
            }
        }

        // 2. Volume Up Hardware Key Control
        item {
            SectionCard(title = "التحكم بزر رفع الصوت") {
                ToggleSettingRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "إيقاف مؤقت / استكمال بزر رفع الصوت",
                    subtitle = "الضغطة الأولى توقف العداد مؤقتاً والضغطة الثانية تستكمل العد حتى في الخلفية",
                    checked = state.settings.volumeKeyControlEnabled,
                    onCheckedChange = onVolumeKeyChange,
                    testTag = "toggle_volume_control"
                )
            }
        }

        // 3. Audio Alerts (normal tick vs louder 100-dhikr vs loudest Goal Complete)
        item {
            SectionCard(title = "الأصوات والتنبيهات المميزة") {
                ToggleSettingRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "صوت تكة مع كل تسبيحة",
                    subtitle = "صوت نقرة تكة واضحة مع كل عد تلقائي أو يدوي",
                    checked = state.settings.tickSoundEnabled,
                    onCheckedChange = onTickSoundChange,
                    testTag = "toggle_tick_sound"
                )

                if (state.settings.tickSoundEnabled) {
                    SliderRow(
                        label = "مستوى صوت التسبيحة",
                        value = state.settings.tickVolume,
                        onValueChange = onTickVolumeChange,
                        accent = ext.accentPrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                ToggleSettingRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "صوت مختلف أعلى عند المئات والهدف",
                    subtitle = "نغمة خاصة عند كل ١٠٠ ذكر ونغمة أعلى ومميزة عند إتمام الهدف",
                    checked = state.settings.milestoneSoundEnabled,
                    onCheckedChange = onMilestoneSoundChange,
                    testTag = "toggle_milestone_sound"
                )

                if (state.settings.milestoneSoundEnabled) {
                    SliderRow(
                        label = "مستوى صوت المائة والهدف",
                        value = state.settings.milestoneVolume,
                        onValueChange = onMilestoneVolumeChange,
                        accent = ext.accentTurquoise
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestTickSound,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_tick_sound_button"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Text(
                            text = "تجربة التكة",
                            color = cs.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onTestHundredSound,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_hundred_sound_button"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                        border = BorderStroke(1.dp, ext.accentPrimary)
                    ) {
                        Text(
                            text = "صوت ١٠٠",
                            color = cs.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onTestGoalSound,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_goal_sound_button"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.accentTurquoise,
                            contentColor = PureWhite
                        )
                    ) {
                        Text(
                            text = "صوت الهدف",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ToggleSettingRow(
                    icon = Icons.Rounded.Vibration,
                    title = "الاهتزاز عند العد والأهداف",
                    subtitle = "اهتزاز مميز عند الوصول لكل ١٠٠ ذكر أو إنهاء الهدف",
                    checked = state.settings.vibrationEnabled,
                    onCheckedChange = onVibrationChange,
                    testTag = "toggle_vibration"
                )
            }
        }

        // 4. Appearance
        item {
            SectionCard(title = "المظهر والألوان") {
                ToggleSettingRow(
                    icon = Icons.Rounded.DarkMode,
                    title = "الوضع الداكن (أخضر مائل للأسود)",
                    subtitle = "إيقاف هذا الخيار يُفعّل الأبيض والبني الخفيف مع التركواز",
                    checked = state.settings.darkThemeEnabled,
                    onCheckedChange = onDarkThemeChange,
                    testTag = "toggle_dark_theme"
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ext.accentPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ext.warmSandContainer,
        border = BorderStroke(1.dp, if (granted) ext.accentTurquoise.copy(alpha = 0.5f) else ext.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = (if (granted) ext.accentTurquoise else ext.accentPrimary).copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) ext.accentTurquoise else ext.accentPrimary,
                    modifier = Modifier.padding(9.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface
                    )
                    Icon(
                        imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (granted) ext.accentTurquoise else ext.pausedAmber,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            Button(
                onClick = onClick,
                modifier = Modifier.testTag(testTag),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (granted) cs.secondaryContainer else ext.accentPrimary,
                    contentColor = if (granted) cs.onSurface else ext.onAccentPrimary
                )
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) ext.accentTurquoise else cs.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurface,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = ext.accentTurquoise,
                uncheckedThumbColor = cs.onSurfaceVariant,
                uncheckedTrackColor = ext.warmSandContainer
            )
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(start = 32.dp, top = 2.dp, bottom = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.1f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = cs.surfaceVariant
            )
        )
    }
}
