package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.CommitmentLock
import com.example.database.ProtectionRule
import com.example.domain.AppFilter
import com.example.domain.AppWithProtection
import com.example.domain.DelayPreset
import com.example.domain.ProtectionMode
import com.example.ui.components.AppIconImage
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
import com.example.utils.PersianNumberUtils

@Composable
fun AppsManagerScreen(
    apps: List<AppWithProtection>,
    searchQuery: String,
    selectedFilter: AppFilter,
    activeCommitmentLock: CommitmentLock?,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (AppFilter) -> Unit,
    onSaveRule: (AppWithProtection, ProtectionRule) -> Unit,
) {
    var editingApp by remember { mutableStateOf<AppWithProtection?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepBlack, DarkNavy))),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "مدیریت اپلیکیشن‌ها و تأخیر هوشمند",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Text(
                text = "${PersianNumberUtils.formatInt(apps.size)} برنامه قابل اجرا روی دستگاه شناسایی شد",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_search_input"),
                placeholder = { Text("جستجوی نام برنامه...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "جستجو", tint = VioletBright) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "پاک کردن", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NavySurface,
                    unfocusedContainerColor = NavySurface,
                    focusedBorderColor = VioletPrimary,
                    unfocusedBorderColor = NavyCardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppFilter.entries.forEach { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.labelFa) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletPrimary,
                            selectedLabelColor = TextPrimary,
                            containerColor = NavySurface,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NavyCardBorder,
                            selectedBorderColor = VioletBright,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = "برنامه‌ای با این فیلتر پیدا نشد",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(apps, key = { it.packageName }) { item ->
                        InstalledAppRowCard(
                            item = item,
                            onClick = { editingApp = item },
                        )
                    }
                }
            }
        }
    }

    val target = editingApp
    if (target != null) {
        AppProtectionConfigSheet(
            appItem = target,
            activeCommitmentLock = activeCommitmentLock,
            onDismiss = { editingApp = null },
            onSave = { rule ->
                onSaveRule(target, rule)
                editingApp = null
            },
        )
    }
}

