package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.example.AppikdiaApplication

class AppikdiaAccessibilityService : AccessibilityService() {

    private var ignoredImePackages: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        isConnected = true
        refreshImePackages()
        runCatching {
            (applicationContext as? AppikdiaApplication)?.permissionMonitor?.refresh()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg.isBlank()) return
        if (pkg == packageName) return
        if (pkg == "com.android.systemui") return
        if (pkg in ignoredImePackages) return

        val app = applicationContext as? AppikdiaApplication ?: return
        app.interventionManager.onForegroundPackageChanged(pkg)
    }

    override fun onInterrupt() {
        // No-op: never interfere with system input or accessibility feedback
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        isConnected = false
        runCatching {
            (applicationContext as? AppikdiaApplication)?.permissionMonitor?.refresh()
        }
        super.onDestroy()
    }

    private fun refreshImePackages() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        ignoredImePackages = imm.enabledInputMethodList.mapNotNull { it.packageName }.toSet()
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set

        @Volatile
        private var instance: AppikdiaAccessibilityService? = null

        fun performHomeAction(): Boolean {
            return instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false
        }
    }
}
