package com.example.croverlay

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

class ClashAccessibilityService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val engine = ElixirAdvisorEngine()
    private var windowManager: WindowManager? = null
    private var overlayView: LinearLayout? = null
    private var enemyValue: TextView? = null
    private var statusValue: TextView? = null
    private var isGameForeground = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            updatePanel()
            mainHandler.postDelayed(this, 500L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (overlayView != null) return

        try {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val density = resources.displayMetrics.density
            fun dp(value: Int) = (value * density).toInt()

            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = rounded(Color.argb(238, 24, 27, 34), dp(14))
                elevation = dp(8).toFloat()
            }
            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            header.addView(TextView(this).apply {
                text = "CR ADVISOR"
                textSize = 11f
                setTextColor(Color.rgb(200, 157, 84))
                typeface = Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, dp(28), 1f))
            enemyValue = TextView(this).apply {
                text = "5.0 / 10"
                textSize = 16f
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
            }
            header.addView(enemyValue)
            panel.addView(header)

            statusValue = TextView(this).apply {
                text = "Советник готов"
                textSize = 12f
                setTextColor(Color.rgb(210, 214, 222))
                setPadding(0, dp(5), 0, dp(8))
            }
            panel.addView(statusValue)

            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            listOf(2, 3, 4, 5, 6).forEach { cost ->
                val button = actionButton("-$cost", dp(36)) {
                    engine.recordEnemyCard(cost)
                    updatePanel()
                }
                actions.addView(button, LinearLayout.LayoutParams(0, dp(34), 1f).apply {
                    marginEnd = dp(4)
                })
            }
            val closeButton = actionButton("×", dp(34)) {
                panel.visibility = View.GONE
            }
            actions.addView(closeButton, LinearLayout.LayoutParams(dp(34), dp(34)))
            panel.addView(actions)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(16)
                y = dp(100)
            }

            overlayView = panel
            windowManager?.addView(panel, params)
            panel.visibility = View.GONE
            mainHandler.removeCallbacks(tickRunnable)
            mainHandler.post(tickRunnable)
        } catch (error: RuntimeException) {
            Log.e(TAG, "Could not attach accessibility overlay", error)
            removeOverlay()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        isGameForeground = packageName == GAME_PACKAGE
        overlayView?.visibility = if (isGameForeground) View.VISIBLE else View.GONE
        updatePanel()
    }

    private fun updatePanel() {
        val snapshot = engine.tick(System.currentTimeMillis())
        enemyValue?.text = String.format("%.1f / 10", snapshot.enemyElixir)
        statusValue?.text = snapshot.suggestion.title
        overlayView?.visibility = if (isGameForeground) View.VISIBLE else View.GONE
    }

    private fun actionButton(label: String, minWidth: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            this.minWidth = minWidth
            textSize = 12f
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(52, 57, 68), (resources.displayMetrics.density * 7).toInt())
            setOnClickListener { onClick() }
        }
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (error: RuntimeException) {
                Log.w(TAG, "Could not remove accessibility overlay", error)
            }
        }
        overlayView = null
        enemyValue = null
        statusValue = null
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        mainHandler.removeCallbacks(tickRunnable)
        removeOverlay()
        windowManager = null
        super.onDestroy()
    }

    private companion object {
        const val TAG = "CRAdvisorService"
        const val GAME_PACKAGE = "com.supercell.clashroyale"
    }
}
