package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CounterStatus
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalTasbihColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TasbihRingGauge(
    count: Int,
    goal: Int,
    status: CounterStatus,
    dhikrTitle: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeGoal = goal.coerceAtLeast(1)
    val rawProgress = (count.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tasbih_ring_progress"
    )

    val ext = LocalTasbihColors.current
    val colorScheme = MaterialTheme.colorScheme
    val isCounting = status == CounterStatus.COUNTING
    val isPaused = status == CounterStatus.PAUSED
    val goalReached = count >= safeGoal

    val pulseTransition = rememberInfiniteTransition(label = "tasbih_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val percent = ((count.toFloat() / safeGoal.toFloat()) * 100f).toInt().coerceIn(0, 999)
    val nextHundred = ((count / 100) + 1) * 100
    val remainingToHundred = nextHundred - count

    val countFontSize = when {
        count >= 10000 -> 44.sp
        count >= 1000 -> 52.sp
        else -> 62.sp
    }

    Box(
        modifier = modifier
            .widthIn(max = 286.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .testTag("tasbih_ring_gauge")
            .semantics {
                contentDescription = "عداد $dhikrTitle: $count من $safeGoal"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = ext.accentTurquoise),
                onClick = onTap
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasSize = minOf(size.width, size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = canvasSize / 2f
            val strokeWidth = canvasSize * 0.068f
            val ringRadius = outerRadius - strokeWidth * 1.48f

            // Soft ambient turquoise glow while counting or when goal completed
            if (isCounting || goalReached) {
                val glowColor = if (goalReached) ext.accentTurquoise else ext.accentTurquoise
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = if (isCounting) glowAlpha else 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = outerRadius
                    ),
                    radius = outerRadius,
                    center = center
                )
            }

            // Inner warm cream/forest disc with crisp subtle border
            drawCircle(
                color = colorScheme.surface,
                radius = ringRadius - strokeWidth * 0.72f,
                center = center
            )
            drawCircle(
                color = ext.cardBorder.copy(alpha = 0.7f),
                radius = ringRadius - strokeWidth * 0.72f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // 33 prayer bead markers around the outer bezel
            val beadCount = 33
            val beadRingRadius = outerRadius - strokeWidth * 0.42f
            val filledBeads = (animatedProgress * beadCount).toInt()
            for (i in 0 until beadCount) {
                val angleRad = (-90.0 + (i * 360.0 / beadCount)) * PI / 180.0
                val bx = center.x + beadRingRadius * cos(angleRad).toFloat()
                val by = center.y + beadRingRadius * sin(angleRad).toFloat()
                val beadColor = when {
                    i < filledBeads && goalReached -> ext.accentTurquoise
                    i < filledBeads -> ext.accentPrimary
                    else -> ext.ringTrack.copy(alpha = 0.9f)
                }
                drawCircle(
                    color = beadColor,
                    radius = if (i % 11 == 0) 4.2.dp.toPx() else 2.5.dp.toPx(),
                    center = Offset(bx, by)
                )
            }

            // Progress ring track in warm light sand / deep forest
            val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            drawArc(
                color = ext.ringTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Sweep arc gradient (Deep Greenish-Black -> Turquoise)
            val activeSweep = (animatedProgress * 360f).coerceAtLeast(if (count > 0) 3f else 0f)
            if (activeSweep > 0f) {
                val brush = when {
                    isPaused -> Brush.sweepGradient(
                        colors = listOf(ext.pausedAmber, ext.accentTurquoise, ext.pausedAmber),
                        center = center
                    )
                    goalReached -> Brush.sweepGradient(
                        colors = listOf(ext.accentTurquoise, ext.accentPrimary, ext.accentTurquoise),
                        center = center
                    )
                    else -> Brush.sweepGradient(
                        colors = listOf(ext.accentPrimary, ext.accentTurquoise, ext.accentPrimary),
                        center = center
                    )
                }
                drawArc(
                    brush = brush,
                    startAngle = -90f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Radiant bead indicator at leading edge
                val endAngleRad = (-90.0 + activeSweep.toDouble()) * PI / 180.0
                val headX = center.x + ringRadius * cos(endAngleRad).toFloat()
                val headY = center.y + ringRadius * sin(endAngleRad).toFloat()
                drawCircle(
                    color = colorScheme.surface,
                    radius = strokeWidth * 0.44f,
                    center = Offset(headX, headY)
                )
                drawCircle(
                    color = if (isPaused) ext.pausedAmber else ext.accentTurquoise,
                    radius = strokeWidth * 0.25f,
                    center = Offset(headX, headY)
                )
            }
        }

        // Center content column
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = if (goalReached) {
                    ext.accentTurquoise.copy(alpha = 0.16f)
                } else {
                    ext.warmSandContainer
                },
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = if (goalReached) ext.accentTurquoise else ext.accentPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (goalReached) "تم الهدف" else "$percent%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (goalReached) ext.accentTurquoise else colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = formatArabicNumber(count),
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = countFontSize,
                lineHeight = countFontSize * 1.08f,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Text(
                text = "من ${formatArabicNumber(safeGoal)}",
                style = MaterialTheme.typography.titleMedium,
                color = ext.accentTurquoise,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (safeGoal >= 100 && !goalReached) {
                    "باقي $remainingToHundred للمائة التالية"
                } else {
                    "المس الدائرة للعد اليدوي"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

fun formatArabicNumber(number: Int): String = String.format(java.util.Locale.US, "%,d", number)

fun formatArabicLong(number: Long): String = String.format(java.util.Locale.US, "%,d", number)
