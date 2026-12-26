package com.example.croverlay

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView

class ClashAccessibilityService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val engine = ElixirAdvisorEngine()
    private var windowManager: WindowManager? = null
    private var overlayView: FrameLayout? = null
    private var snapshotState by mutableStateOf(engine.tick(System.currentTimeMillis()))

    private val tickRunnable = object : Runnable {
        override fun run() {
            try {
                snapshotState = engine.tick(System.currentTimeMillis())
            } catch (_: Throwable) {
            }
            mainHandler.postDelayed(this, 250L)
        }
    }

    override fun onServiceConnected() {
        try {
            super.onServiceConnected()
            if (overlayView != null) return

            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 24
                y = 140
            }

            val container = FrameLayout(this).apply { visibility = View.GONE }
            val composeView = ComposeView(this).apply {
                setContent {
                    OverlayPanel(
                        snapshot = snapshotState,
                        autoPlay = false,
                        onToggleAutoPlay = { },
                        onToggleDoubleElixir = {
                            engine.setDoubleElixir(!snapshotState.isDoubleElixir)
                            snapshotState = engine.tick(System.currentTimeMillis())
                        },
                        onTogglePause = {
                            engine.setPaused(!snapshotState.isPaused)
                            snapshotState = engine.tick(System.currentTimeMillis())
                        },
                        onStepMyElixir = {
                            engine.setMyElixir(snapshotState.myElixir + it)
                            snapshotState = engine.tick(System.currentTimeMillis())
                        },
                        onEnemyCardCost = {
                            snapshotState = engine.recordEnemyCard(it)
                        },
                        onReset = {
                            engine.resetMatch()
                            snapshotState = engine.tick(System.currentTimeMillis())
                        }
                    )
                }
            }

            container.addView(composeView)
            overlayView = container
            windowManager?.addView(container, params)
            mainHandler.removeCallbacks(tickRunnable)
            mainHandler.post(tickRunnable)
        } catch (_: Throwable) {
            overlayView?.let { view ->
                runCatching { windowManager?.removeView(view) }
            }
            overlayView = null
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            val packageName = event?.packageName?.toString()
            val isGame = packageName == GAME_PACKAGE
            overlayView?.visibility = if (isGame) View.VISIBLE else View.GONE
            snapshotState = engine.tick(System.currentTimeMillis())
        } catch (_: Throwable) {
        }
    }

    override fun onInterrupt() {
        mainHandler.removeCallbacks(tickRunnable)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(tickRunnable)
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        windowManager = null
        super.onDestroy()
    }

    private companion object {
        const val GAME_PACKAGE = "com.supercell.clashroyale"
    }
}
