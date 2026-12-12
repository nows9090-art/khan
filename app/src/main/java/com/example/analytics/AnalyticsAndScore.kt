package com.example.analytics

import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.ProtectedApplication
import com.example.database.ProtectionRule
import com.example.database.UsageRecord
import com.example.domain.AttemptOutcome
import com.example.domain.BehavioralMetricsSnapshot
import com.example.domain.DailyScorePoint
import com.example.domain.FocusScoreSummary
import com.example.utils.PersianDateUtils

class BehavioralAnalyticsEngine {

    fun buildSnapshotForDate(
        dateKey: String,
        usageRecords: List<UsageRecord>,
        launchAttempts: List<LaunchAttempt>,
        focusSessions: List<FocusSession>,
        protectedApps: Set<String>,
    ): BehavioralMetricsSnapshot {
        val dayUsage = usageRecords.filter { it.dateKey == dateKey }
        val dayAttempts = launchAttempts.filter { it.dateKey == dateKey }
        val dayFocus = focusSessions.filter { it.dateKey == dateKey }

        val totalUsageMillis = dayUsage.sumOf { it.totalDurationMillis }
        val totalLaunches = dayUsage.sumOf { it.launchCount }
        val blockedAttempts = dayAttempts.count { it.outcome == AttemptOutcome.BLOCKED }
        val cancelledAttempts = dayAttempts.count { it.outcome == AttemptOutcome.CANCELLED }
        val delayedProceeds = dayAttempts.count { it.outcome == AttemptOutcome.PROCEEDED_AFTER_DELAY }
        val estimatedSavedMinutes = (dayAttempts.sumOf { it.savedEstimatedSeconds } / 60)

        val distractingCandidates = dayUsage.filter {
            protectedApps.isEmpty() || it.packageName in protectedApps
        }.ifEmpty { dayUsage }

        val topApp = distractingCandidates.maxByOrNull { it.totalDurationMillis }

        val hourlyAggregate = LongArray(24)
        for (record in dayUsage) {
            if (record.hourlyUsageMinutesCsv.isNotBlank()) {
                val parts = record.hourlyUsageMinutesCsv.split(',')
                for (i in 0 until minOf(24, parts.size)) {
                    hourlyAggregate[i] += parts[i].toLongOrNull() ?: 0L
                }
            }
        }
        val peakHour = hourlyAggregate.indices.maxByOrNull { hourlyAggregate[it] } ?: 21
        val lateNightMinutes = (dayUsage.sumOf { it.lateNightDurationMillis } / 60_000L).toInt()
        val shortReopenBursts = dayUsage.sumOf { it.shortReopenCount }
        val rapidAppSwitches = dayUsage.sumOf { it.rapidSwitchCount }
        val postUnlockSocialLaunches = dayUsage.sumOf { it.postUnlockLaunchCount }

        val completedFocus = dayFocus.count { it.completed }
        val focusCompletionRate = if (dayFocus.isNotEmpty()) {
            (completedFocus * 100) / dayFocus.size
        } else {
            0
        }

        return BehavioralMetricsSnapshot(
            dateKey = dateKey,
            totalUsageMillis = totalUsageMillis,
            totalLaunches = totalLaunches,
            blockedAttempts = blockedAttempts,
            cancelledAttempts = cancelledAttempts,
            delayedProceeds = delayedProceeds,
            estimatedSavedMinutes = estimatedSavedMinutes,
            mostDistractingPackage = topApp?.packageName,
            mostDistractingAppName = topApp?.appName,
            mostDistractingMinutes = ((topApp?.totalDurationMillis ?: 0L) / 60_000L).toInt(),
            peakUsageHour = peakHour,
            lateNightMinutes = lateNightMinutes,
            shortReopenBursts = shortReopenBursts,
            rapidAppSwitches = rapidAppSwitches,
            postUnlockSocialLaunches = postUnlockSocialLaunches,
            focusCompletionRatePercent = focusCompletionRate,
        )
    }

    fun computeHourlyProfile(usageRecords: List<UsageRecord>): List<Int> {
        val hourly = IntArray(24)
        for (record in usageRecords) {
            if (record.hourlyUsageMinutesCsv.isBlank()) continue
            val parts = record.hourlyUsageMinutesCsv.split(',')
            for (i in 0 until minOf(24, parts.size)) {
                hourly[i] += parts[i].toIntOrNull() ?: 0
            }
        }
        return hourly.toList()
    }
}

/**
 * Documented transparent Focus Score formula (0 - 100):
 * 1. Launch Control (0..25): Measures conscious resistance during smart delays and low impulsive short-reopens.
 * 2. Limit Compliance (0..25): Measures adherence to daily limits and avoiding emergency overrides.
 * 3. Focus Completion (0..25): Measures completed focus sessions vs interrupted sessions.
 * 4. Usage Reduction (0..25): Measures today's distracting app usage compared against the 7-day baseline.
 */
class FocusScoreCalculator {

