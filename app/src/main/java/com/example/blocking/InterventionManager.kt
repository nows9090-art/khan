package com.example.blocking

import android.content.Context
import android.content.Intent
import com.example.accessibility.AppikdiaAccessibilityService
import com.example.database.AppikdiaDatabase
import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.ProtectionRule
import com.example.database.UsageRecord
import com.example.database.UserSettings
import com.example.domain.AttemptOutcome
import com.example.domain.BlockReason
import com.example.domain.ProtectionEvaluation
import com.example.usage.InstalledAppsProvider
import com.example.utils.PersianDateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class InterventionManager(
    private val context: Context,
    private val database: AppikdiaDatabase,
    private val installedAppsProvider: InstalledAppsProvider,
    private val protectionEngine: ProtectionEngine = ProtectionEngine(),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val temporaryPasses = ConcurrentHashMap<String, Long>()
    private val lastInterceptMillis = ConcurrentHashMap<String, Long>()

    @Volatile
    private var cachedRules: Map<String, ProtectionRule> = emptyMap()

    @Volatile
    private var cachedProtectedNames: Map<String, String> = emptyMap()

    @Volatile
    private var cachedSettings: UserSettings = UserSettings()

    @Volatile
    private var cachedActiveFocus: FocusSession? = null

    @Volatile
    private var cachedTodayUsage: Map<String, UsageRecord> = emptyMap()

    @Volatile
    private var cachedTodayAttemptsCount: Map<String, Int> = emptyMap()

    init {
        observeStateInBackground()
    }

    private fun observeStateInBackground() {
        scope.launch {
            database.protectionRuleDao().observeAll().collectLatest { rules ->
                cachedRules = rules.associateBy { it.packageName }
            }
        }
        scope.launch {
            database.protectedApplicationDao().observeAll().collectLatest { apps ->
                cachedProtectedNames = apps.filter { it.isProtected }.associate { it.packageName to it.appName }
            }
        }
        scope.launch {
            database.userSettingsDao().observe().collectLatest { settings ->
                if (settings != null) cachedSettings = settings
            }
        }
        scope.launch {
            database.focusSessionDao().observeAll().collectLatest { sessions ->
                val now = System.currentTimeMillis()
                cachedActiveFocus = sessions.firstOrNull { !it.completed && !it.interrupted && now < it.endTimeMillis }
            }
        }
        scope.launch {
            val today = PersianDateUtils.todayDateKey()
            database.usageRecordDao().observeForDate(today).collectLatest { records ->
                cachedTodayUsage = records.associateBy { it.packageName }
            }
        }
        scope.launch {
            val today = PersianDateUtils.todayDateKey()
            database.launchAttemptDao().observeForDate(today).collectLatest { attempts ->
                cachedTodayAttemptsCount = attempts.groupingBy { it.packageName }.eachCount()
            }
        }
    }

    fun onForegroundPackageChanged(packageName: String) {
        val now = System.currentTimeMillis()
        val lastAt = lastInterceptMillis[packageName] ?: 0L
        if (now - lastAt < 1200L) return

        val passUntil = temporaryPasses[packageName] ?: 0L
        val hasPass = now < passUntil
        if (!hasPass && passUntil > 0L) {
            temporaryPasses.remove(packageName)
        }

        val rule = cachedRules[packageName]
        val hasFocusRule = cachedActiveFocus?.let {
            !it.completed && !it.interrupted && now < it.endTimeMillis
        } == true

        if (rule == null && !hasFocusRule) return

        val appName = cachedProtectedNames[packageName] ?: installedAppsProvider.getAppName(packageName)
        val evaluation = protectionEngine.evaluate(
            ownPackageName = context.packageName,
            packageName = packageName,
            appName = appName,
            rule = rule,
            settings = cachedSettings,
            activeFocusSession = cachedActiveFocus,
            todayUsage = cachedTodayUsage[packageName],
            todayLaunchAttempts = cachedTodayAttemptsCount[packageName] ?: 0,
            hasActivePass = hasPass,
            nowMillis = now,
        )

        if (!evaluation.shouldIntercept) return

        lastInterceptMillis[packageName] = now
        launchInterventionScreen(packageName, evaluation)
    }

    private fun launchInterventionScreen(packageName: String, evaluation: ProtectionEvaluation) {
        val intent = Intent(context, InterventionActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            putExtra(InterventionActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(InterventionActivity.EXTRA_APP_NAME, evaluation.appName)
            putExtra(InterventionActivity.EXTRA_IS_BLOCKED, evaluation.isBlocked)
            putExtra(InterventionActivity.EXTRA_DELAY_SECONDS, evaluation.delaySeconds)
            putExtra(InterventionActivity.EXTRA_BLOCK_REASON, evaluation.reason.name)
            putExtra(InterventionActivity.EXTRA_LAUNCH_COUNT, evaluation.todayLaunchCount)
            putExtra(InterventionActivity.EXTRA_USAGE_MINUTES, evaluation.todayUsageMinutes)
            putExtra(InterventionActivity.EXTRA_DAILY_LIMIT_MINUTES, evaluation.dailyLimitMinutes)
        }
        context.startActivity(intent)
    }

    fun grantTemporaryPass(packageName: String, customDurationSeconds: Int? = null) {
        val durationSec = customDurationSeconds ?: cachedSettings.gracePeriodSeconds.coerceAtLeast(30)
        temporaryPasses[packageName] = System.currentTimeMillis() + (durationSec * 1000L)
    }

    fun recordAttempt(
        packageName: String,
        appName: String,
        outcome: AttemptOutcome,
        delayConfiguredSeconds: Int,
        waitedSeconds: Int,
        reason: BlockReason,
    ) {
        val savedSeconds = when (outcome) {
            AttemptOutcome.CANCELLED -> maxOf(180, delayConfiguredSeconds * 6)
            AttemptOutcome.BLOCKED -> 300
            AttemptOutcome.PROCEEDED_AFTER_DELAY -> 0
            AttemptOutcome.EMERGENCY_OVERRIDE -> 0
        }
        scope.launch {
            database.launchAttemptDao().insert(
                LaunchAttempt(
                    packageName = packageName,
                    appName = appName,
                    timestampMillis = System.currentTimeMillis(),
                    dateKey = PersianDateUtils.todayDateKey(),
                    outcome = outcome,
                    delayConfiguredSeconds = delayConfiguredSeconds,
                    waitedSeconds = waitedSeconds,
                    savedEstimatedSeconds = savedSeconds,
                    blockReason = reason,
                ),
            )
        }
    }

    fun navigateHome() {
        val performedByAccessibility = AppikdiaAccessibilityService.performHomeAction()
        if (!performedByAccessibility) {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(homeIntent)
        }
    }

    fun launchTargetApp(packageName: String) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        if (launchIntent != null) {
            context.startActivity(launchIntent)
        }
    }
}
