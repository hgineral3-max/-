package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.DhikrStatEntity
import com.example.ui.DayBarPoint
import com.example.ui.TasbihUiState
import com.example.ui.components.formatArabicLong
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.LocalTasbihColors

@Composable
fun StatsScreen(
    state: TasbihUiState,
    onResetDhikrStats: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current
    var pendingResetDhikr by remember { mutableStateOf<DhikrStatEntity?>(null) }
    val maxTotal = (state.adhkar.maxOfOrNull { it.totalCount } ?: 1L).coerceAtLeast(1L)

    pendingResetDhikr?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingResetDhikr = null },
            title = { Text("تصفير إحصائيات الذكر؟") },
            text = {
                Text("سيتم تصفير العداد الحالي وإحصائيات اليوم والإجمالي لذكر \"${target.title}\".")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetDhikrStats(target.id)
                        pendingResetDhikr = null
                    }
                ) {
                    Text("تأكيد التصفير", color = cs.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetDhikr = null }) {
                    Text("إلغاء", color = cs.onSurface)
                }
            }
        )
    }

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
                    text = "إحصائيات التسبيح",
                    style = MaterialTheme.typography.headlineLarge,
                    color = cs.onSurface
                )
                Text(
                    text = "سجل مفصل لكل ذكر محفوظ محلياً على جهازك",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Top 3 Summary KPI cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryMetricCard(
                    title = "الإجمالي الكلي",
                    value = formatArabicLong(state.totalAllTime),
                    icon = Icons.Rounded.AutoGraph,
                    accent = ext.accentPrimary,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = "تسبيحات اليوم",
                    value = formatArabicNumber(state.totalToday),
                    icon = Icons.Rounded.Today,
                    accent = ext.accentTurquoise,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = "أهداف مكتملة",
                    value = formatArabicNumber(state.totalGoalsCompleted),
                    icon = Icons.Rounded.EmojiEvents,
                    accent = ext.accentPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-day trend bar chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = ext.accentTurquoise,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "نشاط آخر ٧ أيام",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    WeeklyBarsChart(
                        points = state.weeklyTrend,
                        barColor = ext.accentPrimary,
                        todayColor = ext.accentTurquoise,
                        trackColor = ext.ringTrack
                    )
                }
            }
        }

        item {
            Text(
                text = "تفصيل كل ذكر",
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(state.adhkar, key = { it.id }) { dhikr ->
            val share = if (state.totalAllTime > 0L) {
                ((dhikr.totalCount.toFloat() / state.totalAllTime.toFloat()) * 100f).toInt()
            } else {
                0
            }
            val barRatio = (dhikr.totalCount.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stat_card_${dhikr.id}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dhikr.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = "النسبة من الكلي: $share%",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatArabicLong(dhikr.totalCount),
                            style = MaterialTheme.typography.headlineMedium,
                            color = ext.accentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { pendingResetDhikr = dhikr },
                            modifier = Modifier.testTag("reset_stat_${dhikr.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "تصفير إحصائيات ${dhikr.title}",
                                tint = cs.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { barRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = ext.accentTurquoise,
                        trackColor = ext.ringTrack
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStatColumn("اليوم", formatArabicNumber(dhikr.todayCount), ext.accentTurquoise)
                        MiniStatColumn("الجلسة", "${formatArabicNumber(dhikr.currentCount)}/${formatArabicNumber(dhikr.selectedGoal)}", cs.onSurface)
                        MiniStatColumn("الأهداف المكتملة", formatArabicNumber(dhikr.goalsCompleted), ext.accentPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniStatColumn(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun WeeklyBarsChart(
    points: List<DayBarPoint>,
    barColor: Color,
    todayColor: Color,
    trackColor: Color
) {
    if (points.isEmpty()) {
        Text(
            text = "ابدأ بالتسبيح لتظهر إحصائياتك الأسبوعية هنا",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val maxVal = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val count = points.size
            val slotW = size.width / count
            val barW = slotW * 0.48f
            val corner = CornerRadius(10f, 10f)
            val usableH = size.height - 10f

            points.forEachIndexed { index, pt ->
                val x = index * slotW + (slotW - barW) / 2f
                // Background track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 6f),
                    size = Size(barW, usableH),
                    cornerRadius = corner
                )
                if (pt.count > 0) {
                    val ratio = (pt.count.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val h = usableH * ratio
                    drawRoundRect(
                        color = if (pt.isToday) todayColor else barColor,
                        topLeft = Offset(x, 6f + (usableH - h)),
                        size = Size(barW, h),
                        cornerRadius = corner
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (pt.count > 0) formatArabicNumber(pt.count) else "-",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.isToday) todayColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = pt.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
