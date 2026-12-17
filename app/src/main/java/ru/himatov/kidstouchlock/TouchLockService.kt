package ru.himatov.kidstouchlock

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class TouchLockService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var lockView: View? = null
    private var isLocked = false

    private var pressCount = 0
    private var lastPressTime = 0L
    private var lastTouchToastTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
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
            unlockScreen()
        } else {
            lockScreen()
        }
    }

    private fun lockScreen() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Нет разрешения поверх окон!", Toast.LENGTH_SHORT).show()
            return
        }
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
                    if (now - lastTouchToastTime > 2000L) {
                        lastTouchToastTime = now
                        Toast.makeText(this@TouchLockService, "Экран на защите", Toast.LENGTH_SHORT).show()
                    }
                }
                true
            }
        }

        windowManager?.addView(lockView, params)
        isLocked = true
        Toast.makeText(this, "Защита касаний включена", Toast.LENGTH_SHORT).show()
    }

    private fun unlockScreen() {
        lockView?.let {
            windowManager?.removeView(it)
            lockView = null
        }
        isLocked = false
        Toast.makeText(this, "Защита касаний выключена", Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {
        unlockScreen()
    }
    override fun onDestroy() {
        super.onDestroy()
        unlockScreen()
    }
}
