package com.example.kidtimer

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

class ScheduleService : Service() {
    private var job: Job? = null
    private val CHANNEL_ID = "ScheduleServiceChannel"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, createNotification())

        job = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                checkAndExecuteSchedules(applicationContext)
                delay(5000) // kiểm tra mỗi 5 giây
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        job?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lịch trình KidTimer",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("KidTimer")
            .setContentText("Đang theo dõi lịch trình...")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .build()
    }
}
