package com.example.croverlay
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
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
    private var autoPlayEnabled by mutableStateOf(false)
    private var isGameForeground = false
    private var lastGestureAtMs = 0L

    private val tickRunnable = object : Runnable {
        override fun run() {
            snapshotState = engine.tick(System.currentTimeMillis())
            maybeDispatchAutoGesture()
            mainHandler.postDelayed(this, 250L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (overlayView != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 24; y = 140 }
        val container = FrameLayout(this).apply { visibility = View.GONE }
        val composeView = ComposeView(this).apply {
            setContent {
                OverlayPanel(
                    snapshot = snapshotState, autoPlay = autoPlayEnabled,
                    onToggleAutoPlay = { autoPlayEnabled = !autoPlayEnabled },
                    onToggleDoubleElixir = { engine.setDoubleElixir(!snapshotState.isDoubleElixir); snapshotState = engine.tick(System.currentTimeMillis()) },
                    onTogglePause = { engine.setPaused(!snapshotState.isPaused); snapshotState = engine.tick(System.currentTimeMillis()) },
                    onStepMyElixir = { engine.setMyElixir(snapshotState.myElixir + it); snapshotState = engine.tick(System.currentTimeMillis()) },
                    onEnemyCardCost = { snapshotState = engine.recordEnemyCard(it) },
                    onReset = { engine.resetMatch(); snapshotState = engine.tick(System.currentTimeMillis()) }
                )
            }
        }
        container.addView(composeView)
        overlayView = container
        runCatching { windowManager?.addView(container, params) }
        mainHandler.post(tickRunnable)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        isGameForeground = packageName == GAME_PACKAGE
        overlayView?.visibility = if (isGameForeground) View.VISIBLE else View.GONE
        snapshotState = engine.tick(System.currentTimeMillis())
    }

    private fun maybeDispatchAutoGesture() {
        if (!isGameForeground || !autoPlayEnabled || snapshotState.isPaused) return
        val now = System.currentTimeMillis()
        if (now - lastGestureAtMs < 2_500L) return
        lastGestureAtMs = now
        val s = snapshotState.suggestion
        val m = resources.displayMetrics
        val path = Path().apply { moveTo(m.widthPixels * s.tapX, m.heightPixels * s.tapY) }
        dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0L, 60L)).build(), null, null)
    }

    override fun onInterrupt() = Unit
    override fun onDestroy() {
        mainHandler.removeCallbacks(tickRunnable)
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        overlayView = null
        super.onDestroy()
    }

    private companion object {
        const val GAME_PACKAGE = "com.supercell.clashroyale"
    }
}
