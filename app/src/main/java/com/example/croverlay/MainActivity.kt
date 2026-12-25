package com.example.croverlay

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
    private lateinit var enableButton: Button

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
            text = "СОСТОЯНИЕ"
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

        enableButton = Button(this).apply {
            text = "Включить оверлей"
            setOnClickListener { openAccessibilitySettings() }
        }
        content.addView(enableButton, buttonParams(dp(20)))

        content.addView(Button(this).apply {
            text = "Открыть Clash Royale"
            setOnClickListener { openGame() }
        }, buttonParams(dp(8)))

        content.addView(TextView(this).apply {
            text = "Первый запуск"
            textSize = 18f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(24), 0, dp(8))
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "1. Нажмите «Включить оверлей».\n2. В списке служб выберите CR Advisor и включите её.\n3. Вернитесь сюда и откройте игру. Оверлей появится поверх Clash Royale.\n\nСлужба нужна Android, чтобы показывать панель поверх игры. Приложение не читает содержимое экрана."
            textSize = 15f
            setTextColor(Color.rgb(188, 195, 207))
            setLineSpacing(dp(4).toFloat(), 1f)
        }, matchWidth())

        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        if (!::serviceStatus.isInitialized) return

        val enabled = isAccessibilityServiceEnabled()
        serviceStatus.text = if (enabled) {
            "Служба включена. Откройте Clash Royale — панель появится в игре."
        } else {
            "Служба выключена. Включите её, чтобы разрешить оверлей."
        }
        enableButton.text = if (enabled) "Настроить службу доступности" else "Включить оверлей"
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { service ->
                val info = service.resolveInfo.serviceInfo
                info.packageName == packageName && info.name.endsWith("ClashAccessibilityService")
            }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openGame() {
        val launchIntent = packageManager.getLaunchIntentForPackage(GAME_PACKAGE)
        if (launchIntent == null) {
            Toast.makeText(this, "Сначала установите Clash Royale.", Toast.LENGTH_LONG).show()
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
