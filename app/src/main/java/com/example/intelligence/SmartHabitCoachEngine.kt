package com.example.intelligence

import com.example.database.BehavioralInsight
import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.ProtectionRule
import com.example.database.UsageRecord
import com.example.database.UserSettings
import com.example.domain.AttemptOutcome
import com.example.domain.InsightActionType
import com.example.domain.InsightSeverity
import com.example.domain.ProtectionMode
import com.example.utils.PersianDateUtils
import com.example.utils.PersianNumberUtils

data class CoachAnalysisInput(
    val todayKey: String,
    val usageAccessGranted: Boolean,
    val accessibilityEnabled: Boolean,
    val allUsageRecords: List<UsageRecord>,
    val launchAttempts: List<LaunchAttempt>,
    val focusSessions: List<FocusSession>,
    val rules: List<ProtectionRule>,
    val settings: UserSettings,
)

/**
 * Extensible contract for Smart Habit Coach ("مربی هوشمند من").
 * Offline rule-based analytics runs locally by default, and an optional AI provider can extend this interface later.
 */
interface HabitCoachProvider {
    fun generateInsights(input: CoachAnalysisInput): List<BehavioralInsight>
}

class RuleBasedHabitCoachEngine : HabitCoachProvider {

    override fun generateInsights(input: CoachAnalysisInput): List<BehavioralInsight> {
        val insights = mutableListOf<BehavioralInsight>()
        val today = input.todayKey
        val todayRecords = input.allUsageRecords.filter { it.dateKey == today }
        val pastRecords = input.allUsageRecords.filter { it.dateKey != today }
        val ruleMap = input.rules.associateBy { it.packageName }

        if (!input.usageAccessGranted) {
            insights.add(
                BehavioralInsight(
                    dateKey = today,
                    title = "نیازمند دسترسی آمار استفاده",
                    message = "برای اینکه مربی هوشمند بتواند الگوی واقعی بازکردن برنامه‌ها و زمان مصرف را تحلیل کند، دسترسی آمار استفاده (Usage Access) لازم است.",
                    evidenceSummary = "وضعیت فعلی: دسترسی آمار استفاده غیرفعال است.",
                    category = "پیکربندی",
                    severity = InsightSeverity.INFO,
                    actionType = InsightActionType.NONE,
                ),
            )
        }

        if (todayRecords.isNotEmpty()) {
            // 1. Compare top app launches today vs 7-day average
            val topByLaunches = todayRecords.maxByOrNull { it.launchCount }
            if (topByLaunches != null && topByLaunches.launchCount >= 6) {
                val pastForApp = pastRecords.filter { it.packageName == topByLaunches.packageName }
                val avgLaunches = if (pastForApp.isNotEmpty()) {
                    pastForApp.map { it.launchCount }.average().toInt()
                } else {
                    0
                }
                val currentRule = ruleMap[topByLaunches.packageName]
                val needsDelay = currentRule == null ||
                    (currentRule.protectionMode == ProtectionMode.NONE) ||
                    (currentRule.protectionMode == ProtectionMode.SMART_DELAY && currentRule.delaySeconds < 30)

                val comparisonText = if (avgLaunches > 0 && topByLaunches.launchCount > avgLaunches) {
                    "این تعداد از میانگین روزهای قبل (${PersianNumberUtils.formatInt(avgLaunches)} بار) بیشتر است."
                } else {
                    "مجموع زمان امروز این برنامه ${PersianNumberUtils.formatDurationMinutes(topByLaunches.totalDurationMillis / 60_000L)} بوده است."
                }

                insights.add(
                    BehavioralInsight(
                        dateKey = today,
                        title = "افزایش دفعات بازکردن ${topByLaunches.appName}",
                        message = "امروز «${topByLaunches.appName}» را ${PersianNumberUtils.formatInt(topByLaunches.launchCount)} بار باز کرده‌ای. $comparisonText",
                        evidenceSummary = "داده ثبت‌شده: ${PersianNumberUtils.formatInt(topByLaunches.launchCount)} نوبت بازکردن در تاریخ امروز.",
                        category = "الگوی تکرار",
                        severity = InsightSeverity.WARNING,
                        actionType = if (needsDelay) InsightActionType.SET_DELAY_30S else InsightActionType.VIEW_REPORTS,
                        actionPackageName = topByLaunches.packageName,
                        actionParamSeconds = 30,
                    ),
                )
            }

            // 2. Peak hour analysis across available usage
            val hourlyTotals = LongArray(24)
            for (rec in input.allUsageRecords) {
                if (rec.hourlyUsageMinutesCsv.isBlank()) continue
                val parts = rec.hourlyUsageMinutesCsv.split(',')
                for (i in 0 until minOf(24, parts.size)) {
                    hourlyTotals[i] += parts[i].toLongOrNull() ?: 0L
                }
            }
            val peakHour = hourlyTotals.indices.maxByOrNull { hourlyTotals[it] } ?: -1
            if (peakHour >= 0 && hourlyTotals[peakHour] >= 15L) {
                val endHour = (peakHour + 2) % 24
                insights.add(
                    BehavioralInsight(
                        dateKey = today,
                        title = "ساعت اوج استفاده دیجیتال",
                        message = "بیشترین میزان استفاده تو در روزهای ثبت‌شده بین ساعت ${PersianNumberUtils.formatInt(peakHour)} تا ${PersianNumberUtils.formatInt(endHour)} بوده است. برنامه‌ریزی یک جلسه تمرکز در این بازه بیشترین اثر را دارد.",
                        evidenceSummary = "سهم مصرف در این بازه: ${PersianNumberUtils.formatDurationMinutes(hourlyTotals[peakHour])} در ساعت اوج.",
                        category = "الگوی زمانی",
                        severity = InsightSeverity.INFO,
                        actionType = InsightActionType.START_FOCUS_25M,
                    ),
                )
            }

            // 3. Late-night usage pattern
            val lateNightMinutes = (todayRecords.sumOf { it.lateNightDurationMillis } / 60_000L).toInt()
            if (lateNightMinutes >= 15) {
                insights.add(
                    BehavioralInsight(
                        dateKey = today,
                        title = "مصرف شبانه در ساعات استراحت",
                        message = "امروز ${PersianNumberUtils.formatInt(lateNightMinutes)} دقیقه در ساعات پایانی شب (بعد از ۲۲ یا بامداد) از برنامه‌ها استفاده کرده‌ای. فعال‌سازی محدودیت ساعات خواب به کاهش خستگی چشم و خواب بهتر کمک می‌کند.",
                        evidenceSummary = "مصرف شبانه ثبت‌شده: ${PersianNumberUtils.formatInt(lateNightMinutes)} دقیقه.",
                        category = "ساعات خواب",
                        severity = InsightSeverity.WARNING,
                        actionType = if (!input.settings.sleepModeEnabled) InsightActionType.ENABLE_SLEEP_LIMIT else InsightActionType.NONE,
                    ),
                )
            }

            // 4. Short-interval reopens & rapid app switching
            val shortReopens = todayRecords.sumOf { it.shortReopenCount }
            val rapidSwitches = todayRecords.sumOf { it.rapidSwitchCount }
            if (shortReopens >= 4 || rapidSwitches >= 5) {
                insights.add(
                    BehavioralInsight(
                        dateKey = today,
                        title = "الگوی جابه‌جایی سریع بین برنامه‌ها",
                        message = "امروز ${PersianNumberUtils.formatInt(shortReopens)} بار در فاصله کمتر از ۵ دقیقه یک برنامه را دوباره باز کرده‌ای و ${PersianNumberUtils.formatInt(rapidSwitches)} جابه‌جایی سریع بین برنامه‌ها ثبت شده است.",
                        evidenceSummary = "تعداد بازگشت سریع: ${PersianNumberUtils.formatInt(shortReopens)} | جابه‌جایی سریع: ${PersianNumberUtils.formatInt(rapidSwitches)}",
                        category = "پراکندگی توجه",
                        severity = InsightSeverity.WARNING,
                        actionType = InsightActionType.START_FOCUS_25M,
                    ),
                )
            }

            // 5. Post-unlock habit
            val postUnlockCount = todayRecords.sumOf { it.postUnlockLaunchCount }
            if (postUnlockCount >= 5) {
                insights.add(
                    BehavioralInsight(
                        dateKey = today,
                        title = "بازکردن فوری پس از بازشدن قفل گوشی",
                        message = "امروز ${PersianNumberUtils.formatInt(postUnlockCount)} بار کمتر از یک دقیقه پس از باز کردن قفل صفحه، مستقیم وارد برنامه‌های نصب‌شده شده‌ای. تأخیر ۱۵ تا ۳۰ ثانیه‌ای این عادت خودکار را می‌شکند.",
                        evidenceSummary = "رویدادهای ثبت‌شده بلافاصله پس از قفل‌گشایی: ${PersianNumberUtils.formatInt(postUnlockCount)} بار.",
                        category = "عادت بازکردن",
                        severity = InsightSeverity.INFO,
                        actionType = InsightActionType.VIEW_REPORTS,
                    ),
                )
            }
        }

        // 6. Positive reinforcement from real conscious cancellations
        val todayCancelled = input.launchAttempts.count {
            it.dateKey == today && it.outcome == AttemptOutcome.CANCELLED
        }
        if (todayCancelled > 0) {
            val savedMinutes = input.launchAttempts
                .filter { it.dateKey == today && it.outcome == AttemptOutcome.CANCELLED }
                .sumOf { it.savedEstimatedSeconds } / 60
            insights.add(
                BehavioralInsight(
                    dateKey = today,
                    title = "پیشرفت در تصمیم‌گیری آگاهانه",
                    message = "امروز ${PersianNumberUtils.formatInt(todayCancelled)} بار در صفحه مکث اپیکدیا تصمیم گرفتی وارد برنامه نشوی و حدود ${PersianNumberUtils.formatInt(savedMinutes)} دقیقه زمان ذخیره کردی. این روند را ادامه بده.",
                    evidenceSummary = "تعداد انصراف‌های ثبت‌شده امروز: ${PersianNumberUtils.formatInt(todayCancelled)} مورد.",
                    category = "پیشرفت مثبت",
                    severity = InsightSeverity.POSITIVE,
                    actionType = InsightActionType.NONE,
                ),
            )
        }

        // 7. Honest observation when no usage records exist yet
        if (insights.isEmpty()) {
            insights.add(
                BehavioralInsight(
                    dateKey = today,
                    title = "در حال جمع‌آوری داده‌های واقعی",
                    message = "تا این لحظه داده کافی برای مقایسه رفتار روزانه و هفتگی ثبت نشده است. برنامه‌هایی را که می‌خواهی کنترل کنی انتخاب کرده و مجوزها را فعال نگه دار تا تحلیل‌های دقیق نمایش داده شود.",
                    evidenceSummary = "تاریخ امروز: ${PersianDateUtils.formatJalaliToday()}",
                    category = "شروع تحلیل",
                    severity = InsightSeverity.INFO,
                    actionType = InsightActionType.NONE,
                ),
            )
        }

        return insights
    }
}