    fun calculate(
        usageRecords: List<UsageRecord>,
        launchAttempts: List<LaunchAttempt>,
        focusSessions: List<FocusSession>,
        rules: List<ProtectionRule>,
        protectedApps: List<ProtectedApplication>,
    ): FocusScoreSummary {
        val protectedSet = protectedApps.filter { it.isProtected }.map { it.packageName }.toSet()
        val ruleMap = rules.associateBy { it.packageName }

        val recentDateKeys = (6 downTo 0).map { PersianDateUtils.dateKeyFor(it.toLong()) }
        val todayKey = recentDateKeys.last()
        val yesterdayKey = recentDateKeys[recentDateKeys.size - 2]

        val baselineDailyDistractingMinutes = recentDateKeys
            .filter { it != todayKey }
            .map { key ->
                val dayUsage = usageRecords.filter { it.dateKey == key }
                val distracting = if (protectedSet.isNotEmpty()) {
                    dayUsage.filter { it.packageName in protectedSet }
                } else {
                    dayUsage
                }
                (distracting.sumOf { it.totalDurationMillis } / 60_000L).toInt()
            }
            .filter { it > 0 }
            .let { nonZero -> if (nonZero.isEmpty()) 120 else nonZero.average().toInt().coerceAtLeast(30) }

        val dailyPoints = recentDateKeys.map { key ->
            val breakdown = scoreForSingleDay(
                dateKey = key,
                usageRecords = usageRecords.filter { it.dateKey == key },
                attempts = launchAttempts.filter { it.dateKey == key },
                sessions = focusSessions.filter { it.dateKey == key },
                protectedSet = protectedSet,
                ruleMap = ruleMap,
                baselineMinutes = baselineDailyDistractingMinutes,
            )
            DailyScorePoint(
                dateKey = key,
                dayShortFa = PersianDateUtils.formatDayOfWeekShortFromKey(key),
                score = breakdown.total,
                usageMinutes = breakdown.totalUsageMinutes,
                cancelledCount = breakdown.cancelledCount,
            )
        }

        val todayBreakdown = scoreForSingleDay(
            dateKey = todayKey,
            usageRecords = usageRecords.filter { it.dateKey == todayKey },
            attempts = launchAttempts.filter { it.dateKey == todayKey },
            sessions = focusSessions.filter { it.dateKey == todayKey },
            protectedSet = protectedSet,
            ruleMap = ruleMap,
            baselineMinutes = baselineDailyDistractingMinutes,
        )

        val todayScore = todayBreakdown.total
        val yesterdayScore = dailyPoints.firstOrNull { it.dateKey == yesterdayKey }?.score ?: todayScore
        val weeklyAverage = dailyPoints.map { it.score }.average().toInt()

        return FocusScoreSummary(
            todayScore = todayScore,
            yesterdayScore = yesterdayScore,
            weeklyAverage = weeklyAverage,
            deltaFromYesterday = todayScore - yesterdayScore,
            launchControlScore = todayBreakdown.launchControl,
            limitComplianceScore = todayBreakdown.limitCompliance,
            focusCompletionScore = todayBreakdown.focusCompletion,
            usageReductionScore = todayBreakdown.usageReduction,
            weeklyHistory = dailyPoints,
        )
    }

    private data class DayScoreBreakdown(
        val launchControl: Int,
        val limitCompliance: Int,
        val focusCompletion: Int,
        val usageReduction: Int,
        val totalUsageMinutes: Int,
        val cancelledCount: Int,
    ) {
        val total: Int get() = (launchControl + limitCompliance + focusCompletion + usageReduction).coerceIn(0, 100)
    }

    private fun scoreForSingleDay(
        dateKey: String,
        usageRecords: List<UsageRecord>,
        attempts: List<LaunchAttempt>,
        sessions: List<FocusSession>,
        protectedSet: Set<String>,
        ruleMap: Map<String, ProtectionRule>,
        baselineMinutes: Int,
    ): DayScoreBreakdown {
        val totalUsageMinutes = (usageRecords.sumOf { it.totalDurationMillis } / 60_000L).toInt()
        val cancelled = attempts.count { it.outcome == AttemptOutcome.CANCELLED }
        val proceeded = attempts.count { it.outcome == AttemptOutcome.PROCEEDED_AFTER_DELAY }
        val emergencies = attempts.count { it.outcome == AttemptOutcome.EMERGENCY_OVERRIDE }
        val shortReopens = usageRecords.sumOf { it.shortReopenCount }

        // 1. Launch control (0..25)
        val totalInterventions = cancelled + proceeded
        val resistBonus = if (totalInterventions > 0) {
            ((cancelled.toFloat() / totalInterventions.toFloat()) * 14f).toInt()
        } else {
            10
        }
        val reopenPenalty = (shortReopens * 2).coerceAtMost(11)
        val launchControl = (11 + resistBonus - reopenPenalty).coerceIn(0, 25)

        // 2. Limit compliance (0..25)
        val exceededLimits = usageRecords.count { rec ->
            val limit = ruleMap[rec.packageName]?.dailyLimitMinutes ?: 0
            limit > 0 && (rec.totalDurationMillis / 60_000L) > limit
        }
        val limitCompliance = (25 - exceededLimits * 6 - emergencies * 5).coerceIn(0, 25)

        // 3. Focus completion (0..25)
        val completedSessions = sessions.count { it.completed }
        val interruptedSessions = sessions.count { it.interrupted }
        val focusCompletion = if (sessions.isEmpty()) {
            12
        } else {
            (13 + completedSessions * 6 - interruptedSessions * 5).coerceIn(0, 25)
        }

        // 4. Usage reduction vs 7-day baseline (0..25)
        val distractingUsageMinutes = if (protectedSet.isNotEmpty()) {
            (usageRecords.filter { it.packageName in protectedSet }.sumOf { it.totalDurationMillis } / 60_000L).toInt()
        } else {
            totalUsageMinutes
        }
        val ratio = distractingUsageMinutes.toFloat() / baselineMinutes.coerceAtLeast(1).toFloat()
        val usageReduction = when {
            usageRecords.isEmpty() -> 15
            ratio <= 0.6f -> 25
            ratio <= 0.85f -> 22
            ratio <= 1.0f -> 18
            ratio <= 1.25f -> 12
            else -> 6
        }

        return DayScoreBreakdown(
            launchControl = launchControl,
            limitCompliance = limitCompliance,
            focusCompletion = focusCompletion,
            usageReduction = usageReduction,
            totalUsageMinutes = totalUsageMinutes,
            cancelledCount = cancelled,
        )
    }
}
