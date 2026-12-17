package ru.himatov.kidstouchlock

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView

class TouchLockService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var lockView: View? = null
    private var bannerView: TextView? = null
    private var isLocked = false

    private var pressCount = 0
    private var lastPressTime = 0L
    private var lastTouchBannerTime = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val hideBannerRunnable = Runnable { removeBanner() }

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF && isLocked) {
                unlockScreen(showBanner = false)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && event.action == KeyEvent.ACTION_DOWN) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastPressTime <= 1200L) {
                pressCount++
            } else {
                pressCount = 1
            }
            lastPressTime = now

            if (pressCount >= 3) {
                pressCount = 0
                toggleLock()
                return true
            }
        }
        return super.onKeyEvent(event)
    }

    private fun toggleLock() {
        if (isLocked) {
            unlockScreen(showBanner = true)
        } else {
            lockScreen()
        }
    }

    private fun lockScreen() {
        if (!Settings.canDrawOverlays(this)) return
        if (lockView != null) return

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        lockView = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastTouchBannerTime > 2000L) {
                        lastTouchBannerTime = now
                        showOverlayBanner("Экран на защите")
                    }
                }
                true
            }
        }

        windowManager?.addView(lockView, params)
        isLocked = true
        showOverlayBanner("Защита касаний включена")
    }

    private fun unlockScreen(showBanner: Boolean = true) {
        lockView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {}
            lockView = null
        }
        isLocked = false
        if (showBanner) {
            showOverlayBanner("Защита касаний выключена")
        }
    }

    private fun showOverlayBanner(message: String) {
        if (!Settings.canDrawOverlays(this)) return
        handler.removeCallbacks(hideBannerRunnable)
        removeBanner()

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = 380
        }

        val bg = GradientDrawable().apply {
            setColor(Color.parseColor("#DD1E1E1E"))
            cornerRadius = 50f
        }

        bannerView = TextView(this).apply {
            text = message
            setTextColor(Color.WHITE)
            textSize = 15f
            background = bg
            setPadding(48, 24, 48, 24)
        }

        try {
            windowManager?.addView(bannerView, params)
            handler.postDelayed(hideBannerRunnable, 2000L)
        } catch (_: Exception) {}
    }

    private fun removeBanner() {
        bannerView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {}
            bannerView = null
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {
        unlockScreen(showBanner = false)
    }
    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_: Exception) {}
        handler.removeCallbacks(hideBannerRunnable)
        removeBanner()
        unlockScreen(showBanner = false)
    }
}
