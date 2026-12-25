package com.example.croverlay

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var serviceStatus: TextView
    private lateinit var enableOverlayButton: Button
    private lateinit var enableAccessibilityButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(24))
            setBackgroundColor(Color.rgb(17, 20, 27))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }

        content.addView(TextView(this).apply {
            text = "CR Advisor"
            textSize = 30f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "Советник по эликсиру для Clash Royale"
            textSize = 16f
            setTextColor(Color.rgb(188, 195, 207))
            setPadding(0, dp(6), 0, dp(22))
        }, matchWidth())

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(Color.rgb(31, 36, 46), dp(14))
        }
        statusCard.addView(TextView(this).apply {
            text = "ПРОВЕРКА ГОТОВНОСТИ"
            textSize = 12f
            setTextColor(Color.rgb(200, 157, 84))
            typeface = Typeface.DEFAULT_BOLD
        }, matchWidth())
        serviceStatus = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, dp(8), 0, 0)
        }
        statusCard.addView(serviceStatus, matchWidth())
        content.addView(statusCard, matchWidth())

        enableOverlayButton = Button(this).apply {
            text = "Разрешить поверх других окон"
            setOnClickListener { requestOverlayPermission() }
        }
        content.addView(enableOverlayButton, buttonParams(dp(20)))

        enableAccessibilityButton = Button(this).apply {
            text = "Включить службу доступности"
            setOnClickListener { openAccessibilitySettings() }
        }
        content.addView(enableAccessibilityButton, buttonParams(dp(8)))

        content.addView(Button(this).apply {
            text = "Открыть Clash Royale"
            setOnClickListener { openGame() }
        }, buttonParams(dp(8)))

        content.addView(TextView(this).apply {
            text = "Нужны два разрешения"
            textSize = 18f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(24), 0, dp(8))
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "1. Разрешите показ поверх других приложений.\n2. В настройках доступности включите «CR Advisor».\n3. Вернитесь сюда и нажмите «Открыть Clash Royale».\n\nОверлей появится только при открытии Clash Royale."
            textSize = 15f
            setTextColor(Color.rgb(188, 195, 207))
            setLineSpacing(dp(4).toFloat(), 1f)
        }, matchWidth())

        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        if (!::serviceStatus.isInitialized) return

        val overlayGranted = hasOverlayPermission()
        val accessibilityEnabled = isAccessibilityServiceEnabled()
        val gameInstalled = isGameInstalled()

        val status = buildString {
            append(if (overlayGranted) "✓" else "✕")
            append(" Показ поверх приложений\n")
            append(if (accessibilityEnabled) "✓" else "✕")
            append(" Служба доступности\n")
            append(if (gameInstalled) "✓" else "✕")
            append(" Clash Royale установлен")
        }
        serviceStatus.text = status

        enableOverlayButton.text = if (overlayGranted)
            "Разрешение на оверлей получено" else "Разрешить поверх других окон"
        enableOverlayButton.isEnabled = !overlayGranted

        enableAccessibilityButton.text = if (accessibilityEnabled)
            "Служба доступности включена" else "Включить службу доступности"
        enableAccessibilityButton.isEnabled = !accessibilityEnabled
    }

    private fun hasOverlayPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { service ->
                val info = service.resolveInfo.serviceInfo
                info.packageName == packageName && info.name.endsWith("ClashAccessibilityService")
            }
    }

    private fun isGameInstalled(): Boolean {
        return try {
            packageManager.getPackageInfo(GAME_PACKAGE, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openGame() {
        if (!hasOverlayPermission()) {
            Toast.makeText(this, "Сначала разрешите показ поверх других окон.", Toast.LENGTH_LONG).show()
            requestOverlayPermission()
            return
        }
        if (!isAccessibilityServiceEnabled()) {
            Toast.makeText(this, "Сначала включите службу доступности CR Advisor.", Toast.LENGTH_LONG).show()
            openAccessibilitySettings()
            return
        }
        val launchIntent = packageManager.getLaunchIntentForPackage(GAME_PACKAGE)
        if (launchIntent == null) {
            Toast.makeText(this, "Clash Royale не найден. Установите его.", Toast.LENGTH_LONG).show()
        } else {
            startActivity(launchIntent)
        }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun buttonParams(topMargin: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { this.topMargin = topMargin }

    private companion object {
        const val GAME_PACKAGE = "com.supercell.clashroyale"
    }
}
