package com.antigem.applock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Placeholder receiver. The AccessibilityService is managed by the system;
 * this exists so the manifest is valid and we can extend later if needed.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // No-op: AccessibilityService is re-bound by the system automatically.
    }
}
