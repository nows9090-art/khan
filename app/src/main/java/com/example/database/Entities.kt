package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.AttemptOutcome
import com.example.domain.BlockReason
import com.example.domain.InsightActionType
import com.example.domain.InsightSeverity
import com.example.domain.MissionType
import com.example.domain.ProtectionMode

@Entity(tableName = "protected_applications")
data class ProtectedApplication(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isProtected: Boolean = true,
    val isSuggestedSocial: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "protection_rules")
data class ProtectionRule(
    @PrimaryKey val packageName: String,
    val protectionMode: ProtectionMode = ProtectionMode.SMART_DELAY,
    val delaySeconds: Int = 15,
    val isPermanentBlock: Boolean = false,
    val scheduleEnabled: Boolean = false,
    // Bitmask: bit 0 = Saturday .. bit 6 = Friday (all 7 days = 0b1111111 = 127)
    val scheduleDaysMask: Int = 127,
    val scheduleStartMinute: Int = 9 * 60,
    val scheduleEndMinute: Int = 17 * 60,
    val dailyLimitMinutes: Int = 0, // 0 means unlimited
    val blockDuringFocus: Boolean = true,
    val blockDuringSleep: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "usage_records",
    primaryKeys = ["packageName", "dateKey"],
)
data class UsageRecord(
    val packageName: String,
    val dateKey: String,
    val appName: String,
    val totalDurationMillis: Long = 0L,
    val launchCount: Int = 0,
    val avgSessionMillis: Long = 0L,
    val shortReopenCount: Int = 0,
    val lateNightDurationMillis: Long = 0L,
    val postUnlockLaunchCount: Int = 0,
    val rapidSwitchCount: Int = 0,
    val hourlyUsageMinutesCsv: String = "",
    val lastUpdatedMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "launch_attempts")
data class LaunchAttempt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val appName: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val dateKey: String,
    val outcome: AttemptOutcome,
    val delayConfiguredSeconds: Int = 0,
    val waitedSeconds: Int = 0,
    val savedEstimatedSeconds: Int = 0,
    val blockReason: BlockReason = BlockReason.NONE,
)

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val targetDurationMinutes: Int,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val completed: Boolean = false,
    val interrupted: Boolean = false,
    val interruptionCount: Int = 0,
    val actualFocusedMinutes: Int = 0,
    val blockedPackagesCsv: String = "",
    val dateKey: String,
)

@Entity(tableName = "commitment_locks")
data class CommitmentLock(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val isActive: Boolean = true,
    val coolingOffSeconds: Int = 20,
    val brokenEarly: Boolean = false,
)

@Entity(tableName = "daily_missions")
data class DailyMission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val missionType: MissionType,
    val title: String,
    val description: String,
    val targetValue: Int,
    val currentValue: Int = 0,
    val isCompleted: Boolean = false,
    val targetPackageName: String? = null,
)

@Entity(tableName = "behavioral_insights")
data class BehavioralInsight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val title: String,
    val message: String,
    val evidenceSummary: String,
    val category: String,
    val severity: InsightSeverity = InsightSeverity.INFO,
    val actionType: InsightActionType = InsightActionType.NONE,
    val actionPackageName: String? = null,
    val actionParamSeconds: Int = 0,
    val isDismissed: Boolean = false,
    val isApplied: Boolean = false,
)

@Entity(tableName = "user_settings")
data class UserSettings(
    @PrimaryKey val id: Int = 1,
    val onboardingCompleted: Boolean = false,
    val globalProtectionEnabled: Boolean = true,
    val sleepModeEnabled: Boolean = true,
    val sleepStartMinute: Int = 23 * 60,
    val sleepEndMinute: Int = 7 * 60,
    val defaultDelaySeconds: Int = 15,
    val gracePeriodSeconds: Int = 180,
    val notifyDailyLimit: Boolean = true,
    val notifyCoachInsights: Boolean = true,
    val defaultFocusMinutes: Int = 25,
)
