package com.example.usage

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.example.domain.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsProvider(private val context: Context) {

    // Critical OS packages that must never be restricted to guarantee emergency, settings, and uninstall access
    private val protectedSystemPackages = setOf(
        "com.android.settings",
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.server.telecom",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.systemui",
        "com.android.emergency",
    )

    suspend fun getLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)

        val seenPackages = HashSet<String>()
        val results = mutableListOf<InstalledAppInfo>()

        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == context.packageName) continue
            if (pkg in protectedSystemPackages) continue
            if (!seenPackages.add(pkg)) continue

            val appInfo = activityInfo.applicationInfo
            val label = resolveInfo.loadLabel(pm)?.toString()?.trim()
                ?.takeIf { it.isNotEmpty() } ?: pkg
            val icon = runCatching { resolveInfo.loadIcon(pm) }.getOrNull()

            val isSuggestedSocial = isLikelyDistractingOrSocial(appInfo, pkg, label)

            results.add(
                InstalledAppInfo(
                    packageName = pkg,
                    appName = label,
                    icon = icon,
                    isSuggestedSocial = isSuggestedSocial,
                ),
            )
        }

        results.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isSuggestedSocial }
                .thenBy { it.appName.lowercase() },
        )
    }

    fun getAppName(packageName: String): String {
        val pm = context.packageManager
        return runCatching {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
    }

    private fun isLikelyDistractingOrSocial(
        appInfo: ApplicationInfo,
        packageName: String,
        label: String,
    ): Boolean {
        if (appInfo.category == ApplicationInfo.CATEGORY_SOCIAL ||
            appInfo.category == ApplicationInfo.CATEGORY_VIDEO ||
            appInfo.category == ApplicationInfo.CATEGORY_GAME
        ) {
            return true
        }
        val hay = "${packageName.lowercase()} ${label.lowercase()}"
        val hints = listOf(
            "instagram", "telegram", "whatsapp", "tiktok", "musically",
            "youtube", "facebook", "twitter", "x.com", "snapchat",
            "reddit", "threads", "twitch", "rubika", "eitaa", "bale",
            "soroush", "shad", "aparat", "اینستاگرام", "تلگرام", "واتساپ",
            "یوتیوب", "تیک‌تاک", "تیک تاک", "روبیکا", "ایتا", "بله", "آپارات",
        )
        return hints.any { hay.contains(it) }
    }
}
