package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.permissions.PermissionStatusSnapshot
import com.example.ui.components.AppikdiaCard
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.MintAccent
import com.example.ui.theme.NavyCardBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary

@Composable
fun OnboardingScreen(
    permissionStatus: PermissionStatusSnapshot,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onComplete: (autoProtectSocial: Boolean) -> Unit,
) {
    var autoProtectSocial by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepBlack, DarkNavy, DeepBlack)))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, NavyCardBorder, RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_focus_hero),
                    contentDescription = "تصویر پس‌زمینه آرامش دیجیتال اپیکدیا",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, DeepBlack.copy(alpha = 0.88f)),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_appikdia_emblem),
                            contentDescription = "لوگوی اپیکدیا",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Column {
                            Text(
                                text = "اپیکدیا",
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "کنترل آگاهانه عادت‌های دیجیتال",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VioletBright,
                            )
                        }
                    }
                }
            }

            Text(
                text = "بازگشت تمرکز به زندگی روزمره",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )

            Text(
                text = "اپیکدیا با ایجاد مکث هوشمند پیش از بازکردن برنامه‌های حواس‌پرت‌کن، تحلیل رفتار واقعی روی دستگاه و جلسات تمرکز، از بازکردن ناخودآگاه گوشی جلوگیری می‌کند.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
            )

            AppikdiaCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OnboardingFeatureRow(
                        icon = Icons.Rounded.HourglassTop,
                        title = "تأخیر هوشمند واقعی",
                        subtitle = "پیش از بازشدن شبکه‌های اجتماعی، شمارش معکوس واقعی اجرا می‌شود تا آگاهانه تصمیم بگیری.",
                        tint = VioletBright,
                    )
                    OnboardingFeatureRow(
                        icon = Icons.Rounded.Insights,
                        title = "تحلیل عادت و مربی هوشمند آفلاین",
                        subtitle = "تمام تحلیل‌ها بدون اینترنت و با داده‌های واقعی گوشی، بدون ارسال به سرور انجام می‌شود.",
                        tint = MintAccent,
                    )
                    OnboardingFeatureRow(
                        icon = Icons.Rounded.Lock,
                        title = "مسدودسازی، تمرکز و قفل تعهد",
                        subtitle = "برنامه‌ریزی ساعتی، سهمیه روزانه و قفل تعهد شخصی با حفظ دسترسی اضطراری.",
                        tint = VioletBright,
                    )
                }
            }

            AppikdiaCard(containerColor = NavySurface) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "فعال‌سازی مجوزهای کلیدی",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "برای تشخیص برنامه فعال و محاسبه زمان مصرف، این دو دسترسی لازم است (می‌توانید از مرکز مجوزها هم تنظیم کنید):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenUsageAccess,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("onboarding_usage_access_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = if (permissionStatus.usageAccessGranted) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.QueryStats
                                },
                                contentDescription = null,
                                tint = if (permissionStatus.usageAccessGranted) MintAccent else VioletBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = if (permissionStatus.usageAccessGranted) "آمار فعال" else "آمار استفاده",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenAccessibility,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("onboarding_accessibility_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = if (permissionStatus.accessibilityEnabled) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.AccessibilityNew
                                },
                                contentDescription = null,
                                tint = if (permissionStatus.accessibilityEnabled) MintAccent else VioletBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = if (permissionStatus.accessibilityEnabled) "محافظت فعال" else "سرویس دسترس‌پذیری",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NavySurface)
                    .border(1.dp, NavyCardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Checkbox(
                    checked = autoProtectSocial,
                    onCheckedChange = { autoProtectSocial = it },
                    colors = CheckboxDefaults.colors(checkedColor = VioletPrimary),
                )
                Text(
                    text = "تنظیم خودکار تأخیر ۱۵ ثانیه‌ای روی شبکه‌های اجتماعی شناسایی‌شده",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }

            Button(
                onClick = { onComplete(autoProtectSocial) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("onboarding_start_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
            ) {
                Text(
                    text = "ورود به داشبورد اپیکدیا",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            Text(
                text = "کاملاً آفلاین • بدون نیاز به حساب کاربری • حریم خصوصی کامل",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        }
    }
}
