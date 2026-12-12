package com.example.missions

import com.example.database.DailyMission
import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.ProtectedApplication
import com.example.database.UsageRecord
import com.example.domain.AttemptOutcome
import com.example.domain.MissionType
import com.example.utils.PersianDateUtils

class DailyMissionEngine {

    fun generateOrUpdateForToday(
        existingTodayMissions: List<DailyMission>,
        usageRecords: List<UsageRecord>,
        launchAttempts: List<LaunchAttempt>,
        focusSessions: List<FocusSession>,
        protectedApps: List<ProtectedApplication>,
        todayKey: String = PersianDateUtils.todayDateKey(),
    ): List<DailyMission> {
        val protectedSet = protectedApps.filter { it.isProtected }.map { it.packageName }.toSet()
        val todayUsage = usageRecords.filter { it.dateKey == todayKey }
        val todayAttempts = launchAttempts.filter { it.dateKey == todayKey }
        val todayFocus = focusSessions.filter { it.dateKey == todayKey }

        val completedFocusMinutes = todayFocus
            .filter { it.completed }
            .sumOf { it.targetDurationMinutes }

        val cancelledCount = todayAttempts.count { it.outcome == AttemptOutcome.CANCELLED }
        val lateNightMinutes = (todayUsage.sumOf { it.lateNightDurationMillis } / 60_000L).toInt()
        val shortReopens = todayUsage.sumOf { it.shortReopenCount }

        val topProtectedToday = todayUsage
            .filter { protectedSet.isEmpty() || it.packageName in protectedSet }
            .maxByOrNull { it.totalDurationMillis }

        val distractingTodayMin = (todayUsage
            .filter { protectedSet.isEmpty() || it.packageName in protectedSet }
            .sumOf { it.totalDurationMillis } / 60_000L).toInt()

        val pastDates = usageRecords.map { it.dateKey }.filter { it != todayKey }.distinct()
        val pastDistractingAvgMin = if (pastDates.isNotEmpty()) {
            pastDates.map { key ->
                (usageRecords.filter { it.dateKey == key && (protectedSet.isEmpty() || it.packageName in protectedSet) }
                    .sumOf { it.totalDurationMillis } / 60_000L).toInt()
            }.average().toInt().coerceAtLeast(30)
        } else {
            90
        }
        val reductionTargetMin = (pastDistractingAvgMin * 0.8f).toInt().coerceAtLeast(15)
        val reductionProgress = if (distractingTodayMin <= reductionTargetMin && todayUsage.isNotEmpty()) 1 else 0

        val existingByType = existingTodayMissions.associateBy { it.missionType }

        val templates = listOf(
            DailyMission(
                id = existingByType[MissionType.COMPLETE_FOCUS_25_MIN]?.id ?: 0L,
                dateKey = todayKey,
                missionType = MissionType.COMPLETE_FOCUS_25_MIN,
                title = "تکمیل یک جلسه تمرکز ۲۵ دقیقه‌ای",
                description = "حداقل ۲۵ دقیقه حالت تمرکز را بدون خروج اضطراری به پایان برسان.",
                targetValue = 25,
                currentValue = completedFocusMinutes.coerceAtMost(25),
                isCompleted = completedFocusMinutes >= 25,
            ),
            DailyMission(
                id = existingByType[MissionType.RESIST_LAUNCH_3_TIMES]?.id ?: 0L,
                dateKey = todayKey,
                missionType = MissionType.RESIST_LAUNCH_3_TIMES,
                title = "۳ تصمیم آگاهانه برای بازنکردن برنامه",
                description = "در صفحه شمارش معکوس تأخیر هوشمند ۳ بار گزینه «منصرف شدم» را انتخاب کن.",
                targetValue = 3,
                currentValue = cancelledCount.coerceAtMost(3),
                isCompleted = cancelledCount >= 3,
            ),
            DailyMission(
                id = existingByType[MissionType.NO_TOP_APP_60_MIN]?.id ?: 0L,
                dateKey = todayKey,
                missionType = MissionType.NO_TOP_APP_60_MIN,
                title = "کنترل بازگشت سریع به برنامه‌ها",
                description = "امروز تعداد بازگشت‌های فوری کمتر از ۵ دقیقه را زیر ۳ نوبت نگه دار.",
                targetValue = 1,
                currentValue = if (shortReopens <= 3 && todayUsage.isNotEmpty()) 1 else 0,
                isCompleted = shortReopens <= 3 && (cancelledCount > 0 || completedFocusMinutes > 0),
                targetPackageName = topProtectedToday?.packageName,
            ),
            DailyMission(
                id = existingByType[MissionType.SLEEP_HOURS_DISCIPLINE]?.id ?: 0L,
                dateKey = todayKey,
                missionType = MissionType.SLEEP_HOURS_DISCIPLINE,
                title = "عدم استفاده در ساعات خواب شبانه",
                description = "مصرف شبانه بعد از ساعت ۲۲ را کمتر از ۱۰ دقیقه نگه دار.",
                targetValue = 1,
                currentValue = if (lateNightMinutes < 10) 1 else 0,
                isCompleted = lateNightMinutes < 10 && (todayUsage.isNotEmpty() || completedFocusMinutes > 0),
            ),
            DailyMission(
                id = existingByType[MissionType.REDUCE_DISTRACTING_20_PCT]?.id ?: 0L,
                dateKey = todayKey,
                missionType = MissionType.REDUCE_DISTRACTING_20_PCT,
                title = "کاهش ۲۰ درصدی مصرف برنامه‌های حواس‌پرت‌کن",
                description = "مجموع مصرف برنامه‌های محافظت‌شده را زیر سقف هدف نگه دار.",
                targetValue = 1,
                currentValue = reductionProgress,
                isCompleted = reductionProgress == 1 && completedFocusMinutes >= 15,
            ),
        )

        return templates
    }
}
