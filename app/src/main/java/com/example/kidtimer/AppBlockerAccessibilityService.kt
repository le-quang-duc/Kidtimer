package com.example.kidtimer

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import android.content.Intent

class AppBlockerAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return
            if (!isAppAllowedNow(this, packageName)) {
                val intent = Intent(Intent.ACTION_MAIN)
                intent.addCategory(Intent.CATEGORY_HOME)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
            }
        }
    }
    override fun onInterrupt() {}
    override fun onServiceConnected() {
        val info = AccessibilityServiceInfo()
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
        info.notificationTimeout = 100
        serviceInfo = info
    }
    
    private fun isAppAllowedNow(context: android.content.Context, packageName: String?): Boolean {
        if (packageName == null) return true
        val prefs = context.getSharedPreferences("schedule_prefs", android.content.Context.MODE_PRIVATE)
        val startHour = prefs.getInt("startHour", 8)
        val startMinute = prefs.getInt("startMinute", 0)
        val endHour = prefs.getInt("endHour", 9)
        val endMinute = prefs.getInt("endMinute", 0)
        val allowedAction = prefs.getString("action", "Mở YouTube")
        val now = java.util.Calendar.getInstance()
        val nowMinutes = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
        val startMinutes = startHour * 60 + startMinute
        val endMinutes = endHour * 60 + endMinute
        val allowedPackage = if (allowedAction == "Mở YouTube") "com.google.android.youtube" else ""
        val inTime = nowMinutes in startMinutes..endMinutes
        val isAllowedApp = packageName == allowedPackage || packageName == context.packageName
        return inTime && isAllowedApp
    }
} 