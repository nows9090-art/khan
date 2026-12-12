package com.example.repository

import android.content.Context
import com.example.analytics.BehavioralAnalyticsEngine
import com.example.analytics.FocusScoreCalculator
import com.example.data.AppPreferencesDataStore
import com.example.data.DataBackupManager
import com.example.database.AppikdiaDatabase
import com.example.database.BehavioralInsight
import com.example.database.CommitmentLock
import com.example.database.DailyMission
import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.ProtectedApplication
import com.example.database.ProtectionRule
import com.example.database.UsageRecord
import com.example.database.UserSettings
import com.example.domain.AppWithProtection
import com.example.domain.BehavioralMetricsSnapshot
import com.example.domain.FocusScoreSummary
import com.example.domain.InsightActionType
import com.example.domain.InstalledAppInfo
import com.example.domain.ProtectionMode
import com.example.focus.CommitmentLockManager
import com.example.focus.FocusSessionManager
import com.example.intelligence.CoachAnalysisInput
import com.example.intelligence.HabitCoachProvider
import com.example.intelligence.RuleBasedHabitCoachEngine
import com.example.missions.DailyMissionEngine
import com.example.permissions.PermissionMonitor
import com.example.usage.InstalledAppsProvider
import com.example.usage.UsageStatsTracker
import com.example.utils.PersianDateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AppikdiaRepository(
    private val context: Context,
    private val database: AppikdiaDatabase,
    private val prefs: AppPreferencesDataStore,
    val permissionMonitor: PermissionMonitor,
    val installedAppsProvider: InstalledAppsProvider,
    private val usageStatsTracker: UsageStatsTracker,
    val focusSessionManager: FocusSessionManager,
    val commitmentLockManager: CommitmentLockManager,
    val dataBackupManager: DataBackupManager,
    private val analyticsEngine: BehavioralAnalyticsEngine = BehavioralAnalyticsEngine(),
    private val focusScoreCalculator: FocusScoreCalculator = FocusScoreCalculator(),
    private val coachEngine: HabitCoachProvider = RuleBasedHabitCoachEngine(),
    private val missionEngine: DailyMissionEngine = DailyMissionEngine(),
) {
    private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())

    val settingsFlow: Flow<UserSettings> = database.userSettingsDao().observe()
        .map { it ?: UserSettings() }

    val onboardingCompletedFlow: Flow<Boolean> = prefs.onboardingCompletedFlow

    val activeCommitmentFlow: Flow<CommitmentLock?> = commitmentLockManager.observeActiveLock()

    val focusSessionsFlow: Flow<List<FocusSession>> = focusSessionManager.observeAllSessions()

    val insightsFlow: Flow<List<BehavioralInsight>> = database.behavioralInsightDao().observeActive()

    val todayMissionsFlow: Flow<List<DailyMission>> =
        database.dailyMissionDao().observeForDate(PersianDateUtils.todayDateKey())

    val recentUsageRecordsFlow: Flow<List<UsageRecord>> =
        database.usageRecordDao().observeFromDate(PersianDateUtils.dateKeyFor(30))

    val recentLaunchAttemptsFlow: Flow<List<LaunchAttempt>> =
        database.launchAttemptDao().observeFromDate(PersianDateUtils.dateKeyFor(30))

    val appsWithProtectionFlow: Flow<List<AppWithProtection>> = combine(
        installedAppsFlow,
        database.protectedApplicationDao().observeAll(),
        database.protectionRuleDao().observeAll(),
        database.usageRecordDao().observeForDate(PersianDateUtils.todayDateKey()),
        database.launchAttemptDao().observeForDate(PersianDateUtils.todayDateKey()),
    ) { installed, protectedList, rules, todayUsage, todayAttempts ->
        val protectedMap = protectedList.associateBy { it.packageName }
        val ruleMap = rules.associateBy { it.packageName }
        val usageMap = todayUsage.associateBy { it.packageName }
        val blockedCounts = todayAttempts.groupingBy { it.packageName }.eachCount()

        installed.map { app ->
            val prot = protectedMap[app.packageName]
            val rule = ruleMap[app.packageName]
            val usage = usageMap[app.packageName]
            AppWithProtection(
                packageName = app.packageName,
                appName = app.appName,
                icon = app.icon,
                isSuggestedSocial = app.isSuggestedSocial,
                isProtected = prot?.isProtected == true && rule != null && rule.protectionMode != ProtectionMode.NONE,
                protectionMode = rule?.protectionMode ?: ProtectionMode.NONE,
                delaySeconds = rule?.delaySeconds ?: 0,
                dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
                blockDuringFocus = rule?.blockDuringFocus ?: true,
                blockDuringSleep = rule?.blockDuringSleep ?: true,
                scheduleEnabled = rule?.scheduleEnabled ?: false,
                scheduleDaysMask = rule?.scheduleDaysMask ?: 127,
                scheduleStartMinute = rule?.scheduleStartMinute ?: (9 * 60),
                scheduleEndMinute = rule?.scheduleEndMinute ?: (17 * 60),
                todayUsageMillis = usage?.totalDurationMillis ?: 0L,
                todayLaunchCount = usage?.launchCount ?: 0,
                todayBlockedCount = blockedCounts[app.packageName] ?: 0,
            )
        }
    }

    suspend fun initializeDefaultsIfNeeded() {
        val current = database.userSettingsDao().get()
        if (current == null) {
            database.userSettingsDao().upsert(UserSettings())
        }
    }

    suspend fun refreshInstalledApps() {
        installedAppsFlow.value = installedAppsProvider.getLaunchableApps()
    }

    suspend fun syncUsageAndAnalyzeHabits() {
        initializeDefaultsIfNeeded()
        permissionMonitor.refresh()
        if (installedAppsFlow.value.isEmpty()) {
            refreshInstalledApps()
        }

        val collected = usageStatsTracker.collectUsageRecordsForRecentDays(days = 7)
        if (collected.isNotEmpty()) {
            database.usageRecordDao().upsertAll(collected)
        }

        val todayKey = PersianDateUtils.todayDateKey()
        val from30Key = PersianDateUtils.dateKeyFor(30)
        val usageRecords = database.usageRecordDao().getFromDate(from30Key)
        val launchAttempts = database.launchAttemptDao().getFromDate(from30Key)
        val focusSessions = database.focusSessionDao().getFromDate(from30Key)
        val rules = database.protectionRuleDao().getAll()
        val protectedApps = database.protectedApplicationDao().getProtectedList()
        val settings = database.userSettingsDao().get() ?: UserSettings()

        // Generate insights
        val input = CoachAnalysisInput(
            todayKey = todayKey,
            usageAccessGranted = permissionMonitor.isUsageAccessGranted(),
            accessibilityEnabled = permissionMonitor.isAccessibilityServiceEnabled(),
            allUsageRecords = usageRecords,
            launchAttempts = launchAttempts,
            focusSessions = focusSessions,
            rules = rules,
            settings = settings,
        )
        val generatedInsights = coachEngine.generateInsights(input)
        database.behavioralInsightDao().clearUnappliedForDate(todayKey)
        database.behavioralInsightDao().insertAll(generatedInsights)

        // Update daily missions
        val existingMissions = database.dailyMissionDao().getForDate(todayKey)
        val updatedMissions = missionEngine.generateOrUpdateForToday(
            existingTodayMissions = existingMissions,
            usageRecords = usageRecords,
            launchAttempts = launchAttempts,
            focusSessions = focusSessions,
            protectedApps = protectedApps,
            todayKey = todayKey,
        )
        database.dailyMissionDao().insertAll(updatedMissions)
        prefs.setLastAnalysisMillis(System.currentTimeMillis())
    }

    suspend fun completeOnboarding() {
        initializeDefaultsIfNeeded()
        val current = database.userSettingsDao().get() ?: UserSettings()
        database.userSettingsDao().upsert(current.copy(onboardingCompleted = true))
        prefs.setOnboardingCompleted(true)
    }

    suspend fun saveAppProtectionRule(
        packageName: String,
        appName: String,
        isSuggestedSocial: Boolean,
        rule: ProtectionRule,
    ) {
        val isProtected = rule.protectionMode != ProtectionMode.NONE
        database.protectedApplicationDao().upsert(
            ProtectedApplication(
                packageName = packageName,
                appName = appName,
                isProtected = isProtected,
                isSuggestedSocial = isSuggestedSocial,
            ),
        )
        database.protectionRuleDao().upsert(rule.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val current = database.userSettingsDao().get() ?: UserSettings()
        database.userSettingsDao().upsert(transform(current))
    }

    suspend fun applyInsightAction(insight: BehavioralInsight) {
        when (insight.actionType) {
            InsightActionType.SET_DELAY_30S -> {
                val pkg = insight.actionPackageName ?: return
                val appName = installedAppsProvider.getAppName(pkg)
                val existing = database.protectionRuleDao().getByPackage(pkg)
                val newRule = (existing ?: ProtectionRule(packageName = pkg)).copy(
                    protectionMode = ProtectionMode.SMART_DELAY,
                    delaySeconds = insight.actionParamSeconds.coerceAtLeast(30),
                )
                saveAppProtectionRule(pkg, appName, true, newRule)
            }

            InsightActionType.ENABLE_SLEEP_LIMIT -> {
                updateSettings { it.copy(sleepModeEnabled = true) }
            }

            InsightActionType.START_FOCUS_25M -> {
                val protectedPackages = database.protectedApplicationDao().getProtectedList().map { it.packageName }
                focusSessionManager.startSession("جلسه تمرکز پیشنهادی مربی", 25, protectedPackages)
            }

            else -> Unit
        }
        database.behavioralInsightDao().markApplied(insight.id)
    }

    suspend fun dismissInsight(id: Long) {
        database.behavioralInsightDao().dismiss(id)
    }

    fun computeTodaySnapshot(
        usageRecords: List<UsageRecord>,
        launchAttempts: List<LaunchAttempt>,
        focusSessions: List<FocusSession>,
        protectedApps: Set<String>,
    ): BehavioralMetricsSnapshot {
        return analyticsEngine.buildSnapshotForDate(
            dateKey = PersianDateUtils.todayDateKey(),
            usageRecords = usageRecords,
            launchAttempts = launchAttempts,
            focusSessions = focusSessions,
            protectedApps = protectedApps,
        )
    }

    fun computeFocusScore(
        usageRecords: List<UsageRecord>,
        launchAttempts: List<LaunchAttempt>,
        focusSessions: List<FocusSession>,
        rules: List<ProtectionRule>,
        protectedApps: List<ProtectedApplication>,
    ): FocusScoreSummary {
        return focusScoreCalculator.calculate(
            usageRecords = usageRecords,
            launchAttempts = launchAttempts,
            focusSessions = focusSessions,
            rules = rules,
            protectedApps = protectedApps,
        )
    }

    fun computeHourlyProfile(usageRecords: List<UsageRecord>): List<Int> =
        analyticsEngine.computeHourlyProfile(usageRecords)

    fun observeProtectedApps(): Flow<List<ProtectedApplication>> =
        database.protectedApplicationDao().observeAll()

    fun observeRules(): Flow<List<ProtectionRule>> =
        database.protectionRuleDao().observeAll()

    suspend fun quickProtectRecommendedSocialApps() {
        if (installedAppsFlow.value.isEmpty()) refreshInstalledApps()
        val apps = installedAppsFlow.value.filter { it.isSuggestedSocial }
        for (app in apps) {
            val existing = database.protectionRuleDao().getByPackage(app.packageName)
            if (existing == null) {
                saveAppProtectionRule(
                    packageName = app.packageName,
                    appName = app.appName,
                    isSuggestedSocial = true,
                    rule = ProtectionRule(
                        packageName = app.packageName,
                        protectionMode = ProtectionMode.SMART_DELAY,
                        delaySeconds = 15,
                    ),
                )
            }
        }
    }
}
