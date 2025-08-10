package com.example.kidtimer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.app.KeyguardManager
import android.os.PowerManager

class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra("action")
        val prefs = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)
        val link = prefs.getString("link", null)
        when (action) {
            "Mở link giải trí" -> {
                if (!link.isNullOrBlank()) {
                    val openIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))
                    openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(openIntent)
                } else {
                    Toast.makeText(context, "Không có link để mở!", Toast.LENGTH_SHORT).show()
                }
            }
            "Khóa máy" -> {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val wakeLock = powerManager.newWakeLock(
                    PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                    "KidTimer:LockScreen"
                )
                wakeLock.acquire(3000)
                val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                keyguardManager.newKeyguardLock("KidTimer:Lock").reenableKeyguard()
                Toast.makeText(context, "Thiết bị đã bị khóa theo lịch!", Toast.LENGTH_LONG).show()
            }
        }
    }
} 