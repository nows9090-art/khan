package com.example

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.example.blocking.InterventionManager
import com.example.data.AppPreferencesDataStore
import com.example.data.DataBackupManager
import com.example.database.AppikdiaDatabase
import com.example.focus.CommitmentLockManager
import com.example.focus.FocusSessionManager
import com.example.permissions.PermissionMonitor
import com.example.repository.AppikdiaRepository
import com.example.service.HabitAnalysisWorker
import com.example.service.NotificationHelper
import com.example.usage.InstalledAppsProvider
import com.example.usage.UsageStatsTracker

class AppikdiaApplication : Application(), Configuration.Provider {

    lateinit var database: AppikdiaDatabase
        private set
    lateinit var preferences: AppPreferencesDataStore
        private set
    lateinit var permissionMonitor: PermissionMonitor
        private set
    lateinit var installedAppsProvider: InstalledAppsProvider
        private set
    lateinit var usageStatsTracker: UsageStatsTracker
        private set
    lateinit var interventionManager: InterventionManager
        private set
    lateinit var focusSessionManager: FocusSessionManager
        private set
    lateinit var commitmentLockManager: CommitmentLockManager
        private set
    lateinit var repository: AppikdiaRepository
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)

        database = AppikdiaDatabase.getInstance(this)
        preferences = AppPreferencesDataStore(this)
        permissionMonitor = PermissionMonitor(this)
        installedAppsProvider = InstalledAppsProvider(this)
        usageStatsTracker = UsageStatsTracker(this, permissionMonitor, installedAppsProvider)
        interventionManager = InterventionManager(this, database, installedAppsProvider)
        focusSessionManager = FocusSessionManager(this, database.focusSessionDao(), preferences)
        commitmentLockManager = CommitmentLockManager(database.commitmentLockDao(), preferences)
        val backupManager = DataBackupManager(database, preferences)

        repository = AppikdiaRepository(
            context = this,
            database = database,
            prefs = preferences,
            permissionMonitor = permissionMonitor,
            installedAppsProvider = installedAppsProvider,
            usageStatsTracker = usageStatsTracker,
            focusSessionManager = focusSessionManager,
            commitmentLockManager = commitmentLockManager,
            dataBackupManager = backupManager,
        )

        runCatching {
            HabitAnalysisWorker.schedule(this)
        }
    }
}
