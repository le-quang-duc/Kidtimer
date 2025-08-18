package com.example.kidtimer

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import android.provider.Settings
import android.content.Intent

class AppBlockerAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return
            if (!isAppAllowedNow(this, packageName)) {
                showWarningOverlay(this, "Ứng dụng này không được phép trong thời gian giải trí")
                val session = getActiveEntertainmentSession(this)
                if (session != null && System.currentTimeMillis() < session.endMs) {
                    PlayerActivity.start(this, session.url, session.scheduleKey, session.endMs)
                } else {
                    val intent = Intent(Intent.ACTION_MAIN)
                    intent.addCategory(Intent.CATEGORY_HOME)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                }
            }
        }
    }
    override fun onInterrupt() {}
    override fun onServiceConnected() {
        val info = AccessibilityServiceInfo()
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
        info.notificationTimeout = 100
        info.flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        serviceInfo = info
    }
    
    private fun isAppAllowedNow(context: android.content.Context, packageName: String?): Boolean {
        if (packageName == null) return true
        // Only our app is allowed during any active schedule window
        return com.example.kidtimer.isAppAllowedNow(context, packageName)
    }
} 