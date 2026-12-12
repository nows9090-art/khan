package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.UsageRecord
import com.example.domain.AttemptOutcome
import com.example.domain.FocusScoreSummary
import com.example.domain.ReportPeriod
import com.example.ui.components.AppikdiaCard
import com.example.ui.components.HourlyDistributionChart
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeeklyUsageBarChart
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.MintAccent
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import com.example.utils.PersianDateUtils
import com.example.utils.PersianNumberUtils

@Composable
fun ReportsScreen(
    usageRecords: List<UsageRecord>,
    launchAttempts: List<LaunchAttempt>,
    focusSessions: List<FocusSession>,
    focusScore: FocusScoreSummary,
    hourlyProfileProvider: (List<UsageRecord>) -> List<Int>,
) {
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.WEEKLY) }

    val cutoffKey = remember(selectedPeriod) {
        when (selectedPeriod) {
            ReportPeriod.DAILY -> PersianDateUtils.todayDateKey()
            ReportPeriod.WEEKLY -> PersianDateUtils.dateKeyFor(6)
            ReportPeriod.MONTHLY -> PersianDateUtils.dateKeyFor(29)
        }
    }

    val periodUsage = remember(usageRecords, cutoffKey) {
        usageRecords.filter { it.dateKey >= cutoffKey }
    }
    val periodAttempts = remember(launchAttempts, cutoffKey) {
        launchAttempts.filter { it.dateKey >= cutoffKey }
    }
    val periodFocus = remember(focusSessions, cutoffKey) {
        focusSessions.filter { it.dateKey >= cutoffKey }
    }

    val totalMinutes = (periodUsage.sumOf { it.totalDurationMillis } / 60_000L)
    val totalLaunches = periodUsage.sumOf { it.launchCount }
    val avgSessionMillis = if (totalLaunches > 0) periodUsage.sumOf { it.totalDurationMillis } / totalLaunches else 0L
    val shortReopens = periodUsage.sumOf { it.shortReopenCount }
    val cancelledCount = periodAttempts.count { it.outcome == AttemptOutcome.CANCELLED }
    val delayedProceedCount = periodAttempts.count { it.outcome == AttemptOutcome.PROCEEDED_AFTER_DELAY }
    val blockedCount = periodAttempts.count { it.outcome == AttemptOutcome.BLOCKED }
    val completedFocusCount = periodFocus.count { it.completed }
    val improvementPct = remember(focusScore) {
        if (focusScore.yesterdayScore > 0) {
            ((focusScore.todayScore - focusScore.yesterdayScore) * 100) / focusScore.yesterdayScore
        } else {
            0
        }
    }

    val appBreakdown = remember(periodUsage) {
        periodUsage.groupBy { it.packageName }
            .map { (pkg, list) ->
                Triple(
                    list.firstOrNull()?.appName ?: pkg,
                    list.sumOf { it.totalDurationMillis },
                    list.sumOf { it.launchCount },
                )
            }
            .sortedByDescending { it.second }
            .take(10)
    }
    val maxAppMillis = appBreakdown.firstOrNull()?.second?.coerceAtLeast(60_000L) ?: 60_000L
    val hourlyProfile = remember(periodUsage) { hourlyProfileProvider(periodUsage) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepBlack, DarkNavy))),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "گزارش‌های تحلیلی رفتار دیجیتال",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "تمامی نمودارها از داده‌های واقعی ثبت‌شده روی دستگاه تولید می‌شوند",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.labelFa) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletPrimary,
                                selectedLabelColor = TextPrimary,
                                containerColor = NavySurface,
                                labelColor = TextSecondary,
                            ),
                        )
                    }
                }
            }

            // Key Analytics Summary
            item {
                AppikdiaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("خلاصه دوره ${selectedPeriod.labelFa}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            StatusBadge(
                                text = "تغییر امتیاز: ${if (improvementPct >= 0) "+" else ""}${PersianNumberUtils.formatPercent(improvementPct)}",
                                color = if (improvementPct >= 0) MintAccent else RoseDanger,
                            )
                        }

                        ReportStatRow("مجموع زمان استفاده", PersianNumberUtils.formatDurationMinutes(totalMinutes))
                        ReportStatRow("تعداد دفعات بازکردن", "${PersianNumberUtils.formatInt(totalLaunches)} نوبت")
                        ReportStatRow("میانگین طول هر نشست", PersianNumberUtils.formatMillisAsDuration(avgSessionMillis))
                        ReportStatRow("الگوی بازکردن تکراری (کمتر از ۵ دقیقه)", "${PersianNumberUtils.formatInt(shortReopens)} بار")
                        ReportStatRow("ورود پس از تأخیر", "${PersianNumberUtils.formatInt(delayedProceedCount)} مورد")
                        ReportStatRow("انصراف آگاهانه", "${PersianNumberUtils.formatInt(cancelledCount)} مورد")
                        ReportStatRow("تلاش‌های مسدودشده", "${PersianNumberUtils.formatInt(blockedCount)} مورد")
                        ReportStatRow("جلسات تمرکز تکمیل‌شده", "${PersianNumberUtils.formatInt(completedFocusCount)} جلسه")
                    }
                }
            }

            // Weekly trend chart
            item {
                AppikdiaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("روند مصرف ۷ روز اخیر", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        WeeklyUsageBarChart(points = focusScore.weeklyHistory)
                    }
                }
            }

            // 24-hour distribution
            item {
                AppikdiaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("توزیع ساعتی مصرف (۲۴ ساعت)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("قرمز = ساعات خواب", style = MaterialTheme.typography.labelSmall, color = RoseDanger)
                        }
                        HourlyDistributionChart(hourlyMinutes = hourlyProfile)
                    }
                }
            }

            // App-specific breakdown
            item {
                Text(
                    text = "تفکیک مصرف به تفکیک برنامه",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }

            if (appBreakdown.isEmpty()) {
                item {
                    AppikdiaCard(containerColor = NavySurfaceElevated) {
                        Text(
                            text = "در این بازه زمانی هنوز رکوردی ثبت نشده است. پس از اعطای دسترسی آمار استفاده، تفکیک برنامه‌ها اینجا نمایش داده می‌شود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                }
            } else {
                items(appBreakdown) { (appName, durationMillis, launches) ->
                    val ratio = (durationMillis.toFloat() / maxAppMillis.toFloat()).coerceIn(0.05f, 1f)
                    AppikdiaCard(containerColor = NavySurfaceElevated) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "${PersianNumberUtils.formatDurationMinutes(durationMillis / 60_000L)} (${PersianNumberUtils.formatInt(launches)} بار)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = VioletBright,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = VioletPrimary,
                                trackColor = DeepBlack,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    }
}
