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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.permissions.PermissionStatusSnapshot
import com.example.ui.components.AppikdiaCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.MintAccent
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.example.utils.PersianNumberUtils

@Composable
fun PermissionsCenterScreen(
    status: PermissionStatusSnapshot,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onBack: () -> Unit,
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
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("permissions_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = TextPrimary,
                        )
                    }
                    Column {
                        Text(
                            text = "مرکز مدیریت مجوزها",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "${PersianNumberUtils.formatInt(status.activeCount)} از ۴ مجوز فعال است",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                }
            }

            item {
                PermissionCardItem(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "سرویس دسترس‌پذیری (Accessibility)",
                    description = "برای تشخیص لحظه‌ای بازشدن برنامه‌های محافظت‌شده و نمایش صفحه شمارش معکوس یا مسدودسازی استفاده می‌شود. اپیکدیا هیچ متن، رمز عبور یا پیامی را نمی‌خواند.",
                    isActive = status.accessibilityEnabled,
                    buttonLabel = if (status.accessibilityEnabled) "تنظیمات سرویس" else "فعال‌سازی سرویس",
                    testTag = "perm_accessibility_button",
                    onClick = onOpenAccessibility,
                )
            }

            item {
                PermissionCardItem(
                    icon = Icons.Rounded.QueryStats,
                    title = "دسترسی آمار استفاده (Usage Access)",
                    description = "برای محاسبه دقیق مدت زمان استفاده روزانه، تعداد دفعات بازکردن و تحلیل الگوی ساعتی و هفتگی لازم است.",
                    isActive = status.usageAccessGranted,
                    buttonLabel = if (status.usageAccessGranted) "مشاهده در تنظیمات" else "اعطای دسترسی آمار",
                    testTag = "perm_usage_button",
                    onClick = onOpenUsageAccess,
                )
            }

            item {
                PermissionCardItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "مجوز اعلان‌ها (Notifications)",
                    description = "برای نمایش تایمر فعال حالت تمرکز و یادآور پایان جلسات استفاده می‌شود.",
                    isActive = status.notificationsEnabled,
                    buttonLabel = if (status.notificationsEnabled) "تنظیمات اعلان" else "فعال‌سازی اعلان‌ها",
                    testTag = "perm_notifications_button",
                    onClick = onRequestNotifications,
                )
            }

            item {
                PermissionCardItem(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "معافیت از بهینه‌سازی باتری",
                    description = "در برخی گوشی‌ها، سیستم‌عامل سرویس‌های پس‌زمینه را برای صرفه‌جویی باتری می‌بندد. استثنا کردن اپیکدیا پایداری تأخیر هوشمند را افزایش می‌دهد.",
                    isActive = status.batteryOptimizationIgnored,
                    buttonLabel = "تنظیمات باتری",
                    testTag = "perm_battery_button",
                    onClick = onOpenBatterySettings,
                )
            }

            item {
                AppikdiaCard(
                    containerColor = NavySurfaceElevated,
                    borderColor = AmberWarning.copy(alpha = 0.45f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberWarning,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "شفافیت درباره محدودیت‌های اندروید",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "در برخی برندهای اندروید (به‌ویژه شیائومی، هواوی و سامسونگ)، سیاست‌های مدیریت رم ممکن است سرویس دسترس‌پذیری را پس از بستن برنامه از صفحه برنامه‌های اخیر متوقف کنند. قفل کردن اپیکدیا در فهرست برنامه‌های اخیر و خاموش کردن محدودیت باتری به پایداری کمک می‌کند.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCardItem(
    icon: ImageVector,
    title: String,
    description: String,
    isActive: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit,
) {
    AppikdiaCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) MintAccent else AmberWarning,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                StatusBadge(
                    text = if (isActive) "فعال" else "غیرفعال",
                    color = if (isActive) MintAccent else RoseDanger,
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isActive) NavySurfaceElevated else VioletPrimary,
                ),
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
