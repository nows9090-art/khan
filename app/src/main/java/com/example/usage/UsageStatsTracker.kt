package com.example.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.database.UsageRecord
import com.example.permissions.PermissionMonitor
import com.example.utils.PersianDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class UsageStatsTracker(
    private val context: Context,
    private val permissionMonitor: PermissionMonitor,
    private val installedAppsProvider: InstalledAppsProvider,
) {
    private data class MutableAppUsageStats(
        val packageName: String,
        var totalDurationMillis: Long = 0L,
        var launchCount: Int = 0,
        var shortReopenCount: Int = 0,
        var lateNightDurationMillis: Long = 0L,
        var postUnlockLaunchCount: Int = 0,
        var rapidSwitchCount: Int = 0,
        val hourlyMillis: LongArray = LongArray(24),
        var activeStartMillis: Long = 0L,
        var lastClosedMillis: Long = 0L,
    )

    suspend fun collectUsageRecordsForRecentDays(days: Int = 7): List<UsageRecord> =
        withContext(Dispatchers.IO) {
            if (!permissionMonitor.isUsageAccessGranted()) {
                return@withContext emptyList()
            }
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return@withContext emptyList()

            val launchableMap = installedAppsProvider.getLaunchableApps()
                .associateBy { it.packageName }

            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val allRecords = mutableListOf<UsageRecord>()

            for (offset in 0 until days) {
                val date = today.minusDays(offset.toLong())
                val startMillis = PersianDateUtils.startOfDayMillis(date, zone)
                val endMillis = minOf(
                    PersianDateUtils.endOfDayMillis(date, zone),
                    System.currentTimeMillis(),
                )
                if (endMillis <= startMillis) continue

                val dateKey = date.toString()
                val dayRecords = collectForWindow(
                    usageStatsManager = usageStatsManager,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    dateKey = dateKey,
                    launchablePackages = launchableMap.keys,
                    appNames = launchableMap.mapValues { it.value.appName },
                    zone = zone,
                )
                allRecords.addAll(dayRecords)
            }

            allRecords
        }

    private fun collectForWindow(
        usageStatsManager: UsageStatsManager,
        startMillis: Long,
        endMillis: Long,
        dateKey: String,
        launchablePackages: Set<String>,
        appNames: Map<String, String>,
        zone: ZoneId,
    ): List<UsageRecord> {
        val statsMap = HashMap<String, MutableAppUsageStats>()
        val events = usageStatsManager.queryEvents(startMillis, endMillis)
        val event = UsageEvents.Event()

        var lastUnlockMillis = 0L
        var lastClosedPackage: String? = null
        var lastClosedGlobalMillis = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val ts = event.timeStamp

            if (event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) {
                lastUnlockMillis = ts
                continue
            }

            if (pkg !in launchablePackages) continue
            val stat = statsMap.getOrPut(pkg) { MutableAppUsageStats(pkg) }

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    stat.launchCount += 1
                    stat.activeStartMillis = ts

                    // Short reopen within 5 minutes of closing the same app
                    if (stat.lastClosedMillis > 0L && (ts - stat.lastClosedMillis) in 1L..300_000L) {
                        stat.shortReopenCount += 1
                    }

                    // Post-unlock launch within 60 seconds
                    if (lastUnlockMillis > 0L && (ts - lastUnlockMillis) in 0L..60_000L) {
                        stat.postUnlockLaunchCount += 1
                    }

                    // Rapid switching between different distracting/launchable apps within 25 seconds
                    if (lastClosedPackage != null && lastClosedPackage != pkg &&
                        (ts - lastClosedGlobalMillis) in 1L..25_000L
                    ) {
                        stat.rapidSwitchCount += 1
                    }
                }

                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    if (stat.activeStartMillis in startMillis..ts) {
                        val sessionDelta = (ts - stat.activeStartMillis).coerceAtMost(4 * 3_600_000L)
                        if (sessionDelta > 0L) {
                            stat.totalDurationMillis += sessionDelta
                            val hour = Instant.ofEpochMilli(stat.activeStartMillis).atZone(zone).hour
                            stat.hourlyMillis[hour] += sessionDelta
                            if (hour >= 22 || hour < 4) {
                                stat.lateNightDurationMillis += sessionDelta
                            }
                        }
                        stat.activeStartMillis = 0L
                    }
                    stat.lastClosedMillis = ts
                    lastClosedPackage = pkg
                    lastClosedGlobalMillis = ts
                }
            }
        }

        // Cross-check with queryUsageStats for total foreground time accuracy
        val aggregated = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startMillis,
            endMillis,
        )
        for (item in aggregated) {
            val pkg = item.packageName ?: continue
            if (pkg !in launchablePackages) continue
            val stat = statsMap[pkg]
            if (stat != null && stat.totalDurationMillis == 0L && item.totalTimeInForeground > 0L) {
                stat.totalDurationMillis = item.totalTimeInForeground
            }
        }

        return statsMap.values
            .filter { it.totalDurationMillis > 0L || it.launchCount > 0 }
            .map { stat ->
                val avgSession = if (stat.launchCount > 0) {
                    stat.totalDurationMillis / stat.launchCount
                } else {
                    0L
                }
                val hourlyMinutesCsv = stat.hourlyMillis.joinToString(",") { (it / 60_000L).toString() }
                UsageRecord(
                    packageName = stat.packageName,
                    dateKey = dateKey,
                    appName = appNames[stat.packageName] ?: stat.packageName,
                    totalDurationMillis = stat.totalDurationMillis,
                    launchCount = stat.launchCount,
                    avgSessionMillis = avgSession,
                    shortReopenCount = stat.shortReopenCount,
                    lateNightDurationMillis = stat.lateNightDurationMillis,
                    postUnlockLaunchCount = stat.postUnlockLaunchCount,
                    rapidSwitchCount = stat.rapidSwitchCount,
                    hourlyUsageMinutesCsv = hourlyMinutesCsv,
                    lastUpdatedMillis = System.currentTimeMillis(),
                )
            }
    }

    fun getCurrentForegroundPackageFromUsageStats(): String? {
        if (!permissionMonitor.isUsageAccessGranted()) return null
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(now - 60_000L, now)
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED && event.timeStamp >= latestTs) {
                latestTs = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }
}
