package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppikdiaApplication
import com.example.database.BehavioralInsight
import com.example.database.CommitmentLock
import com.example.database.DailyMission
import com.example.database.FocusSession
import com.example.database.LaunchAttempt
import com.example.database.ProtectedApplication
import com.example.database.ProtectionRule
import com.example.database.UsageRecord
import com.example.database.UserSettings
import com.example.domain.AppFilter
import com.example.domain.AppWithProtection
import com.example.domain.BehavioralMetricsSnapshot
import com.example.domain.FocusScoreSummary
import com.example.domain.ProtectionMode
import com.example.permissions.PermissionStatusSnapshot
import com.example.utils.PersianDateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppikdiaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AppikdiaApplication
    val repository = app.repository
    val permissionMonitor = app.permissionMonitor

    val permissionStatus: StateFlow<PermissionStatusSnapshot> = permissionMonitor.status

    val onboardingCompleted: StateFlow<Boolean?> = repository.onboardingCompletedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(AppFilter.ALL)
    val selectedFilter: StateFlow<AppFilter> = _selectedFilter.asStateFlow()

    val allApps: StateFlow<List<AppWithProtection>> = repository.appsWithProtectionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredApps: StateFlow<List<AppWithProtection>> = combine(
        allApps,
        _searchQuery,
        _selectedFilter,
    ) { apps, query, filter ->
        apps.filter { appItem ->
            val matchesQuery = query.isBlank() ||
                appItem.appName.contains(query, ignoreCase = true) ||
                appItem.packageName.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.PROTECTED -> appItem.isProtected
                AppFilter.SOCIAL_DISTRACTING -> appItem.isSuggestedSocial
                AppFilter.BLOCKED -> appItem.protectionMode == ProtectionMode.FULL_BLOCK ||
                    appItem.protectionMode == ProtectionMode.SCHEDULED_BLOCK
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val usageRecords: StateFlow<List<UsageRecord>> = repository.recentUsageRecordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val launchAttempts: StateFlow<List<LaunchAttempt>> = repository.recentLaunchAttemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSession>> = repository.focusSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCommitmentLock: StateFlow<CommitmentLock?> = repository.activeCommitmentFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val insights: StateFlow<List<BehavioralInsight>> = repository.insightsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayMissions: StateFlow<List<DailyMission>> = repository.todayMissionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val protectedAppsList: StateFlow<List<ProtectedApplication>> = repository.observeProtectedApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val rulesList: StateFlow<List<ProtectionRule>> = repository.observeRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySnapshot: StateFlow<BehavioralMetricsSnapshot> = combine(
        usageRecords,
        launchAttempts,
        focusSessions,
        protectedAppsList,
    ) { usage, attempts, sessions, protectedApps ->
        repository.computeTodaySnapshot(
            usageRecords = usage,
            launchAttempts = attempts,
            focusSessions = sessions,
            protectedApps = protectedApps.filter { it.isProtected }.map { it.packageName }.toSet(),
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BehavioralMetricsSnapshot(
            dateKey = PersianDateUtils.todayDateKey(),
            totalUsageMillis = 0L,
            totalLaunches = 0,
            blockedAttempts = 0,
            cancelledAttempts = 0,
            delayedProceeds = 0,
            estimatedSavedMinutes = 0,
            mostDistractingPackage = null,
            mostDistractingAppName = null,
            mostDistractingMinutes = 0,
            peakUsageHour = 21,
            lateNightMinutes = 0,
            shortReopenBursts = 0,
            rapidAppSwitches = 0,
            postUnlockSocialLaunches = 0,
            focusCompletionRatePercent = 0,
        ),
    )

    val focusScoreSummary: StateFlow<FocusScoreSummary> = combine(
        usageRecords,
        launchAttempts,
        focusSessions,
        rulesList,
        protectedAppsList,
    ) { usage, attempts, sessions, rules, protectedApps ->
        repository.computeFocusScore(
            usageRecords = usage,
            launchAttempts = attempts,
            focusSessions = sessions,
            rules = rules,
            protectedApps = protectedApps,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FocusScoreSummary(
            todayScore = 50,
            yesterdayScore = 50,
            weeklyAverage = 50,
            deltaFromYesterday = 0,
            launchControlScore = 12,
            limitComplianceScore = 13,
            focusCompletionScore = 12,
            usageReductionScore = 13,
            weeklyHistory = emptyList(),
        ),
    )

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    val activeFocusSession: StateFlow<FocusSession?> = combine(
        focusSessions,
        nowMillis,
    ) { sessions, now ->
        sessions.firstOrNull { !it.completed && !it.interrupted && now < it.endTimeMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDefaultsIfNeeded()
            repository.refreshInstalledApps()
            repository.syncUsageAndAnalyzeHabits()
        }
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                repository.focusSessionManager.completeIfExpired()
                repository.commitmentLockManager.getActiveLock()
                delay(1000L)
            }
        }
    }

    fun onResumeRefresh() {
        permissionMonitor.refresh()
        viewModelScope.launch {
            _isRefreshing.value = true
            runCatching {
                repository.refreshInstalledApps()
                repository.syncUsageAndAnalyzeHabits()
            }
            _isRefreshing.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: AppFilter) {
        _selectedFilter.value = filter
    }

    fun completeOnboarding(autoProtectSocial: Boolean) {
        viewModelScope.launch {
            if (autoProtectSocial) {
                repository.quickProtectRecommendedSocialApps()
            }
            repository.completeOnboarding()
            repository.syncUsageAndAnalyzeHabits()
        }
    }

    fun saveAppProtectionRule(appItem: AppWithProtection, rule: ProtectionRule) {
        viewModelScope.launch {
            repository.saveAppProtectionRule(
                packageName = appItem.packageName,
                appName = appItem.appName,
                isSuggestedSocial = appItem.isSuggestedSocial,
                rule = rule,
            )
            repository.syncUsageAndAnalyzeHabits()
        }
    }

    fun startFocusSession(title: String, durationMinutes: Int, selectedPackages: List<String>) {
        viewModelScope.launch {
            val packages = if (selectedPackages.isNotEmpty()) {
                selectedPackages
            } else {
                allApps.value.filter { it.isProtected || it.isSuggestedSocial }.map { it.packageName }
            }
            repository.focusSessionManager.startSession(title, durationMinutes, packages)
            repository.syncUsageAndAnalyzeHabits()
        }
    }

    fun emergencyExitFocusSession(session: FocusSession) {
        viewModelScope.launch {
            repository.focusSessionManager.emergencyExitSession(session)
            repository.syncUsageAndAnalyzeHabits()
        }
    }

    fun activateCommitmentLock(title: String, durationMinutes: Int) {
        viewModelScope.launch {
            repository.commitmentLockManager.activateLock(title, durationMinutes)
        }
    }

    fun unlockCommitmentEarly(lock: CommitmentLock) {
        viewModelScope.launch {
            repository.commitmentLockManager.breakLockAfterCoolingOff(lock)
        }
    }

    fun applyInsight(insight: BehavioralInsight) {
        viewModelScope.launch {
            repository.applyInsightAction(insight)
            repository.syncUsageAndAnalyzeHabits()
        }
    }

    fun dismissInsight(insight: BehavioralInsight) {
        viewModelScope.launch {
            repository.dismissInsight(insight.id)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    suspend fun exportJsonBackup(): String = repository.dataBackupManager.exportLocalDataAsJson()

    fun deleteAllData() {
        viewModelScope.launch {
            repository.dataBackupManager.deleteAllUserData()
            repository.initializeDefaultsIfNeeded()
            repository.refreshInstalledApps()
        }
    }
}
