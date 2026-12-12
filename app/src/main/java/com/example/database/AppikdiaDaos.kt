package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProtectedApplicationDao {
    @Query("SELECT * FROM protected_applications ORDER BY appName ASC")
    fun observeAll(): Flow<List<ProtectedApplication>>

    @Query("SELECT * FROM protected_applications WHERE isProtected = 1")
    suspend fun getProtectedList(): List<ProtectedApplication>

    @Query("SELECT * FROM protected_applications WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): ProtectedApplication?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: ProtectedApplication)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<ProtectedApplication>)

    @Query("DELETE FROM protected_applications WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM protected_applications")
    suspend fun clearAll()
}

@Dao
interface ProtectionRuleDao {
    @Query("SELECT * FROM protection_rules")
    fun observeAll(): Flow<List<ProtectionRule>>

    @Query("SELECT * FROM protection_rules")
    suspend fun getAll(): List<ProtectionRule>

    @Query("SELECT * FROM protection_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): ProtectionRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: ProtectionRule)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<ProtectionRule>)

    @Query("DELETE FROM protection_rules WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM protection_rules")
    suspend fun clearAll()
}

@Dao
interface UsageRecordDao {
    @Query("SELECT * FROM usage_records WHERE dateKey = :dateKey ORDER BY totalDurationMillis DESC")
    fun observeForDate(dateKey: String): Flow<List<UsageRecord>>

    @Query("SELECT * FROM usage_records WHERE dateKey = :dateKey ORDER BY totalDurationMillis DESC")
    suspend fun getForDate(dateKey: String): List<UsageRecord>

    @Query("SELECT * FROM usage_records WHERE dateKey >= :fromDateKey ORDER BY dateKey DESC, totalDurationMillis DESC")
    fun observeFromDate(fromDateKey: String): Flow<List<UsageRecord>>

    @Query("SELECT * FROM usage_records WHERE dateKey >= :fromDateKey ORDER BY dateKey ASC")
    suspend fun getFromDate(fromDateKey: String): List<UsageRecord>

    @Query("SELECT * FROM usage_records WHERE packageName = :packageName AND dateKey = :dateKey LIMIT 1")
    suspend fun getForAppAndDate(packageName: String, dateKey: String): UsageRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<UsageRecord>)

    @Query("SELECT * FROM usage_records ORDER BY dateKey DESC")
    suspend fun getAll(): List<UsageRecord>

    @Query("DELETE FROM usage_records")
    suspend fun clearAll()
}

@Dao
interface LaunchAttemptDao {
    @Query("SELECT * FROM launch_attempts WHERE dateKey = :dateKey ORDER BY timestampMillis DESC")
    fun observeForDate(dateKey: String): Flow<List<LaunchAttempt>>

    @Query("SELECT * FROM launch_attempts WHERE dateKey >= :fromDateKey ORDER BY timestampMillis DESC")
    fun observeFromDate(fromDateKey: String): Flow<List<LaunchAttempt>>

    @Query("SELECT * FROM launch_attempts WHERE dateKey = :dateKey ORDER BY timestampMillis DESC")
    suspend fun getForDate(dateKey: String): List<LaunchAttempt>

    @Query("SELECT * FROM launch_attempts WHERE dateKey >= :fromDateKey ORDER BY timestampMillis DESC")
    suspend fun getFromDate(fromDateKey: String): List<LaunchAttempt>

    @Query("SELECT COUNT(*) FROM launch_attempts WHERE packageName = :packageName AND dateKey = :dateKey")
    suspend fun countForAppAndDate(packageName: String, dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attempt: LaunchAttempt): Long

    @Query("SELECT * FROM launch_attempts ORDER BY timestampMillis DESC")
    suspend fun getAll(): List<LaunchAttempt>

    @Query("DELETE FROM launch_attempts")
    suspend fun clearAll()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startTimeMillis DESC")
    fun observeAll(): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions WHERE completed = 0 AND interrupted = 0 AND endTimeMillis > :nowMillis ORDER BY startTimeMillis DESC LIMIT 1")
    fun observeActive(nowMillis: Long): Flow<FocusSession?>

    @Query("SELECT * FROM focus_sessions WHERE completed = 0 AND interrupted = 0 ORDER BY startTimeMillis DESC LIMIT 1")
    suspend fun getLatestUnfinished(): FocusSession?

    @Query("SELECT * FROM focus_sessions WHERE dateKey >= :fromDateKey ORDER BY startTimeMillis DESC")
    suspend fun getFromDate(fromDateKey: String): List<FocusSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSession): Long

    @Update
    suspend fun update(session: FocusSession)

    @Query("SELECT * FROM focus_sessions ORDER BY startTimeMillis DESC")
    suspend fun getAll(): List<FocusSession>

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface CommitmentLockDao {
    @Query("SELECT * FROM commitment_locks WHERE isActive = 1 AND brokenEarly = 0 ORDER BY endTimeMillis DESC LIMIT 1")
    fun observeActive(): Flow<CommitmentLock?>

    @Query("SELECT * FROM commitment_locks WHERE isActive = 1 AND brokenEarly = 0 ORDER BY endTimeMillis DESC LIMIT 1")
    suspend fun getActive(): CommitmentLock?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lock: CommitmentLock): Long

    @Update
    suspend fun update(lock: CommitmentLock)

    @Query("DELETE FROM commitment_locks")
    suspend fun clearAll()
}

@Dao
interface DailyMissionDao {
    @Query("SELECT * FROM daily_missions WHERE dateKey = :dateKey ORDER BY id ASC")
    fun observeForDate(dateKey: String): Flow<List<DailyMission>>

    @Query("SELECT * FROM daily_missions WHERE dateKey = :dateKey ORDER BY id ASC")
    suspend fun getForDate(dateKey: String): List<DailyMission>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(missions: List<DailyMission>)

    @Update
    suspend fun updateAll(missions: List<DailyMission>)

    @Query("DELETE FROM daily_missions")
    suspend fun clearAll()
}

@Dao
interface BehavioralInsightDao {
    @Query("SELECT * FROM behavioral_insights WHERE isDismissed = 0 ORDER BY createdAtMillis DESC")
    fun observeActive(): Flow<List<BehavioralInsight>>

    @Query("SELECT * FROM behavioral_insights WHERE dateKey = :dateKey")
    suspend fun getForDate(dateKey: String): List<BehavioralInsight>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(insights: List<BehavioralInsight>)

    @Query("UPDATE behavioral_insights SET isDismissed = 1 WHERE id = :id")
    suspend fun dismiss(id: Long)

    @Query("UPDATE behavioral_insights SET isApplied = 1 WHERE id = :id")
    suspend fun markApplied(id: Long)

    @Query("DELETE FROM behavioral_insights WHERE dateKey = :dateKey AND isApplied = 0")
    suspend fun clearUnappliedForDate(dateKey: String)

    @Query("DELETE FROM behavioral_insights")
    suspend fun clearAll()
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    fun observe(): Flow<UserSettings?>

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    suspend fun get(): UserSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: UserSettings)

    @Query("DELETE FROM user_settings")
    suspend fun clearAll()
}
