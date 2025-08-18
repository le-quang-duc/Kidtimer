package com.example.kidtimer

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PlayerActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private lateinit var countdownTextView: TextView
    private var countdownJob: Job? = null

    private var endEpochMs: Long = 0L
    private var scheduleKey: String = ""
    private var startUri: String = ""
    private var allowedVideoId: String? = null
    private var allowedPlaylistId: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)
        webView = WebView(this)
        countdownTextView = TextView(this)
        countdownTextView.setTextColor(Color.WHITE)
        countdownTextView.textSize = 16f
        countdownTextView.setPadding(24, 24, 24, 24)
        countdownTextView.bringToFront()

        root.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(countdownTextView)

        setContentView(root)

        endEpochMs = intent.getLongExtra("end_ms", 0L)
        scheduleKey = intent.getStringExtra("schedule_key") ?: ""
        startUri = intent.getStringExtra("url") ?: ""

        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false

        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url?.toString() ?: return true
                return !isUrlAllowed(url)
            }

            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                return !isUrlAllowed(url)
            }
        }

        if (startUri.isNotBlank()) {
            allowedPlaylistId = extractYoutubePlaylistId(startUri)
            allowedVideoId = extractYoutubeVideoId(startUri)
            val sanitized = buildEmbedUrlIfYoutube(startUri)
            webView.loadUrl(sanitized)
        }

        startCountdown()
    }

    private fun isUrlAllowed(url: String): Boolean {
        val uri = Uri.parse(url)
        val host = uri.host ?: return false
        val isYoutube = host.contains("youtube.com") || host.contains("youtu.be")
        if (isYoutube) {
            val playlistId = allowedPlaylistId
            if (!playlistId.isNullOrEmpty()) {
                // Allow only youtube embed urls that carry the same playlist id
                val listParam = uri.getQueryParameter("list")
                val path = uri.encodedPath ?: ""
                val isEmbedPath = path.startsWith("/embed") || path.startsWith("/embed/")
                return isEmbedPath && listParam == playlistId
            }
            val id = allowedVideoId
            if (!id.isNullOrEmpty()) {
                val path = uri.encodedPath ?: ""
                if (path.startsWith("/embed/")) {
                    val currentId = path.substringAfter("/embed/").substringBefore('/')
                    return currentId == id
                }
                return false
            }
            return false
        }
        // For non-YouTube, allow only the same host as start
        val startHost = Uri.parse(startUri).host
        val sameHost = startHost != null && host == startHost
        return sameHost
    }

    private fun buildEmbedUrlIfYoutube(url: String): String {
        return try {
            val playlistId = extractYoutubePlaylistId(url)
            if (!playlistId.isNullOrBlank()) {
                return "https://www.youtube.com/embed/videoseries?list=$playlistId&autoplay=1&controls=1&playsinline=1&fs=0&modestbranding=1&rel=0&enablejsapi=1"
            }
            val id = extractYoutubeVideoId(url)
            if (!id.isNullOrBlank()) {
                return "https://www.youtube.com/embed/$id?autoplay=1&controls=1&playsinline=1&fs=0&modestbranding=1&rel=0&enablejsapi=1"
            }
            url
        } catch (_: Exception) {
            url
        }
    }

    private fun extractYoutubeVideoId(url: String): String? {
        return try {
            val uri = Uri.parse(url)
            val host = uri.host ?: return null
            if (host.contains("youtu.be")) {
                val id = uri.lastPathSegment
                if (!id.isNullOrBlank()) return id
            }
            if (host.contains("youtube.com")) {
                val path = uri.path ?: ""
                when {
                    path.startsWith("/watch") -> {
                        val v = uri.getQueryParameter("v")
                        if (!v.isNullOrBlank()) return v
                    }
                    path.startsWith("/shorts/") -> {
                        val v = path.substringAfterLast('/')
                        if (v.isNotBlank()) return v
                    }
                    path.startsWith("/embed/") -> {
                        val v = path.substringAfter("/embed/").substringBefore('/')
                        if (v.isNotBlank()) return v
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractYoutubePlaylistId(url: String): String? {
        return try {
            val uri = Uri.parse(url)
            val host = uri.host ?: return null
            if (!host.contains("youtube.com") && !host.contains("youtu.be")) return null
            // playlist id commonly provided via 'list' query parameter
            val list = uri.getQueryParameter("list")
            if (!list.isNullOrBlank()) return list
            val path = uri.path ?: ""
            // Also support explicit playlist endpoint
            if (path.startsWith("/playlist")) {
                val l = uri.getQueryParameter("list")
                if (!l.isNullOrBlank()) return l
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = CoroutineScope(Dispatchers.Main).launch {
            while (true) {
                val remaining = endEpochMs - System.currentTimeMillis()
                if (remaining <= 0) {
                    finishAndRemoveTask()
                    return@launch
                }
                countdownTextView.text = formatRemaining(remaining)
                delay(1000)
            }
        }
    }

    private fun formatRemaining(ms: Long): String {
        val totalSeconds = (ms / 1000).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "Còn lại: %02d:%02d".format(minutes, seconds)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_HOME || keyCode == KeyEvent.KEYCODE_APP_SWITCH) {
            // Block back/home/app switch while in session
            showWarningOverlay(this, "Không thể thoát khi đang trong thời gian xem quy định")
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onPause() {
        super.onPause()
        // If user tries to leave, warn and bring back
        val remaining = endEpochMs - System.currentTimeMillis()
        if (remaining > 0) {
            showWarningOverlay(this, "Vui lòng quay lại ứng dụng đến khi hết thời gian")
            // Try to bring ourselves to front again shortly
            CoroutineScope(Dispatchers.Main).launch {
                delay(300)
                PlayerActivity.start(this@PlayerActivity, startUri, scheduleKey, endEpochMs)
            }
        }
    }

    override fun onDestroy() {
        countdownJob?.cancel()
        clearActiveEntertainmentSession(this)
        super.onDestroy()
    }

    companion object {
        fun start(context: Context, url: String, scheduleKey: String, endMs: Long) {
            val intent = Intent(context, PlayerActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            intent.putExtra("url", url)
            intent.putExtra("schedule_key", scheduleKey)
            intent.putExtra("end_ms", endMs)
            context.startActivity(intent)
        }
    }
}

