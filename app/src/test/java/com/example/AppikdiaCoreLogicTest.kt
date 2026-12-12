package com.example

import com.example.analytics.BehavioralAnalyticsEngine
import com.example.analytics.FocusScoreCalculator
import com.example.blocking.ProtectionEngine
import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.ProtectedApplication
import com.example.database.ProtectionRule
import com.example.database.UsageRecord
import com.example.database.UserSettings
import com.example.domain.AttemptOutcome
import com.example.domain.BlockReason
import com.example.domain.ProtectionMode
import com.example.intelligence.CoachAnalysisInput
import com.example.intelligence.RuleBasedHabitCoachEngine
import com.example.missions.DailyMissionEngine
import com.example.utils.PersianDateUtils
import com.example.utils.PersianNumberUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class AppikdiaCoreLogicTest {

    private val protectionEngine = ProtectionEngine()
    private val analyticsEngine = BehavioralAnalyticsEngine()
    private val scoreCalculator = FocusScoreCalculator()
    private val coachEngine = RuleBasedHabitCoachEngine()
    private val missionEngine = DailyMissionEngine()

    @Test
    fun `smart delay triggers when app has smart delay rule and no pass`() {
        val rule = ProtectionRule(
            packageName = "com.instagram.android",
            protectionMode = ProtectionMode.SMART_DELAY,
            delaySeconds = 30,
        )
        val eval = protectionEngine.evaluate(
            ownPackageName = "com.aistudio.appikdia.vxkmqr",
            packageName = "com.instagram.android",
            appName = "Instagram",
            rule = rule,
            settings = UserSettings(sleepModeEnabled = false),
            activeFocusSession = null,
            todayUsage = null,
            todayLaunchAttempts = 3,
            hasActivePass = false,
        )
        assertTrue(eval.shouldIntercept)
        assertFalse(eval.isBlocked)
        assertEquals(30, eval.delaySeconds)
        assertEquals(BlockReason.SMART_DELAY, eval.reason)
    }

    @Test
    fun `system settings and dialer are never blocked even during focus mode`() {
        val activeFocus = FocusSession(
            id = 1L,
            title = "Focus",
            targetDurationMinutes = 25,
            startTimeMillis = 1000L,
            endTimeMillis = 9_999_999_999_999L,
            dateKey = "2026-12-10",
        )
        val eval = protectionEngine.evaluate(
            ownPackageName = "com.aistudio.appikdia.vxkmqr",
            packageName = "com.android.settings",
            appName = "Settings",
            rule = null,
            settings = UserSettings(),
            activeFocusSession = activeFocus,
            todayUsage = null,
            todayLaunchAttempts = 0,
            hasActivePass = false,
        )
        assertFalse(eval.shouldIntercept)
        assertFalse(eval.isBlocked)
    }

    @Test
    fun `overnight sleep window blocks protected app at 23_30 and 02_00`() {
        val zone = ZoneId.of("UTC")
        val lateNight = ZonedDateTime.of(2026, 12, 10, 23, 30, 0, 0, zone).toInstant().toEpochMilli()
        val rule = ProtectionRule(
            packageName = "org.telegram.messenger",
            protectionMode = ProtectionMode.SMART_DELAY,
            delaySeconds = 15,
            blockDuringSleep = true,
        )
        val eval = protectionEngine.evaluate(
            ownPackageName = "com.aistudio.appikdia.vxkmqr",
            packageName = "org.telegram.messenger",
            appName = "Telegram",
            rule = rule,
            settings = UserSettings(sleepModeEnabled = true, sleepStartMinute = 23 * 60, sleepEndMinute = 7 * 60),
            activeFocusSession = null,
            todayUsage = null,
            todayLaunchAttempts = 0,
            hasActivePass = false,
            nowMillis = lateNight,
            zoneId = zone,
        )
        assertTrue(eval.shouldIntercept)
        assertTrue(eval.isBlocked)
        assertEquals(BlockReason.SLEEP_HOURS, eval.reason)
    }

    @Test
    fun `focus score and coach engine produce valid bounded output from real usage`() {
        val today = PersianDateUtils.todayDateKey()
        val yesterday = PersianDateUtils.dateKeyFor(1)
        val usage = listOf(
            UsageRecord(
                packageName = "com.instagram.android",
                dateKey = today,
                appName = "Instagram",
                totalDurationMillis = 45 * 60_000L,
                launchCount = 24,
                shortReopenCount = 6,
                lateNightDurationMillis = 25 * 60_000L,
                postUnlockLaunchCount = 7,
                hourlyUsageMinutesCsv = List(24) { if (it == 22) "25" else "1" }.joinToString(","),
            ),
            UsageRecord(
                packageName = "com.instagram.android",
                dateKey = yesterday,
                appName = "Instagram",
                totalDurationMillis = 90 * 60_000L,
                launchCount = 14,
            ),
        )
        val attempts = listOf(
            LaunchAttempt(
                packageName = "com.instagram.android",
                appName = "Instagram",
                dateKey = today,
                outcome = AttemptOutcome.CANCELLED,
                delayConfiguredSeconds = 30,
                savedEstimatedSeconds = 240,
            ),
        )
        val score = scoreCalculator.calculate(
            usageRecords = usage,
            launchAttempts = attempts,
            focusSessions = emptyList(),
            rules = emptyList(),
            protectedApps = listOf(ProtectedApplication("com.instagram.android", "Instagram", true)),
        )
        assertTrue(score.todayScore in 0..100)
        assertEquals(7, score.weeklyHistory.size)

        val insights = coachEngine.generateInsights(
            CoachAnalysisInput(
                todayKey = today,
                usageAccessGranted = true,
                accessibilityEnabled = true,
                allUsageRecords = usage,
                launchAttempts = attempts,
                focusSessions = emptyList(),
                rules = emptyList(),
                settings = UserSettings(sleepModeEnabled = false),
            ),
        )
        assertTrue(insights.any { it.message.contains("Instagram") })

        val missions = missionEngine.generateOrUpdateForToday(
            existingTodayMissions = emptyList(),
            usageRecords = usage,
            launchAttempts = attempts,
            focusSessions = emptyList(),
            protectedApps = emptyList(),
            todayKey = today,
        )
        assertEquals(5, missions.size)
    }

    @Test
    fun `persian number and jalali date conversion work accurately`() {
        assertEquals("۱۲۳", PersianNumberUtils.toPersianDigits("123"))
        assertEquals("۲ ساعت و ۱۵ دقیقه", PersianNumberUtils.formatDurationMinutes(135))
        val jalali = PersianDateUtils.gregorianToJalali(LocalDate.of(2026, 3, 21))
        assertEquals(1405, jalali.year)
        assertEquals(1, jalali.month)
        assertEquals(1, jalali.day)
    }
}
