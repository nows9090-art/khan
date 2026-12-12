package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.domain.DailyScorePoint
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.MintAccent
import com.example.ui.theme.NavyCardBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import com.example.utils.PersianNumberUtils
import kotlinx.coroutines.delay

@Composable
fun AppikdiaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NavySurface,
    borderColor: Color = NavyCardBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content,
        )
    }
}

@Composable
fun AppIconImage(
    drawable: Drawable?,
    appName: String,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(drawable) {
        runCatching { drawable?.toBitmap(width = 96, height = 96)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = appName,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(NavySurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = appName,
                tint = VioletBright,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun FocusScoreCircularRing(
    score: Int,
    deltaFromYesterday: Int,
    modifier: Modifier = Modifier,
) {
    val clamped = score.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 280f,
        animationSpec = tween(durationMillis = 700),
        label = "focus_score_arc",
    )

    val ringColors = when {
        clamped >= 75 -> listOf(MintAccent, VioletBright)
        clamped >= 45 -> listOf(VioletPrimary, VioletBright)
        else -> listOf(AmberWarning, RoseDanger)
    }

    Box(
        modifier = modifier.size(148.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            drawArc(
                color = Color(0xFF1E294D),
                startAngle = 130f,
                sweepAngle = 280f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(ringColors),
                startAngle = 130f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = PersianNumberUtils.formatInt(clamped),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(
                text = "از ۱۰۰",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val deltaText = when {
                deltaFromYesterday > 0 -> "+${PersianNumberUtils.formatInt(deltaFromYesterday)}"
                deltaFromYesterday < 0 -> PersianNumberUtils.formatInt(deltaFromYesterday)
                else -> "۰"
            }
            val deltaColor = when {
                deltaFromYesterday > 0 -> MintAccent
                deltaFromYesterday < 0 -> RoseDanger
                else -> TextMuted
            }
            Text(
                text = "نسبت به دیروز: $deltaText",
                style = MaterialTheme.typography.labelSmall,
                color = deltaColor,
            )
        }
    }
}

@Composable
fun WeeklyUsageBarChart(
    points: List<DailyScorePoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "هنوز داده هفتگی ثبت نشده است",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        }
        return
    }

    val maxMinutes = points.maxOfOrNull { it.usageMinutes }?.coerceAtLeast(30) ?: 60

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
        ) {
            val barCount = points.size
            val totalWidth = size.width
            val slotWidth = totalWidth / barCount
            val barWidth = (slotWidth * 0.44f).coerceAtMost(28.dp.toPx())
            val chartHeight = size.height - 8.dp.toPx()

            points.forEachIndexed { index, point ->
                val ratio = (point.usageMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.06f, 1f)
                val barHeight = chartHeight * ratio
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = chartHeight - barHeight

                // Track background
                drawRoundRect(
                    color = Color(0xFF1A2342),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(12f, 12f),
                )

                val isLast = index == points.lastIndex
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        if (isLast) listOf(MintAccent, VioletPrimary) else listOf(VioletBright, VioletPrimary),
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(12f, 12f),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEachIndexed { index, point ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = point.dayShortFa,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (index == points.lastIndex) MintAccent else TextSecondary,
                    )
                    Text(
                        text = "${PersianNumberUtils.formatInt(point.usageMinutes)}د",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun HourlyDistributionChart(
    hourlyMinutes: List<Int>,
    modifier: Modifier = Modifier,
) {
    val maxVal = hourlyMinutes.maxOrNull()?.coerceAtLeast(10) ?: 10
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
        ) {
            val count = 24
            val slot = size.width / count
            val barW = (slot * 0.58f).coerceAtLeast(4f)
            for (h in 0 until count) {
                val mins = hourlyMinutes.getOrElse(h) { 0 }
                val ratio = (mins.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                val hPx = size.height * ratio
                val isLateNight = h >= 22 || h < 4
                drawRoundRect(
                    color = if (mins == 0) Color(0xFF1B2444) else if (isLateNight) RoseDanger else VioletBright,
                    topLeft = Offset(h * slot + (slot - barW) / 2f, size.height - hPx),
                    size = Size(barW, hPx),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("۰۰", "۰۶", "۱۲", "۱۸", "۲۳").forEach { label ->
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun CoolingOffConfirmationDialog(
    title: String,
    message: String,
    coolingSeconds: Int,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit,
) {
    var remaining by remember(coolingSeconds) { mutableIntStateOf(coolingSeconds.coerceAtLeast(5)) }

    LaunchedEffect(coolingSeconds) {
        while (remaining > 0) {
            delay(1000L)
            remaining -= 1
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AmberWarning.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockClock,
                    contentDescription = null,
                    tint = AmberWarning,
                )
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmed,
                enabled = remaining == 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberWarning,
                    contentColor = DeepBlack,
                ),
            ) {
                Text(
                    text = if (remaining == 0) {
                        confirmLabel
                    } else {
                        "صبر کنید (${PersianNumberUtils.formatInt(remaining)} ثانیه)"
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = TextSecondary)
            }
        },
    )
}
