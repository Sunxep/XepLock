package com.antigem.applock

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.ConcurrentHashMap

class AppLockService : AccessibilityService() {

    companion object {
        // Packages the user has unlocked in this session (re-locked when they leave).
        private val unlockedSession = ConcurrentHashMap.newKeySet<String>()
        @Volatile private var lastForeground: String? = null

        fun markUnlocked(packageName: String) {
            unlockedSession.add(packageName)
        }

        fun clearUnlocked(packageName: String) {
            unlockedSession.remove(packageName)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val className = event.className?.toString() ?: ""

        // Ignore our own package/UI and system UI.
        if (pkg == packageName) return
        if (pkg == "com.android.systemui") return
        if (pkg == "android") return

        val previous = lastForeground
        if (pkg == previous) return
        lastForeground = pkg

        // Re-lock any previously unlocked app that the user just left.
        if (previous != null && previous != pkg) {
            unlockedSession.remove(previous)
        }

        if (!Prefs.isPinSet(this)) return
        if (!Prefs.isLocked(this, pkg)) return
        if (unlockedSession.contains(pkg)) return

        val intent = Intent(this, LockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            putExtra(LockActivity.EXTRA_LOCKED_PKG, pkg)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        // No-op
    }
}
