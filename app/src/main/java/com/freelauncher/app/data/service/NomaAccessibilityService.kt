package com.freelauncher.app.data.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent

/**
 * Package-restricted Accessibility Service solely used to perform Double-Tap Screen Lock.
 * Restricted strictly to package "com.freelauncher.app" in accessibility_service_config.xml
 * so it never intercepts or monitors banking, UPI, or other application windows.
 */
class NomaAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No-op: We do not process accessibility events or window content.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
    }

    fun lockDisplay(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }
        return false
    }

    companion object {
        private var instance: NomaAccessibilityService? = null

        fun getInstance(): NomaAccessibilityService? = instance

        fun isServiceEnabled(context: Context): Boolean {
            val expectedService = "${context.packageName}/${NomaAccessibilityService::class.java.canonicalName}"
            val accessibilityEnabled = try {
                Settings.Secure.getInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED)
            } catch (_: Exception) {
                0
            }
            if (accessibilityEnabled != 1) return false

            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val colonSplitter = TextUtils.SimpleStringSplitter(':')
            colonSplitter.setString(enabledServices)
            while (colonSplitter.hasNext()) {
                val componentName = colonSplitter.next()
                if (componentName.equals(expectedService, ignoreCase = true) ||
                    componentName.endsWith("/${NomaAccessibilityService::class.java.simpleName}")
                ) {
                    return true
                }
            }
            return false
        }

        fun lockScreen(context: Context): Boolean {
            val currentInstance = instance
            if (currentInstance != null) {
                return currentInstance.lockDisplay()
            }
            return false
        }
    }
}
