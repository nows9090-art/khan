package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.database.BehavioralInsight
import com.example.database.DailyMission
import com.example.domain.FocusScoreSummary
import com.example.domain.InsightActionType
import com.example.domain.InsightSeverity
import com.example.ui.components.AppikdiaCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.MintAccent
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import com.example.utils.PersianNumberUtils

@Composable
fun CoachAndMissionsScreen(
    insights: List<BehavioralInsight>,
    missions: List<DailyMission>,
    focusScore: FocusScoreSummary,
    onApplyInsight: (BehavioralInsight) -> Unit,
    onDismissInsight: (BehavioralInsight) -> Unit,
    onNavigateReports: () -> Unit,
) {
    val completedMissions = missions.count { it.isCompleted }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = VioletBright,
                        modifier = Modifier.size(28.dp),
                    )
                    Column {
                        Text(
                            text = "مربی هوشمند من و مأموریت‌ها",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "تحلیل آفلاین مبتنی بر شواهد واقعی دستگاه",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                }
            }

            // Smart Coach Section
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletBright, modifier = Modifier.size(20.dp))
                    Text("تحلیل‌ها و پیشنهادهای مربی هوشمند", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
            }

            items(insights, key = { it.id }) { insight ->
                val badgeColor = when (insight.severity) {
                    InsightSeverity.POSITIVE -> MintAccent
                    InsightSeverity.WARNING -> AmberWarning
                    InsightSeverity.INFO -> VioletBright
                }
                AppikdiaCard(
                    containerColor = NavySurface,
                    borderColor = badgeColor.copy(alpha = 0.45f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusBadge(text = insight.category, color = badgeColor)
                            IconButton(
                                onClick = { onDismissInsight(insight) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "بستن پیشنهاد",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Text(
                            text = insight.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = insight.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Text(
                            text = insight.evidenceSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )

                        if (insight.actionType != InsightActionType.NONE && !insight.isApplied) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    if (insight.actionType == InsightActionType.VIEW_REPORTS) {
                                        onNavigateReports()
                                    } else {
                                        onApplyInsight(insight)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            ) {
                                Text(
                                    text = when (insight.actionType) {
                                        InsightActionType.SET_DELAY_30S -> "فعال‌سازی تأخیر ۳۰ ثانیه‌ای"
                                        InsightActionType.START_FOCUS_25M -> "شروع جلسه تمرکز ۲۵ دقیقه‌ای"
                                        InsightActionType.ENABLE_SLEEP_LIMIT -> "فعال‌سازی محدودیت ساعات خواب"
                                        InsightActionType.VIEW_REPORTS -> "مشاهده گزارش تحلیلی"
                                        InsightActionType.NONE -> ""
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        } else if (insight.isApplied) {
                            StatusBadge(text = "اعمال شده", color = MintAccent)
                        }
                    }
                }
            }

            // Daily Missions Section
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MintAccent, modifier = Modifier.size(22.dp))
                        Text("مأموریت‌های روزانه", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    StatusBadge(
                        text = "${PersianNumberUtils.formatInt(completedMissions)} از ${PersianNumberUtils.formatInt(missions.size)} تکمیل",
                        color = MintAccent,
                    )
                }
            }

            items(missions, key = { it.missionType.name }) { mission ->
                val progress = if (mission.targetValue > 0) {
                    (mission.currentValue.toFloat() / mission.targetValue.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                AppikdiaCard(
                    containerColor = if (mission.isCompleted) Color(0xFF0E252A) else NavySurfaceElevated,
                    borderColor = if (mission.isCompleted) MintAccent.copy(alpha = 0.5f) else Color(0xFF26335D),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (mission.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (mission.isCompleted) MintAccent else TextMuted,
                                )
                                Text(
                                    text = mission.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                            }
                            Text(
                                text = "${PersianNumberUtils.formatInt(mission.currentValue)}/${PersianNumberUtils.formatInt(mission.targetValue)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (mission.isCompleted) MintAccent else VioletBright,
                            )
                        }
                        Text(
                            text = mission.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (mission.isCompleted) MintAccent else VioletPrimary,
                            trackColor = DeepBlack,
                        )
                    }
                }
            }

            // Focus Score Breakdown & Formula Transparency
            item {
                Spacer(modifier = Modifier.height(6.dp))
                AppikdiaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "فرمول شفاف محاسبه امتیاز تمرکز (۰ تا ۱۰۰)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        ScorePillarRow("کنترل بازکردن غیرضروری", focusScore.launchControlScore, 25, VioletBright)
                        ScorePillarRow("پایبندی به سهمیه و محدودیت‌ها", focusScore.limitComplianceScore, 25, MintAccent)
                        ScorePillarRow("تکمیل جلسات تمرکز", focusScore.focusCompletionScore, 25, AmberWarning)
                        ScorePillarRow("کاهش مصرف نسبت به میانگین هفتگی", focusScore.usageReductionScore, 25, VioletPrimary)
                        Text(
                            text = "این امتیاز بدون بازی‌سازی فریبنده، مستقیماً از نسبت انصراف‌های آگاهانه، پرهیز از بازگشت‌های فوری، پایبندی به سقف روزانه، جلسات تمرکز و مقایسه مصرف با میانگین ۷ روز گذشته به دست می‌آید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScorePillarRow(
    label: String,
    score: Int,
    maxScore: Int,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
                text = "${PersianNumberUtils.formatInt(score)} از ${PersianNumberUtils.formatInt(maxScore)}",
                style = MaterialTheme.typography.labelLarge,
                color = color,
            )
        }
        LinearProgressIndicator(
            progress = { (score.toFloat() / maxScore.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = DeepBlack,
        )
    }
}
