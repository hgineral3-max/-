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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DhikrStatEntity
import com.example.ui.TasbihUiState
import com.example.ui.components.formatArabicLong
import com.example.ui.components.formatArabicNumber
import com.example.ui.theme.LocalTasbihColors
import com.example.ui.theme.PureWhite

@Composable
fun AdhkarScreen(
    state: TasbihUiState,
    onSelectDhikr: (DhikrStatEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalTasbihColors.current
    val activeId = state.activeDhikr?.id ?: state.settings.activeDhikrId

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
                    text = "قائمة الأذكار",
                    style = MaterialTheme.typography.headlineLarge,
                    color = cs.onSurface
                )
                Text(
                    text = "اختر أي ذكر للانتقال إليه مباشرة أو ابدأ العد التلقائي فوراً",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }
        }

        items(state.adhkar, key = { it.id }) { dhikr ->
            val isSelected = dhikr.id == activeId
            val progress = (dhikr.currentCount.toFloat() / dhikr.selectedGoal.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)

            Card(
                onClick = { onSelectDhikr(dhikr, false) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dhikr_card_${dhikr.id}"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) ext.warmSandContainer else cs.surface
                ),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) ext.accentTurquoise else ext.cardBorder
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "الذكر النشط",
                                        tint = ext.accentTurquoise,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = dhikr.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = cs.onSurface
                                )
                            }
                            if (dhikr.fullText != dhikr.title) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dhikr.fullText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.accentTurquoise
                                )
                            }
                        }

                        Spacer(modifier = Modifier.size(8.dp))

                        FilledIconButton(
                            onClick = { onSelectDhikr(dhikr, true) },
                            modifier = Modifier.testTag("start_dhikr_${dhikr.id}"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isSelected) ext.accentTurquoise else ext.accentPrimary,
                                contentColor = if (isSelected) PureWhite else ext.onAccentPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "بدء ${dhikr.title}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dhikr.virtue,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = if (progress >= 1f) ext.accentTurquoise else ext.accentPrimary,
                        trackColor = ext.ringTrack
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatChipPill(
                            icon = Icons.Rounded.Flag,
                            text = "${formatArabicNumber(dhikr.currentCount)}/${formatArabicNumber(dhikr.selectedGoal)}",
                            tint = ext.accentPrimary
                        )
                        StatChipPill(
                            icon = Icons.Rounded.Today,
                            text = "اليوم: ${formatArabicNumber(dhikr.todayCount)}",
                            tint = ext.accentTurquoise
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "الإجمالي ${formatArabicLong(dhikr.totalCount)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChipPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
