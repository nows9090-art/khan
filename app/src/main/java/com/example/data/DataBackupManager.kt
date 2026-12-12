package com.example.data

import com.example.database.AppikdiaDatabase
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AppikdiaBackupPayload(
    val exportedAtMillis: Long,
    val appVersion: String,
    val protectedAppsCount: Int,
    val rules: List<BackupRuleDto>,
    val usageRecordsCount: Int,
    val launchAttemptsCount: Int,
    val focusSessionsCount: Int,
    val usageSummary: List<BackupUsageDto>,
)

@Serializable
data class BackupRuleDto(
    val packageName: String,
    val protectionMode: String,
    val delaySeconds: Int,
    val dailyLimitMinutes: Int,
    val blockDuringFocus: Boolean,
    val blockDuringSleep: Boolean,
)

@Serializable
data class BackupUsageDto(
    val dateKey: String,
    val packageName: String,
    val appName: String,
    val totalMinutes: Long,
    val launchCount: Int,
)

class DataBackupManager(
    private val database: AppikdiaDatabase,
    private val prefs: AppPreferencesDataStore,
) {
    private val json = Json { prettyPrint = true }

    suspend fun exportLocalDataAsJson(): String {
        val protectedApps = database.protectedApplicationDao().getProtectedList()
        val rules = database.protectionRuleDao().getAll()
        val usageRecords = database.usageRecordDao().getAll()
        val launchAttempts = database.launchAttemptDao().getAll()
        val focusSessions = database.focusSessionDao().getAll()

        val payload = AppikdiaBackupPayload(
            exportedAtMillis = System.currentTimeMillis(),
            appVersion = "1.0",
            protectedAppsCount = protectedApps.size,
            rules = rules.map {
                BackupRuleDto(
                    packageName = it.packageName,
                    protectionMode = it.protectionMode.name,
                    delaySeconds = it.delaySeconds,
                    dailyLimitMinutes = it.dailyLimitMinutes,
                    blockDuringFocus = it.blockDuringFocus,
                    blockDuringSleep = it.blockDuringSleep,
                )
            },
            usageRecordsCount = usageRecords.size,
            launchAttemptsCount = launchAttempts.size,
            focusSessionsCount = focusSessions.size,
            usageSummary = usageRecords.take(200).map {
                BackupUsageDto(
                    dateKey = it.dateKey,
                    packageName = it.packageName,
                    appName = it.appName,
                    totalMinutes = it.totalDurationMillis / 60_000L,
                    launchCount = it.launchCount,
                )
            },
        )
        return json.encodeToString(payload)
    }

    suspend fun deleteAllUserData() {
        database.protectedApplicationDao().clearAll()
        database.protectionRuleDao().clearAll()
        database.usageRecordDao().clearAll()
        database.launchAttemptDao().clearAll()
        database.focusSessionDao().clearAll()
        database.commitmentLockDao().clearAll()
        database.dailyMissionDao().clearAll()
        database.behavioralInsightDao().clearAll()
        database.userSettingsDao().clearAll()
        prefs.clearAll()
    }
}
