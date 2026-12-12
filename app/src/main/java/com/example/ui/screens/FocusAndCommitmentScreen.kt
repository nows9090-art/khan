package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.CommitmentLock
import com.example.database.FocusSession
import com.example.domain.AppWithProtection
import com.example.ui.components.AppikdiaCard
import com.example.ui.components.CoolingOffConfirmationDialog
import com.example.ui.components.StatusBadge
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusAndCommitmentScreen(
    apps: List<AppWithProtection>,
    activeFocusSession: FocusSession?,
    focusHistory: List<FocusSession>,
    activeCommitmentLock: CommitmentLock?,
    nowMillis: Long,
    onStartFocus: (title: String, durationMinutes: Int, selectedPackages: List<String>) -> Unit,
    onEmergencyExitFocus: (FocusSession) -> Unit,
    onActivateCommitment: (title: String, durationMinutes: Int) -> Unit,
    onUnlockCommitmentEarly: (CommitmentLock) -> Unit,
) {
    var selectedFocusMinutes by remember { mutableIntStateOf(25) }
    var customFocusMode by remember { mutableStateOf(false) }
    val selectedPackages = remember(apps) {
        mutableStateListOf<String>().apply {
            addAll(apps.filter { it.isProtected || it.isSuggestedSocial }.map { it.packageName })
        }
    }
    var showEmergencyFocusExitDialog by remember { mutableStateOf(false) }

    var selectedLockMinutes by remember { mutableIntStateOf(60) }
    var customLockHoursMode by remember { mutableStateOf(false) }
    var customLockHours by remember { mutableIntStateOf(6) }
    var showBreakCommitmentDialog by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "حالت تمرکز و قفل تعهد شخصی",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
            }

            // Focus Mode Card
            item {
                AppikdiaCard(
                    containerColor = NavySurface,
                    borderColor = if (activeFocusSession != null) MintAccent.copy(alpha = 0.6f) else NavyCardBorder,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_focus_hero),
                                contentDescription = "پس‌زمینه حالت تمرکز",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(DeepBlack.copy(alpha = 0.5f)),
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CenterFocusStrong,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(32.dp),
                                )
                                Column {
                                    Text(
                                        text = if (activeFocusSession != null) "جلسه تمرکز در حال اجراست" else "حالت تمرکز عمیق",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "مسدودسازی برنامه‌های حواس‌پرت‌کن و ماندگاری پس از راه‌اندازی مجدد",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }

                        if (activeFocusSession != null) {
                            val remaining = (activeFocusSession.endTimeMillis - nowMillis).coerceAtLeast(0L)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(NavySurfaceElevated)
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = PersianDateUtils.formatTimeRemaining(remaining),
                                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MintAccent,
                                )
                                Text(
                                    text = "مدت هدف: ${PersianNumberUtils.formatInt(activeFocusSession.targetDurationMinutes)} دقیقه",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                )
                            }

                            OutlinedButton(
                                onClick = { showEmergencyFocusExitDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("focus_emergency_exit_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.6f)),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, tint = RoseDanger)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("پایان اضطراری جلسه", color = RoseDanger)
                            }
                        } else {
                            Text(
                                text = "مدت زمان تمرکز",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            val presets = listOf(25, 45, 60, 90)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                presets.forEach { mins ->
                                    FilterChip(
                                        selected = !customFocusMode && selectedFocusMinutes == mins,
                                        onClick = {
                                            customFocusMode = false
                                            selectedFocusMinutes = mins
                                        },
                                        label = { Text("${PersianNumberUtils.formatInt(mins)} دقیقه") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VioletPrimary,
                                            selectedLabelColor = TextPrimary,
                                            containerColor = NavySurfaceElevated,
                                            labelColor = TextSecondary,
                                        ),
                                    )
                                }
                                FilterChip(
                                    selected = customFocusMode,
                                    onClick = { customFocusMode = true },
                                    label = { Text("مدت دلخواه") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VioletPrimary,
                                        selectedLabelColor = TextPrimary,
                                        containerColor = NavySurfaceElevated,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }

                            if (customFocusMode) {
                                Text(
                                    text = "مدت دلخواه: ${PersianNumberUtils.formatInt(selectedFocusMinutes)} دقیقه",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MintAccent,
                                )
                                Slider(
                                    value = selectedFocusMinutes.toFloat().coerceIn(5f, 180f),
                                    onValueChange = { selectedFocusMinutes = (it.toInt() / 5).coerceAtLeast(1) * 5 },
                                    valueRange = 5f..180f,
                                    colors = SliderDefaults.colors(thumbColor = MintAccent, activeTrackColor = MintAccent),
                                )
                            }

                            if (apps.isNotEmpty()) {
                                Text(
                                    text = "برنامه‌های مسدود در این جلسه (${PersianNumberUtils.formatInt(selectedPackages.size)} برنامه)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    apps.take(12).forEach { appItem ->
                                        val isSelected = appItem.packageName in selectedPackages
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                if (isSelected) selectedPackages.remove(appItem.packageName)
                                                else selectedPackages.add(appItem.packageName)
                                            },
                                            label = { Text(appItem.appName, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MintAccent.copy(alpha = 0.25f),
                                                selectedLabelColor = MintAccent,
                                                containerColor = NavySurfaceElevated,
                                                labelColor = TextMuted,
                                            ),
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onStartFocus(
                                        "جلسه تمرکز ${PersianNumberUtils.formatInt(selectedFocusMinutes)} دقیقه‌ای",
                                        selectedFocusMinutes,
                                        selectedPackages.toList(),
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("start_focus_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = DeepBlack),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "شروع حالت تمرکز",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }

            // Commitment Lock Card
            item {
                AppikdiaCard(
                    containerColor = NavySurface,
                    borderColor = if (activeCommitmentLock != null) AmberWarning.copy(alpha = 0.6f) else NavyCardBorder,
                ) {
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
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                )
                                Text(
                                    text = "قفل تعهد شخصی",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                )
                            }
                            StatusBadge(
                                text = if (activeCommitmentLock != null) "فعال" else "غیرفعال",
                                color = if (activeCommitmentLock != null) AmberWarning else TextMuted,
                            )
                        }

                        Text(
                            text = "با فعال‌سازی قفل تعهد، از تغییر ناگهانی و هیجانی تنظیمات محافظت جلوگیری می‌شود و برای هر تغییر نیاز به مکث ۲۰ ثانیه‌ای خواهد بود. دسترسی به تنظیمات گوشی، تماس‌های اضطراری و حذف برنامه همیشه آزاد می‌ماند.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )

                        if (activeCommitmentLock != null) {
                            val remainingLock = (activeCommitmentLock.endTimeMillis - nowMillis).coerceAtLeast(0L)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AmberWarning.copy(alpha = 0.1f))
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "زمان باقی‌مانده تعهد",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberWarning,
                                )
                                Text(
                                    text = PersianDateUtils.formatTimeRemaining(remainingLock),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                )
                            }

                            OutlinedButton(
                                onClick = { showBreakCommitmentDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("break_commitment_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = AmberWarning)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("لغو با دوره مکث و تأیید آگاهانه", color = AmberWarning)
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val lockOptions = listOf(
                                    60 to "۱ ساعت",
                                    24 * 60 to "۲۴ ساعت",
                                    7 * 24 * 60 to "۷ روز",
                                )
                                lockOptions.forEach { (mins, label) ->
                                    FilterChip(
                                        selected = !customLockHoursMode && selectedLockMinutes == mins,
                                        onClick = {
                                            customLockHoursMode = false
                                            selectedLockMinutes = mins
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AmberWarning,
                                            selectedLabelColor = DeepBlack,
                                            containerColor = NavySurfaceElevated,
                                            labelColor = TextSecondary,
                                        ),
                                    )
                                }
                                FilterChip(
                                    selected = customLockHoursMode,
                                    onClick = { customLockHoursMode = true },
                                    label = { Text("مدت دلخواه") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberWarning,
                                        selectedLabelColor = DeepBlack,
                                        containerColor = NavySurfaceElevated,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }

                            if (customLockHoursMode) {
                                Text(
                                    text = "مدت دلخواه: ${PersianNumberUtils.formatInt(customLockHours)} ساعت",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberWarning,
                                )
                                Slider(
                                    value = customLockHours.toFloat(),
                                    onValueChange = { customLockHours = it.toInt().coerceAtLeast(1) },
                                    valueRange = 1f..72f,
                                    colors = SliderDefaults.colors(thumbColor = AmberWarning, activeTrackColor = AmberWarning),
                                )
                            }

                            Button(
                                onClick = {
                                    val duration = if (customLockHoursMode) customLockHours * 60 else selectedLockMinutes
                                    onActivateCommitment("تعهد پایداری دیجیتال", duration)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("activate_commitment_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            ) {
                                Text("فعال‌سازی قفل تعهد شخصی", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Recent Focus Sessions
            if (focusHistory.isNotEmpty()) {
                item {
                    Text(
                        text = "تاریخچه جلسات تمرکز",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                items(focusHistory.take(8), key = { it.id }) { session ->
                    AppikdiaCard(containerColor = NavySurfaceElevated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(session.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${PersianDateUtils.formatJalaliFromKey(session.dateKey)} • هدف ${PersianNumberUtils.formatInt(session.targetDurationMinutes)} دقیقه",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                )
                            }
                            if (session.completed) {
                                StatusBadge(text = "تکمیل‌شده", color = MintAccent)
                            } else if (session.interrupted) {
                                StatusBadge(text = "متوقف‌شده", color = RoseDanger)
                            } else {
                                StatusBadge(text = "در جریان", color = VioletBright)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmergencyFocusExitDialog && activeFocusSession != null) {
        CoolingOffConfirmationDialog(
            title = "خروج اضطراری از حالت تمرکز",
            message = "آیا مطمئن هستید می‌خواهید جلسه تمرکز را پیش از پایان متوقف کنید؟ این توقف در آمار تمرکز ثبت می‌شود.",
            coolingSeconds = 10,
            confirmLabel = "خروج از تمرکز",
            onDismiss = { showEmergencyFocusExitDialog = false },
            onConfirmed = {
                showEmergencyFocusExitDialog = false
                onEmergencyExitFocus(activeFocusSession)
            },
        )
    }

    if (showBreakCommitmentDialog && activeCommitmentLock != null) {
        CoolingOffConfirmationDialog(
            title = "لغو قفل تعهد شخصی",
            message = "قفل تعهد برای محافظت از تصمیم‌های قبلی شما طراحی شده است. پس از پایان مکث می‌توانید آن را غیرفعال کنید.",
            coolingSeconds = activeCommitmentLock.coolingOffSeconds,
            confirmLabel = "لغو قفل تعهد",
            onDismiss = { showBreakCommitmentDialog = false },
            onConfirmed = {
                showBreakCommitmentDialog = false
                onUnlockCommitmentEarly(activeCommitmentLock)
            },
        )
    }
}
