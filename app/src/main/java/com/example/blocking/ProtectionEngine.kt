package com.example.blocking

import com.example.database.FocusSession
import com.example.database.ProtectionRule
import com.example.database.UsageRecord
import com.example.database.UserSettings
import com.example.domain.BlockReason
import com.example.domain.ProtectionEvaluation
import com.example.domain.ProtectionMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ProtectionEngine {

    private val neverBlockPackages = setOf(
        "com.android.settings",
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.server.telecom",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.systemui",
        "com.android.emergency",
        "com.android.incallui",
        "com.samsung.android.incallui",
        "com.miui.securitycenter",
    )

    fun evaluate(
        ownPackageName: String,
        packageName: String,
        appName: String,
        rule: ProtectionRule?,
        settings: UserSettings,
        activeFocusSession: FocusSession?,
        todayUsage: UsageRecord?,
        todayLaunchAttempts: Int,
        hasActivePass: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ProtectionEvaluation {
        val usageMinutes = ((todayUsage?.totalDurationMillis ?: 0L) / 60_000L).toInt()
        val launchCount = maxOf(todayUsage?.launchCount ?: 0, todayLaunchAttempts)

        if (packageName == ownPackageName || packageName in neverBlockPackages) {
            return ProtectionEvaluation(
                shouldIntercept = false,
                isBlocked = false,
                delaySeconds = 0,
                reason = BlockReason.NONE,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
            )
        }

        if (!settings.globalProtectionEnabled || hasActivePass) {
            return ProtectionEvaluation(
                shouldIntercept = false,
                isBlocked = false,
                delaySeconds = 0,
                reason = BlockReason.NONE,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
            )
        }

        // 1. Active Focus Mode check
        if (activeFocusSession != null &&
            !activeFocusSession.completed &&
            !activeFocusSession.interrupted &&
            nowMillis < activeFocusSession.endTimeMillis
        ) {
            val focusPackages = activeFocusSession.blockedPackagesCsv
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()

            val blockedByFocus = if (focusPackages.isNotEmpty()) {
                packageName in focusPackages
            } else {
                rule?.blockDuringFocus == true
            }

            if (blockedByFocus) {
                return ProtectionEvaluation(
                    shouldIntercept = true,
                    isBlocked = true,
                    delaySeconds = 0,
                    reason = BlockReason.FOCUS_MODE,
                    appName = appName,
                    todayLaunchCount = launchCount,
                    todayUsageMinutes = usageMinutes,
                    dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
                )
            }
        }

        if (rule == null) {
            return ProtectionEvaluation(
                shouldIntercept = false,
                isBlocked = false,
                delaySeconds = 0,
                reason = BlockReason.NONE,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = 0,
            )
        }

        // 2. Permanent full block
        if (rule.isPermanentBlock || rule.protectionMode == ProtectionMode.FULL_BLOCK) {
            return ProtectionEvaluation(
                shouldIntercept = true,
                isBlocked = true,
                delaySeconds = 0,
                reason = BlockReason.PERMANENT_BLOCK,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = rule.dailyLimitMinutes,
            )
        }

        val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val minuteOfDay = zdt.hour * 60 + zdt.minute

        // 3. Sleep hours restriction
        if (settings.sleepModeEnabled && rule.blockDuringSleep &&
            isMinuteInWindow(minuteOfDay, settings.sleepStartMinute, settings.sleepEndMinute)
        ) {
            return ProtectionEvaluation(
                shouldIntercept = true,
                isBlocked = true,
                delaySeconds = 0,
                reason = BlockReason.SLEEP_HOURS,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = rule.dailyLimitMinutes,
            )
        }

        // 4. Scheduled block window
        if ((rule.scheduleEnabled || rule.protectionMode == ProtectionMode.SCHEDULED_BLOCK) &&
            isDayEnabled(zdt.dayOfWeek, rule.scheduleDaysMask) &&
            isMinuteInWindow(minuteOfDay, rule.scheduleStartMinute, rule.scheduleEndMinute)
        ) {
            return ProtectionEvaluation(
                shouldIntercept = true,
                isBlocked = true,
                delaySeconds = 0,
                reason = BlockReason.SCHEDULED_WINDOW,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = rule.dailyLimitMinutes,
            )
        }

        // 5. Daily usage limit exceeded
        if (rule.dailyLimitMinutes > 0 && usageMinutes >= rule.dailyLimitMinutes) {
            return ProtectionEvaluation(
                shouldIntercept = true,
                isBlocked = true,
                delaySeconds = 0,
                reason = BlockReason.DAILY_LIMIT_EXCEEDED,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = rule.dailyLimitMinutes,
            )
        }

        // 6. Smart delay
        if (rule.protectionMode == ProtectionMode.SMART_DELAY && rule.delaySeconds > 0) {
            return ProtectionEvaluation(
                shouldIntercept = true,
                isBlocked = false,
                delaySeconds = rule.delaySeconds,
                reason = BlockReason.SMART_DELAY,
                appName = appName,
                todayLaunchCount = launchCount,
                todayUsageMinutes = usageMinutes,
                dailyLimitMinutes = rule.dailyLimitMinutes,
            )
        }

        return ProtectionEvaluation(
            shouldIntercept = false,
            isBlocked = false,
            delaySeconds = 0,
            reason = BlockReason.NONE,
            appName = appName,
            todayLaunchCount = launchCount,
            todayUsageMinutes = usageMinutes,
            dailyLimitMinutes = rule.dailyLimitMinutes,
        )
    }

    fun isMinuteInWindow(currentMinute: Int, startMinute: Int, endMinute: Int): Boolean {
        return if (startMinute <= endMinute) {
            currentMinute in startMinute until endMinute
        } else {
            // Overnight window e.g. 23:00 -> 07:00
            currentMinute >= startMinute || currentMinute < endMinute
        }
    }

    fun isDayEnabled(dayOfWeek: DayOfWeek, daysMask: Int): Boolean {
        val bitIndex = when (dayOfWeek) {
            DayOfWeek.SATURDAY -> 0
            DayOfWeek.SUNDAY -> 1
            DayOfWeek.MONDAY -> 2
            DayOfWeek.TUESDAY -> 3
            DayOfWeek.WEDNESDAY -> 4
            DayOfWeek.THURSDAY -> 5
            DayOfWeek.FRIDAY -> 6
        }
        return (daysMask and (1 shl bitIndex)) != 0
    }
}
