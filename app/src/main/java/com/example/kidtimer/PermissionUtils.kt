package com.example.kidtimer

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

fun checkAndRequestUsageAccess(context: Context) {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        android.os.Process.myUid(),
        context.packageName
    )
    if (mode != AppOpsManager.MODE_ALLOWED) {
        val prefs = context.getSharedPreferences("permission_prefs", Context.MODE_PRIVATE)
        val usageRequested = prefs.getBoolean("usage_requested", false)
        
        if (!usageRequested) {
            prefs.edit().putBoolean("usage_requested", true).apply()
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

fun resetPermissionRequests(context: Context) {
    val prefs = context.getSharedPreferences("permission_prefs", Context.MODE_PRIVATE)
    prefs.edit()
        .putBoolean("overlay_requested", false)
        .putBoolean("usage_requested", false)
        .apply()
} 