package com.example.kidtimer

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import android.Manifest

class CameraMonitoringService : Service() {
    private val CHANNEL_ID = "CameraMonitoringChannel"
    private val NOTIFICATION_ID = 1001
    private var cameraProvider: ProcessCameraProvider? = null
    private var imageAnalyzer: ImageAnalysis? = null
    private var faceDetector: com.google.mlkit.vision.face.FaceDetector? = null
    
    override fun onCreate() {
        super.onCreate()
        try {
            createNotificationChannel()
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error in onCreate", e)
        }
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            startForeground(NOTIFICATION_ID, createNotification())
            startCameraMonitoring()
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error in onStartCommand", e)
        }
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    private fun createNotificationChannel() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Camera Monitoring",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Giám sát camera liên tục"
                }
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(channel)
            }
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error creating notification channel", e)
        }
    }
    
    private fun createNotification(): Notification {
        return try {
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("KidTimer")
                .setContentText("Đang giám sát camera...")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error creating notification", e)
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("KidTimer")
                .setContentText("Đang giám sát...")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        }
    }
    
    private fun startCameraMonitoring() {
        try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                Log.e("CameraMonitoringService", "Camera permission not granted")
                return
            }
            
            val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
            cameraProviderFuture.addListener({
                try {
                    cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build()
                    val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                    
                    val faceDetectorOptions = FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                        .build()
                    faceDetector = FaceDetection.getClient(faceDetectorOptions)
                    
                    val executor = Executors.newSingleThreadExecutor()
                    imageAnalyzer = ImageAnalysis.Builder().build().also {
                        it.setAnalyzer(executor) { imageProxy ->
                            try {
                                processImageProxy(imageProxy)
                            } catch (e: Exception) {
                                Log.e("CameraMonitoringService", "Error processing image", e)
                                imageProxy.close()
                            }
                        }
                    }
                    
                    cameraProvider?.unbindAll()
                    cameraProvider?.bindToLifecycle(
                        this as androidx.lifecycle.LifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalyzer!!
                    )
                } catch (exc: Exception) {
                    Log.e("CameraMonitoringService", "Use case binding failed", exc)
                }
            }, ContextCompat.getMainExecutor(this))
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error starting camera monitoring", e)
        }
    }
    
    private fun processImageProxy(imageProxy: ImageProxy) {
        try {
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                faceDetector?.process(image)
                    ?.addOnSuccessListener { faces ->
                        try {
                            if (faces.isNotEmpty()) {
                                val face = faces[0]
                                val faceBox = face.boundingBox
                                if (faceBox.width() > 400) {
                                    sendWarningNotification("Ngồi xa ra!")
                                } else if (kotlin.math.abs(face.headEulerAngleY) > 20 || kotlin.math.abs(face.headEulerAngleZ) > 20) {
                                    sendWarningNotification("Không tập trung kìa!")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("CameraMonitoringService", "Error processing faces", e)
                        }
                    }
                    ?.addOnFailureListener { e ->
                        Log.e("CameraMonitoringService", "Face detection failed", e)
                    }
                    ?.addOnCompleteListener {
                        try {
                            imageProxy.close()
                        } catch (e: Exception) {
                            Log.e("CameraMonitoringService", "Error closing image proxy", e)
                        }
                    }
            } else {
                imageProxy.close()
            }
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error in processImageProxy", e)
            try {
                imageProxy.close()
            } catch (closeException: Exception) {
                Log.e("CameraMonitoringService", "Error closing image proxy", closeException)
            }
        }
    }
    
    private fun sendWarningNotification(message: String) {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Cảnh báo")
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            
            notificationManager.notify(NOTIFICATION_ID + 1, notification)
            sendParentWarningNotification(this, message)
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error sending warning notification", e)
        }
    }
    
    override fun onDestroy() {
        try {
            super.onDestroy()
            imageAnalyzer?.clearAnalyzer()
            faceDetector?.close()
            cameraProvider?.unbindAll()
        } catch (e: Exception) {
            Log.e("CameraMonitoringService", "Error in onDestroy", e)
        }
    }
}
