package com.example.kidtimer

import android.content.Context
import android.content.Intent

fun showWarningOverlay(context: Context, message: String) {
    val intent = Intent(context, WarningOverlayService::class.java)
    intent.putExtra("warning", message)
    context.startService(intent)
}

fun showLockOverlay(context: Context, scheduleKey: String, endMs: Long) {
    val intent = Intent(context, LockOverlayService::class.java)
    intent.putExtra("action", "SHOW")
    intent.putExtra("schedule_key", scheduleKey)
    intent.putExtra("end_ms", endMs)
    context.startService(intent)
    val prefs = context.getSharedPreferences("lock_state", Context.MODE_PRIVATE)
    prefs.edit().putBoolean("overlay_active", true).apply()
}

fun hideLockOverlay(context: Context) {
    val intent = Intent(context, LockOverlayService::class.java)
    intent.putExtra("action", "HIDE")
    context.startService(intent)
}

fun isBypassActiveFor(context: Context, scheduleKey: String, nowMs: Long): Boolean {
    val prefs = context.getSharedPreferences("lock_state", Context.MODE_PRIVATE)
    val bypassKey = prefs.getString("bypass_schedule_key", null)
    val until = prefs.getLong("bypass_until_ms", 0L)
    return bypassKey == scheduleKey && nowMs <= until
}
