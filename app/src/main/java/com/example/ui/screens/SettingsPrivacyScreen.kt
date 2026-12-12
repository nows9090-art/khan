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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.database.CommitmentLock
import com.example.database.UserSettings
import com.example.ui.components.AppikdiaCard
import com.example.ui.components.CoolingOffConfirmationDialog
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
import com.example.utils.PersianNumberUtils

@Composable
fun SettingsPrivacyScreen(
    settings: UserSettings,
    activeCommitmentLock: CommitmentLock?,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onExportData: () -> Unit,
    onDeleteAllData: () -> Unit,
    onOpenPermissions: () -> Unit,
    onBack: () -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDisableProtectionCoolingDialog by remember { mutableStateOf(false) }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = TextPrimary,
                        )
                    }
                    Text(
                        text = "تنظیمات و حریم خصوصی",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                }
            }

            // Protection & Sleep Settings
            item {
                AppikdiaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("تنظیمات محافظت", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("فعال‌بودن محافظت سراسری", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("تأخیر هوشمند و مسدودسازی روی برنامه‌ها", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                            Switch(
                                checked = settings.globalProtectionEnabled,
                                onCheckedChange = { enabled ->
                                    if (!enabled && activeCommitmentLock != null) {
                                        showDisableProtectionCoolingDialog = true
                                    } else {
                                        onUpdateSettings { it.copy(globalProtectionEnabled = enabled) }
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = VioletPrimary),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("محدودیت ساعات خواب", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text(
                                    text = "از ${PersianNumberUtils.formatTimeOfDay(settings.sleepStartMinute / 60, 0)} تا ${PersianNumberUtils.formatTimeOfDay(settings.sleepEndMinute / 60, 0)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VioletBright,
                                )
                            }
                            Switch(
                                checked = settings.sleepModeEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(sleepModeEnabled = enabled) }
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = VioletPrimary),
                            )
                        }

                        if (settings.sleepModeEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "شروع خواب: ${PersianNumberUtils.formatInt(settings.sleepStartMinute / 60)}:۰۰",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                    )
                                    Slider(
                                        value = (settings.sleepStartMinute / 60).toFloat(),
                                        onValueChange = { h ->
                                            onUpdateSettings { it.copy(sleepStartMinute = h.toInt() * 60) }
                                        },
                                        valueRange = 19f..23f,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "بیداری: ${PersianNumberUtils.formatInt(settings.sleepEndMinute / 60)}:۰۰",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                    )
                                    Slider(
                                        value = (settings.sleepEndMinute / 60).toFloat(),
                                        onValueChange = { h ->
                                            onUpdateSettings { it.copy(sleepEndMinute = h.toInt() * 60) }
                                        },
                                        valueRange = 4f..10f,
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val graceMinutes = (settings.gracePeriodSeconds / 60).coerceAtLeast(1)
                            Text(
                                text = "مهلت استفاده پس از تأیید آگاهانه: ${PersianNumberUtils.formatInt(graceMinutes)} دقیقه",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Slider(
                                value = graceMinutes.toFloat(),
                                onValueChange = { mins ->
                                    onUpdateSettings { it.copy(gracePeriodSeconds = mins.toInt().coerceAtLeast(1) * 60) }
                                },
                                valueRange = 1f..15f,
                                colors = SliderDefaults.colors(thumbColor = MintAccent, activeTrackColor = MintAccent),
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenPermissions,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = MintAccent)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("مدیریت مجوزهای سیستم", color = TextPrimary)
                        }
                    }
                }
            }

            // Privacy Pledge
            item {
                AppikdiaCard(
                    containerColor = NavySurfaceElevated,
                    borderColor = MintAccent.copy(alpha = 0.4f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MintAccent)
                            Text("منشور حریم خصوصی اپیکدیا", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Text(
                            text = "• تمام داده‌ها به‌صورت محلی (Local-First) روی حافظه گوشی شما ذخیره می‌شوند.\n" +
                                "• نیازی به حساب کاربری یا ورود نیست.\n" +
                                "• سرویس دسترس‌پذیری صرفاً نام بسته برنامه فعال در پیش‌زمینه را بررسی می‌کند و هرگز متن‌ها، پیام‌ها، رمزهای عبور یا تصویر صفحه را نمی‌خواند.\n" +
                                "• هیچ اطلاعاتی بدون اقدام مستقیم شما به خارج از دستگاه ارسال نمی‌شود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Data Export & Wipe
            item {
                AppikdiaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("مدیریت داده‌های محلی", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                        Button(
                            onClick = onExportData,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_data_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("خروجی گرفتن از داده‌ها (JSON)")
                        }

                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_all_data_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = RoseDanger)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("حذف کامل تمام داده‌های ذخیره‌شده", color = RoseDanger)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = NavySurface,
            title = { Text("حذف تمام داده‌های محلی", color = TextPrimary) },
            text = {
                Text(
                    text = "تمامی آمارها، قوانین محافظت، جلسات تمرکز و پیشنهادهای مربی از روی دستگاه پاک می‌شوند. این عملیات قابل بازگشت نیست.",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                ) {
                    Text("حذف کامل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("انصراف", color = TextSecondary)
                }
            },
        )
    }

    if (showDisableProtectionCoolingDialog && activeCommitmentLock != null) {
        CoolingOffConfirmationDialog(
            title = "قفل تعهد فعال است",
            message = "برای غیرفعال کردن محافظت سراسری هنگام فعال بودن قفل تعهد، ابتدا مکث کوتاه را سپری کنید.",
            coolingSeconds = activeCommitmentLock.coolingOffSeconds,
            confirmLabel = "توقف محافظت",
            onDismiss = { showDisableProtectionCoolingDialog = false },
            onConfirmed = {
                showDisableProtectionCoolingDialog = false
                onUpdateSettings { it.copy(globalProtectionEnabled = false) }
            },
        )
    }
}
