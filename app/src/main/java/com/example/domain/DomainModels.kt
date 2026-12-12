package com.example.domain

import android.graphics.drawable.Drawable

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val isSuggestedSocial: Boolean,
)

data class AppWithProtection(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val isSuggestedSocial: Boolean,
    val isProtected: Boolean,
    val protectionMode: ProtectionMode,
    val delaySeconds: Int,
    val dailyLimitMinutes: Int,
    val blockDuringFocus: Boolean,
    val blockDuringSleep: Boolean,
    val scheduleEnabled: Boolean,
    val scheduleDaysMask: Int,
    val scheduleStartMinute: Int,
    val scheduleEndMinute: Int,
    val todayUsageMillis: Long,
    val todayLaunchCount: Int,
    val todayBlockedCount: Int,
)

data class FocusScoreSummary(
    val todayScore: Int,
    val yesterdayScore: Int,
    val weeklyAverage: Int,
    val deltaFromYesterday: Int,
    val launchControlScore: Int,
    val limitComplianceScore: Int,
    val focusCompletionScore: Int,
    val usageReductionScore: Int,
    val weeklyHistory: List<DailyScorePoint>,
)

data class DailyScorePoint(
    val dateKey: String,
    val dayShortFa: String,
    val score: Int,
    val usageMinutes: Int,
    val cancelledCount: Int,
)

data class BehavioralMetricsSnapshot(
    val dateKey: String,
    val totalUsageMillis: Long,
    val totalLaunches: Int,
    val blockedAttempts: Int,
    val cancelledAttempts: Int,
    val delayedProceeds: Int,
    val estimatedSavedMinutes: Int,
    val mostDistractingPackage: String?,
    val mostDistractingAppName: String?,
    val mostDistractingMinutes: Int,
    val peakUsageHour: Int,
    val lateNightMinutes: Int,
    val shortReopenBursts: Int,
    val rapidAppSwitches: Int,
    val postUnlockSocialLaunches: Int,
    val focusCompletionRatePercent: Int,
)

data class ProtectionEvaluation(
    val shouldIntercept: Boolean,
    val isBlocked: Boolean,
    val delaySeconds: Int,
    val reason: BlockReason,
    val appName: String,
    val todayLaunchCount: Int,
    val todayUsageMinutes: Int,
    val dailyLimitMinutes: Int,
)
