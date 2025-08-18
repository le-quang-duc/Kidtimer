package com.example.kidtimer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

class LockOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null

    private var activeScheduleKey: String? = null
    private var activeEndMs: Long = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.getStringExtra("action") ?: "SHOW"
        if (action == "HIDE") {
            stopSelf()
            return START_NOT_STICKY
        }

        activeScheduleKey = intent?.getStringExtra("schedule_key")
        activeEndMs = intent?.getLongExtra("end_ms", 0L) ?: 0L
        showOverlay()
        return START_NOT_STICKY
    }

    private fun showOverlay() {
        if (overlayView != null) return

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val inflater = LayoutInflater.from(this)
        overlayView = inflater.inflate(R.layout.overlay_lock, null)

        val titleText = overlayView!!.findViewById<TextView>(R.id.lockTitle)
        titleText.text = "Thiết bị đang bị khóa theo lịch"

        val pinInput = overlayView!!.findViewById<EditText>(R.id.pinInput)
        val unlockBtn = overlayView!!.findViewById<Button>(R.id.unlockBtn)
        val infoText = overlayView!!.findViewById<TextView>(R.id.infoText)

        unlockBtn.setOnClickListener {
            val inputPin = pinInput.text?.toString() ?: ""
            val savedPin = getPin(this)
            if (savedPin.isNullOrEmpty() || inputPin == savedPin) {
                val prefs = getSharedPreferences("lock_state", Context.MODE_PRIVATE)
                val scheduleKey = activeScheduleKey
                val endMs = activeEndMs
                if (!scheduleKey.isNullOrEmpty() && endMs > 0L) {
                    prefs.edit()
                        .putString("bypass_schedule_key", scheduleKey)
                        .putLong("bypass_until_ms", endMs)
                        .apply()
                }
                stopSelf()
            } else {
                infoText.text = "Sai mã PIN!"
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START

        windowManager?.addView(overlayView, params)

    }

    override fun onDestroy() {
        super.onDestroy()
        if (overlayView != null) {
            windowManager?.removeView(overlayView)
            overlayView = null
        }
        val prefs = getSharedPreferences("lock_state", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("overlay_active", false).apply()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
