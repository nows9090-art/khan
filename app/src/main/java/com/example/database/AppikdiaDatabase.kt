package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProtectedApplication::class,
        ProtectionRule::class,
        UsageRecord::class,
        LaunchAttempt::class,
        FocusSession::class,
        CommitmentLock::class,
        DailyMission::class,
        BehavioralInsight::class,
        UserSettings::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(AppikdiaTypeConverters::class)
abstract class AppikdiaDatabase : RoomDatabase() {
    abstract fun protectedApplicationDao(): ProtectedApplicationDao
    abstract fun protectionRuleDao(): ProtectionRuleDao
    abstract fun usageRecordDao(): UsageRecordDao
    abstract fun launchAttemptDao(): LaunchAttemptDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun commitmentLockDao(): CommitmentLockDao
    abstract fun dailyMissionDao(): DailyMissionDao
    abstract fun behavioralInsightDao(): BehavioralInsightDao
    abstract fun userSettingsDao(): UserSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppikdiaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for future schema upgrades while preserving user habit data.
            }
        }

        fun getInstance(context: Context): AppikdiaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppikdiaDatabase::class.java,
                    "appikdia_database.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
