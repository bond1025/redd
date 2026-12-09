package com.example.holdtap14cps

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout

class TapClickerService : AccessibilityService() {

    companion object {
        var instance: TapClickerService? = null
        private const val CPS = 14
        private const val INTERVAL_MS = 1000L / CPS
    }

    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var triggerView: View? = null
    private var isHolding = false
    private var targetX = 500f
    private var targetY = 800f

    private val tapRunnable = object : Runnable {
        override fun run() {
            if (isHolding) {
                performTap(targetX, targetY)
                handler.postDelayed(this, INTERVAL_MS)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // イベント処理は不要
    }

    override fun onInterrupt() {
        stopTapping()
    }

    override fun onDestroy() {
        stopTapping()
        removeTriggerOverlay()
        instance = null
        super.onDestroy()
    }

    fun toggleTriggerOverlay() {
        if (triggerView != null) {
            removeTriggerOverlay()
        } else {
            showTriggerOverlay()
        }
    }

    fun showTriggerOverlay() {
        if (triggerView != null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            return
        }

        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as WindowManager).also { windowManager = it }
        val metrics = resources.displayMetrics
        targetX = metrics.widthPixels * 0.5f
        targetY = metrics.heightPixels * 0.5f

        val sizePx = (96 * metrics.density).toInt()
        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(90, 0, 200, 255))
                setStroke((2 * metrics.density).toInt(), Color.argb(220, 0, 220, 255))
            }
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (targetX - sizePx / 2f).toInt()
            y = (targetY - sizePx / 2f).toInt()
        }

        container.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    updateTargetFromRaw(event.rawX, event.rawY)
                    startTapping()
                    v.alpha = 0.7f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    updateTargetFromRaw(event.rawX, event.rawY)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    stopTapping()
                    v.alpha = 1.0f
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(container, params)
            triggerView = container
        } catch (_: Exception) {
            triggerView = null
        }
    }

    fun removeTriggerOverlay() {
        stopTapping()
        triggerView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            }
        }
        triggerView = null
    }

    private fun updateTargetFromRaw(rawX: Float, rawY: Float) {
        targetX = rawX.coerceAtLeast(1f)
        targetY = rawY.coerceAtLeast(1f)
    }

    private fun startTapping() {
        if (isHolding) return
        isHolding = true
        handler.removeCallbacks(tapRunnable)
        handler.post(tapRunnable)
    }

    private fun stopTapping() {
        isHolding = false
        handler.removeCallbacks(tapRunnable)
    }

        private fun performTap(x: Float, y: Float) {
        val safeX = x.coerceAtLeast(1f)
        val safeY = y.coerceAtLeast(1f)
        val path = Path().apply {
            moveTo(safeX, safeY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 30L)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    // 正常にタップが送信された場合
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    // 端末や他ウィンドウにキャンセルされた場合
                }
            },
            handler
        )
    }

}