@Composable
private fun InstalledAppRowCard(
    item: AppWithProtection,
    onClick: () -> Unit,
) {
    val statusColor = when (item.protectionMode) {
        ProtectionMode.NONE -> TextMuted
        ProtectionMode.SMART_DELAY -> VioletBright
        ProtectionMode.FULL_BLOCK -> RoseDanger
        ProtectionMode.SCHEDULED_BLOCK -> AmberWarning
        ProtectionMode.DAILY_LIMIT -> MintAccent
    }
    val modeLabel = when (item.protectionMode) {
        ProtectionMode.NONE -> "بدون محدودیت"
        ProtectionMode.SMART_DELAY -> "تأخیر ${PersianNumberUtils.formatInt(item.delaySeconds)} ثانیه"
        ProtectionMode.FULL_BLOCK -> "مسدود کامل"
        ProtectionMode.SCHEDULED_BLOCK -> "زمان‌بندی‌شده"
        ProtectionMode.DAILY_LIMIT -> "سقف ${PersianNumberUtils.formatInt(item.dailyLimitMinutes)} دقیقه"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("app_item_${item.packageName}"),
        shape = RoundedCornerShape(20.dp),
        color = NavySurface,
        border = BorderStroke(
            1.dp,
            if (item.isProtected) statusColor.copy(alpha = 0.45f) else NavyCardBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIconImage(
                drawable = item.icon,
                appName = item.appName,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.isSuggestedSocial) {
                        StatusBadge(text = "پیشنهادی", color = VioletBright)
                    }
                }
                Text(
                    text = "امروز: ${PersianNumberUtils.formatDurationMinutes(item.todayUsageMillis / 60_000L)} • ${PersianNumberUtils.formatInt(item.todayLaunchCount)} بار بازکردن",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            StatusBadge(text = modeLabel, color = statusColor)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AppProtectionConfigSheet(
    appItem: AppWithProtection,
    activeCommitmentLock: CommitmentLock?,
    onDismiss: () -> Unit,
    onSave: (ProtectionRule) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMode by remember { mutableStateOf(appItem.protectionMode) }
    var delaySeconds by remember { mutableIntStateOf(if (appItem.delaySeconds > 0) appItem.delaySeconds else 15) }
    var customDelayMode by remember {
        mutableStateOf(
            delaySeconds !in listOf(0, 5, 10, 15, 30, 60, 120),
        )
    }
    var dailyLimitMinutes by remember { mutableIntStateOf(appItem.dailyLimitMinutes) }
    var scheduleEnabled by remember { mutableStateOf(appItem.scheduleEnabled) }
    var scheduleDaysMask by remember { mutableIntStateOf(appItem.scheduleDaysMask) }
    var startHour by remember { mutableIntStateOf(appItem.scheduleStartMinute / 60) }
    var endHour by remember { mutableIntStateOf(appItem.scheduleEndMinute / 60) }
    var blockDuringFocus by remember { mutableStateOf(appItem.blockDuringFocus) }
    var blockDuringSleep by remember { mutableStateOf(appItem.blockDuringSleep) }
    var showCoolingOffDialog by remember { mutableStateOf(false) }

    val buildPendingRule = {
        ProtectionRule(
            packageName = appItem.packageName,
            protectionMode = selectedMode,
            delaySeconds = if (selectedMode == ProtectionMode.SMART_DELAY) delaySeconds else 0,
            isPermanentBlock = selectedMode == ProtectionMode.FULL_BLOCK,
            scheduleEnabled = scheduleEnabled || selectedMode == ProtectionMode.SCHEDULED_BLOCK,
            scheduleDaysMask = scheduleDaysMask,
            scheduleStartMinute = startHour * 60,
            scheduleEndMinute = endHour * 60,
            dailyLimitMinutes = dailyLimitMinutes,
            blockDuringFocus = blockDuringFocus,
            blockDuringSleep = blockDuringSleep,
        )
    }

    val isWeakeningProtection = remember(selectedMode, delaySeconds, appItem, dailyLimitMinutes) {
        val wasProtected = appItem.isProtected
        val nowLessStrict = selectedMode == ProtectionMode.NONE ||
            (appItem.protectionMode == ProtectionMode.FULL_BLOCK && selectedMode != ProtectionMode.FULL_BLOCK) ||
            (selectedMode == ProtectionMode.SMART_DELAY && delaySeconds < appItem.delaySeconds)
        wasProtected && nowLessStrict
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkNavy,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIconImage(
                    drawable = appItem.icon,
                    appName = appItem.appName,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column {
                    Text(
                        text = appItem.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "تنظیم محافظت و تأخیر هوشمند",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                }
            }

            Text(
                text = "نوع محافظت",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProtectionMode.entries.forEach { mode ->
                    val selected = selectedMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedMode = mode
                            if (mode == ProtectionMode.SCHEDULED_BLOCK) scheduleEnabled = true
                            if (mode == ProtectionMode.DAILY_LIMIT && dailyLimitMinutes == 0) dailyLimitMinutes = 45
                        },
                        label = { Text(mode.labelFa) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletPrimary,
                            selectedLabelColor = TextPrimary,
                            containerColor = NavySurface,
                            labelColor = TextSecondary,
                        ),
                    )
                }
            }

            if (selectedMode == ProtectionMode.SMART_DELAY) {
                AppikdiaCard(containerColor = NavySurfaceElevated) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "مدت تأخیر هوشمند پیش از ورود",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DelayPreset.entries.forEach { preset ->
                                val isSelected = if (preset == DelayPreset.CUSTOM) {
                                    customDelayMode
                                } else {
                                    !customDelayMode && delaySeconds == preset.seconds
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (preset == DelayPreset.NONE) {
                                            selectedMode = ProtectionMode.NONE
                                            delaySeconds = 0
                                            customDelayMode = false
                                        } else if (preset == DelayPreset.CUSTOM) {
                                            customDelayMode = true
                                            if (delaySeconds <= 0) delaySeconds = 45
                                        } else {
                                            customDelayMode = false
                                            delaySeconds = preset.seconds
                                        }
                                    },
                                    label = { Text(preset.labelFa) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintAccent,
                                        selectedLabelColor = DeepBlack,
                                        containerColor = NavySurface,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }
                        }

                        if (customDelayMode) {
                            Text(
                                text = "زمان دلخواه: ${PersianNumberUtils.formatInt(delaySeconds)} ثانیه",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintAccent,
                            )
                            Slider(
                                value = delaySeconds.toFloat().coerceIn(5f, 180f),
                                onValueChange = { delaySeconds = it.toInt() },
                                valueRange = 5f..180f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MintAccent,
                                    activeTrackColor = MintAccent,
                                ),
                            )
                        }
                    }
                }
            }

            if (selectedMode == ProtectionMode.SCHEDULED_BLOCK || scheduleEnabled) {
                AppikdiaCard(containerColor = NavySurfaceElevated) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "برنامه زمانی مسدودسازی",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        val dayNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            dayNames.forEachIndexed { bitIndex, label ->
                                val active = (scheduleDaysMask and (1 shl bitIndex)) != 0
                                Surface(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            scheduleDaysMask = scheduleDaysMask xor (1 shl bitIndex)
                                        },
                                    color = if (active) VioletPrimary else NavySurface,
                                    border = BorderStroke(1.dp, NavyCardBorder),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "از ساعت ${PersianNumberUtils.formatInt(startHour)}:۰۰ تا ${PersianNumberUtils.formatInt(endHour)}:۰۰",
                            style = MaterialTheme.typography.labelLarge,
                            color = VioletBright,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("شروع", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Slider(
                                    value = startHour.toFloat(),
                                    onValueChange = { startHour = it.toInt() },
                                    valueRange = 0f..23f,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("پایان", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Slider(
                                    value = endHour.toFloat(),
                                    onValueChange = { endHour = it.toInt() },
                                    valueRange = 0f..23f,
                                )
                            }
                        }
                    }
                }
            }

            AppikdiaCard(containerColor = NavySurfaceElevated) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (dailyLimitMinutes == 0) {
                            "سقف مصرف روزانه: بدون محدودیت"
                        } else {
                            "سقف مصرف روزانه: ${PersianNumberUtils.formatInt(dailyLimitMinutes)} دقیقه"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Slider(
                        value = dailyLimitMinutes.toFloat().coerceIn(0f, 180f),
                        onValueChange = {
                            val snapped = (it.toInt() / 5) * 5
                            dailyLimitMinutes = snapped
                        },
                        valueRange = 0f..180f,
                        colors = SliderDefaults.colors(thumbColor = VioletBright, activeTrackColor = VioletPrimary),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("مسدودسازی هنگام حالت تمرکز", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        Switch(
                            checked = blockDuringFocus,
                            onCheckedChange = { blockDuringFocus = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = VioletPrimary),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("محدودیت در ساعات خواب", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        Switch(
                            checked = blockDuringSleep,
                            onCheckedChange = { blockDuringSleep = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = VioletPrimary),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (activeCommitmentLock != null && isWeakeningProtection) {
                        showCoolingOffDialog = true
                    } else {
                        onSave(buildPendingRule())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_app_rule_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
            ) {
                Icon(imageVector = Icons.Rounded.Shield, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text("ذخیره تنظیمات محافظت", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCoolingOffDialog && activeCommitmentLock != null) {
        CoolingOffConfirmationDialog(
            title = "قفل تعهد شخصی فعال است",
            message = "شما تعهد خود را برای کاهش مصرف فعال کرده‌اید. برای تغییر یا کاهش این محدودیت، لطفاً چند ثانیه مکث کنید و آگاهانه تأیید نمایید.",
            coolingSeconds = activeCommitmentLock.coolingOffSeconds,
            confirmLabel = "تأیید و اعمال تغییر",
            onDismiss = { showCoolingOffDialog = false },
            onConfirmed = {
                showCoolingOffDialog = false
                onSave(buildPendingRule())
            },
        )
    }
}
