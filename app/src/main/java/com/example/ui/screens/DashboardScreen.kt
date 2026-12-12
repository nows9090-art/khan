package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.BehavioralInsight
import com.example.database.CommitmentLock
import com.example.database.FocusSession
import com.example.database.UserSettings
import com.example.domain.BehavioralMetricsSnapshot
import com.example.domain.FocusScoreSummary
import com.example.permissions.PermissionStatusSnapshot
import com.example.ui.components.AppikdiaCard
import com.example.ui.components.FocusScoreCircularRing
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeeklyUsageBarChart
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
import com.example.utils.PersianDateUtils
import com.example.utils.PersianNumberUtils

@Composable
fun DashboardScreen(
    permissionStatus: PermissionStatusSnapshot,
    settings: UserSettings,
    snapshot: BehavioralMetricsSnapshot,
    focusScore: FocusScoreSummary,
    topInsight: BehavioralInsight?,
    activeFocus: FocusSession?,
    activeLock: CommitmentLock?,
    nowMillis: Long,
    onRefresh: () -> Unit,
    onNavigatePermissions: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateApps: () -> Unit,
    onNavigateFocus: () -> Unit,
    onNavigateCoach: () -> Unit,
    onApplyInsight: (BehavioralInsight) -> Unit,
) {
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
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_appikdia_emblem),
                            contentDescription = "لوگوی اپیکدیا",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column {
                            Text(
                                text = "اپیکدیا",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = PersianDateUtils.formatJalaliToday(),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("dashboard_refresh_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "به‌روزرسانی آمار",
                                tint = TextSecondary,
                            )
                        }
                        IconButton(
                            onClick = onNavigatePermissions,
                            modifier = Modifier.testTag("dashboard_permissions_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = "مرکز مجوزها",
                                tint = if (permissionStatus.fullAnalyticsActive) MintAccent else AmberWarning,
                            )
                        }
                        IconButton(
                            onClick = onNavigateSettings,
                            modifier = Modifier.testTag("dashboard_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "تنظیمات و حریم خصوصی",
                                tint = TextSecondary,
                            )
                        }
                    }
                }
            }

            // Protection Status Banner
            item {
                val isProtectionFullyReady = settings.globalProtectionEnabled && permissionStatus.accessibilityEnabled
                val statusColor = when {
                    !settings.globalProtectionEnabled -> AmberWarning
                    isProtectionFullyReady && permissionStatus.usageAccessGranted -> MintAccent
                    isProtectionFullyReady -> VioletBright
                    else -> RoseDanger
                }
                val statusTitle = when {
                    !settings.globalProtectionEnabled -> "محافظت سراسری موقتاً متوقف است"
                    !permissionStatus.accessibilityEnabled -> "سرویس محافظت دسترس‌پذیری غیرفعال است"
                    !permissionStatus.usageAccessGranted -> "محافظت فعال • نیازمند دسترسی آمار استفاده"
                    else -> "سپَر محافظت اپیکدیا فعال و پایدار است"
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigatePermissions() }
                        .testTag("protection_status_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (isProtectionFullyReady) Icons.Rounded.Shield else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = statusColor,
                            )
                            Column {
                                Text(
                                    text = statusTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "برای بررسی یا تکمیل مجوزها لمس کنید",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        StatusBadge(
                            text = if (isProtectionFullyReady) "فعال" else "نیازمند اقدام",
                            color = statusColor,
                        )
                    }
                }
            }

            // Active Focus or Commitment Lock quick status
            if (activeFocus != null || activeLock != null) {
                item {
                    AppikdiaCard(
                        containerColor = Color(0xFF1A153A),
                        borderColor = VioletPrimary.copy(alpha = 0.6f),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeFocus != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CenterFocusStrong,
                                            contentDescription = null,
                                            tint = MintAccent,
                                        )
                                        Text(
                                            text = activeFocus.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                        )
                                    }
                                    Text(
                                        text = PersianDateUtils.formatTimeRemaining(activeFocus.endTimeMillis - nowMillis),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MintAccent,
                                    )
                                }
                            }
                            if (activeLock != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = AmberWarning,
                                        )
                                        Text(
                                            text = "قفل تعهد فعال",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                    Text(
                                        text = PersianDateUtils.formatTimeRemaining(activeLock.endTimeMillis - nowMillis),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AmberWarning,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Circular Focus Score Hero Card
            item {
                AppikdiaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "امتیاز تمرکز امروز",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "میانگین هفتگی: ${PersianNumberUtils.formatInt(focusScore.weeklyAverage)} از ۱۰۰",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VioletBright,
                            )
                            Text(
                                text = "بر اساس کنترل بازکردن، پایبندی به سهمیه، جلسات تمرکز و کاهش مصرف حواس‌پرت‌کن.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                            OutlinedButton(
                                onClick = onNavigateCoach,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(40.dp),
                            ) {
                                Text(
                                    text = "تحلیل جزئیات امتیاز",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.size(12.dp))

                        FocusScoreCircularRing(
                            score = focusScore.todayScore,
                            deltaFromYesterday = focusScore.deltaFromYesterday,
                        )
                    }
                }
            }

            // 4 Core Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Schedule,
                            label = "زمان استفاده امروز",
                            value = PersianNumberUtils.formatDurationMinutes(snapshot.totalUsageMillis / 60_000L),
                            accentColor = VioletBright,
                        )
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.OpenInNew,
                            label = "دفعات بازکردن",
                            value = "${PersianNumberUtils.formatInt(snapshot.totalLaunches)} بار",
                            accentColor = AmberWarning,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Block,
                            label = "تلاش‌های مهار‌شده",
                            value = "${PersianNumberUtils.formatInt(snapshot.blockedAttempts + snapshot.cancelledAttempts)} مورد",
                            accentColor = RoseDanger,
                        )
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Timer,
                            label = "زمان ذخیره‌شده",
                            value = "${PersianNumberUtils.formatInt(snapshot.estimatedSavedMinutes)} دقیقه",
                            accentColor = MintAccent,
                        )
                    }
                }
            }

            // Most Distracting App
            item {
                AppikdiaCard(containerColor = NavySurfaceElevated) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "بیشترین برنامه حواس‌پرت‌کن امروز",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                            )
                            Text(
                                text = snapshot.mostDistractingAppName ?: "داده‌ای ثبت نشده",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (snapshot.mostDistractingAppName != null) {
                                    "مصرف امروز: ${PersianNumberUtils.formatDurationMinutes(snapshot.mostDistractingMinutes.toLong())}"
                                } else {
                                    "پس از فعال‌سازی آمار استفاده نمایش داده می‌شود"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = VioletBright,
                            )
                        }

                        Button(
                            onClick = onNavigateApps,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        ) {
                            Text("تنظیم محدودیت", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Weekly Chart
            item {
                AppikdiaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = MintAccent,
                                )
                                Text(
                                    text = "نمودار مصرف ۷ روز گذشته",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                            }
                            Text(
                                text = "دقیقه در روز",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                        WeeklyUsageBarChart(points = focusScore.weeklyHistory)
                    }
                }
            }

            // Smart Suggestion of the Day
            if (topInsight != null) {
                item {
                    AppikdiaCard(
                        containerColor = Color(0xFF141D3B),
                        borderColor = VioletPrimary.copy(alpha = 0.5f),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = VioletBright,
                                    )
                                    Text(
                                        text = "پیشنهاد هوشمند روز",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VioletBright,
                                    )
                                }
                                StatusBadge(text = "مربی هوشمند من", color = VioletBright)
                            }

                            Text(
                                text = topInsight.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = topInsight.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Text(
                                text = topInsight.evidenceSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { onApplyInsight(topInsight) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                ) {
                                    Text("اعمال پیشنهاد", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = onNavigateCoach,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text("همه تحلیل‌ها", color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Focus CTA
            item {
                Button(
                    onClick = onNavigateFocus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("dashboard_quick_focus_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = DeepBlack),
                ) {
                    Icon(imageVector = Icons.Rounded.CenterFocusStrong, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (activeFocus != null) "مدیریت جلسه تمرکز فعال" else "شروع جلسه تمرکز ۲۵ دقیقه‌ای",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    AppikdiaCard(
        modifier = modifier,
        containerColor = NavySurface,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
            )
        }
    }
}
