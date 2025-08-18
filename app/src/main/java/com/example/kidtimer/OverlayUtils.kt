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

data class ActiveEntertainmentSession(
    val scheduleKey: String,
    val url: String,
    val endMs: Long
)

fun setActiveEntertainmentSession(context: Context, scheduleKey: String, url: String, endMs: Long) {
    val prefs = context.getSharedPreferences("entertainment_session", Context.MODE_PRIVATE)
    prefs.edit()
        .putString("schedule_key", scheduleKey)
        .putString("url", url)
        .putLong("end_ms", endMs)
        .apply()
}

fun getActiveEntertainmentSession(context: Context): ActiveEntertainmentSession? {
    val prefs = context.getSharedPreferences("entertainment_session", Context.MODE_PRIVATE)
    val key = prefs.getString("schedule_key", null) ?: return null
    val url = prefs.getString("url", null) ?: return null
    val end = prefs.getLong("end_ms", 0L)
    if (end <= 0L) return null
    return ActiveEntertainmentSession(key, url, end)
}

fun clearActiveEntertainmentSession(context: Context) {
    val prefs = context.getSharedPreferences("entertainment_session", Context.MODE_PRIVATE)
    prefs.edit().clear().apply()
}
