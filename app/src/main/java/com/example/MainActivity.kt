package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.navigation.AppikdiaRoute
import com.example.ui.AppikdiaViewModel
import com.example.ui.screens.AppsManagerScreen
import com.example.ui.screens.CoachAndMissionsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusAndCommitmentScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsCenterScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.theme.AppikdiaTheme
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletBright
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppikdiaTheme {
                AppikdiaRootApp()
            }
        }
    }
}

private data class BottomNavTab(
    val route: AppikdiaRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
private fun AppikdiaRootApp(
    viewModel: AppikdiaViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val todaySnapshot by viewModel.todaySnapshot.collectAsStateWithLifecycle()
    val focusScore by viewModel.focusScoreSummary.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val missions by viewModel.todayMissions.collectAsStateWithLifecycle()
    val activeFocus by viewModel.activeFocusSession.collectAsStateWithLifecycle()
    val focusHistory by viewModel.focusSessions.collectAsStateWithLifecycle()
    val activeLock by viewModel.activeCommitmentLock.collectAsStateWithLifecycle()
    val usageRecords by viewModel.usageRecords.collectAsStateWithLifecycle()
    val launchAttempts by viewModel.launchAttempts.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResumeRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.permissionMonitor.refresh()
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportJsonBackup()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    Toast.makeText(context, "فایل پشتیبان با موفقیت ذخیره شد.", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "خطا در ذخیره‌سازی فایل پشتیبان.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (onboardingCompleted == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepBlack),
        )
        return
    }

    val navController = rememberNavController()
    val startDestination: AppikdiaRoute = if (onboardingCompleted == true) {
        AppikdiaRoute.Dashboard
    } else {
        AppikdiaRoute.Onboarding
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val tabs = listOf(
        BottomNavTab(AppikdiaRoute.Dashboard, "داشبورد", Icons.Rounded.Home, Icons.Outlined.Home),
        BottomNavTab(AppikdiaRoute.AppsManager, "برنامه‌ها", Icons.Rounded.Apps, Icons.Outlined.Apps),
        BottomNavTab(AppikdiaRoute.FocusAndLock, "تمرکز", Icons.Rounded.CenterFocusStrong, Icons.Outlined.CenterFocusStrong),
        BottomNavTab(AppikdiaRoute.CoachAndMissions, "مربی", Icons.Rounded.Psychology, Icons.Outlined.Psychology),
        BottomNavTab(AppikdiaRoute.Reports, "گزارش‌ها", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    )

    val showChrome = currentDestination != null &&
        !currentDestination.hasRoute<AppikdiaRoute.Onboarding>() &&
        !currentDestination.hasRoute<AppikdiaRoute.PermissionsCenter>() &&
        !currentDestination.hasRoute<AppikdiaRoute.SettingsPrivacy>()

    val launchSafeIntent: (Intent) -> Unit = { intent ->
        runCatching { context.startActivity(intent) }
            .onFailure {
                Toast.makeText(context, "امکان بازکردن این بخش تنظیمات روی دستگاه وجود ندارد.", Toast.LENGTH_SHORT).show()
            }
    }

    val requestNotificationsOrOpenSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            launchSafeIntent(viewModel.permissionMonitor.createNotificationSettingsIntent())
        }
    }

    val navigateToTab: (AppikdiaRoute) -> Unit = { target ->
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = showChrome && maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = DeepBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = DarkNavy,
                        tonalElevation = 0.dp,
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VioletBright,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = NavySurfaceElevated,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = DarkNavy,
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(text = tab.label, style = MaterialTheme.typography.labelSmall)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VioletBright,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = NavySurfaceElevated,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.weight(1f),
                ) {
                    composable<AppikdiaRoute.Onboarding> {
                        OnboardingScreen(
                            permissionStatus = permissionStatus,
                            onOpenUsageAccess = { launchSafeIntent(viewModel.permissionMonitor.createUsageAccessIntent()) },
                            onOpenAccessibility = { launchSafeIntent(viewModel.permissionMonitor.createAccessibilitySettingsIntent()) },
                            onComplete = { autoProtect ->
                                viewModel.completeOnboarding(autoProtect)
                                navController.navigate(AppikdiaRoute.Dashboard) {
                                    popUpTo<AppikdiaRoute.Onboarding> { inclusive = true }
                                }
                            },
                        )
                    }

                    composable<AppikdiaRoute.Dashboard> {
                        DashboardScreen(
                            permissionStatus = permissionStatus,
                            settings = settings,
                            snapshot = todaySnapshot,
                            focusScore = focusScore,
                            topInsight = insights.firstOrNull(),
                            activeFocus = activeFocus,
                            activeLock = activeLock,
                            nowMillis = nowMillis,
                            onRefresh = { viewModel.onResumeRefresh() },
                            onNavigatePermissions = { navController.navigate(AppikdiaRoute.PermissionsCenter) },
                            onNavigateSettings = { navController.navigate(AppikdiaRoute.SettingsPrivacy) },
                            onNavigateApps = { navigateToTab(AppikdiaRoute.AppsManager) },
                            onNavigateFocus = { navigateToTab(AppikdiaRoute.FocusAndLock) },
                            onNavigateCoach = { navigateToTab(AppikdiaRoute.CoachAndMissions) },
                            onApplyInsight = { viewModel.applyInsight(it) },
                        )
                    }

                    composable<AppikdiaRoute.AppsManager> {
                        AppsManagerScreen(
                            apps = filteredApps,
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter,
                            activeCommitmentLock = activeLock,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSelectFilter = viewModel::selectFilter,
                            onSaveRule = viewModel::saveAppProtectionRule,
                        )
                    }

                    composable<AppikdiaRoute.FocusAndLock> {
                        FocusAndCommitmentScreen(
                            apps = allApps,
                            activeFocusSession = activeFocus,
                            focusHistory = focusHistory,
                            activeCommitmentLock = activeLock,
                            nowMillis = nowMillis,
                            onStartFocus = viewModel::startFocusSession,
                            onEmergencyExitFocus = viewModel::emergencyExitFocusSession,
                            onActivateCommitment = viewModel::activateCommitmentLock,
                            onUnlockCommitmentEarly = viewModel::unlockCommitmentEarly,
                        )
                    }

                    composable<AppikdiaRoute.CoachAndMissions> {
                        CoachAndMissionsScreen(
                            insights = insights,
                            missions = missions,
                            focusScore = focusScore,
                            onApplyInsight = viewModel::applyInsight,
                            onDismissInsight = viewModel::dismissInsight,
                            onNavigateReports = { navigateToTab(AppikdiaRoute.Reports) },
                        )
                    }

                    composable<AppikdiaRoute.Reports> {
                        ReportsScreen(
                            usageRecords = usageRecords,
                            launchAttempts = launchAttempts,
                            focusSessions = focusHistory,
                            focusScore = focusScore,
                            hourlyProfileProvider = { viewModel.repository.computeHourlyProfile(it) },
                        )
                    }

                    composable<AppikdiaRoute.PermissionsCenter> {
                        PermissionsCenterScreen(
                            status = permissionStatus,
                            onOpenUsageAccess = { launchSafeIntent(viewModel.permissionMonitor.createUsageAccessIntent()) },
                            onOpenAccessibility = { launchSafeIntent(viewModel.permissionMonitor.createAccessibilitySettingsIntent()) },
                            onRequestNotifications = requestNotificationsOrOpenSettings,
                            onOpenBatterySettings = { launchSafeIntent(viewModel.permissionMonitor.createBatteryOptimizationSettingsIntent()) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<AppikdiaRoute.SettingsPrivacy> {
                        SettingsPrivacyScreen(
                            settings = settings,
                            activeCommitmentLock = activeLock,
                            onUpdateSettings = viewModel::updateSettings,
                            onExportData = { createBackupLauncher.launch("appikdia_backup.json") },
                            onDeleteAllData = {
                                viewModel.deleteAllData()
                                Toast.makeText(context, "تمام داده‌های محلی پاک شد.", Toast.LENGTH_SHORT).show()
                            },
                            onOpenPermissions = { navController.navigate(AppikdiaRoute.PermissionsCenter) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
