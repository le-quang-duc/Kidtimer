package com.example.kidtimer

import android.content.Context
import android.content.Intent

fun showWarningOverlay(context: Context, message: String) {
    val intent = Intent(context, WarningOverlayService::class.java)
    intent.putExtra("warning", message)
    context.startService(intent)
} 