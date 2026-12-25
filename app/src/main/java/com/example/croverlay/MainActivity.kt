package com.example.croverlay

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var serviceStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val padding = (24 * resources.displayMetrics.density).toInt()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padding, padding, padding, padding)
        }

        content.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 28f
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "Трекер эликсира и подсказки отображаются поверх игры. Чтобы запустить оверлей, включите службу доступности."
            textSize = 16f
            setPadding(0, padding / 2, 0, padding / 2)
        }, matchWidth())

        serviceStatus = TextView(this).apply { textSize = 16f }
        content.addView(serviceStatus, matchWidth())

        content.addView(Button(this).apply {
            text = "Включить CR Advisor"
            setOnClickListener {
                startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "В настройках найдите CR Advisor и разрешите службу. Затем вернитесь сюда — оверлей появится поверх других приложений."
            textSize = 14f
            setPadding(0, padding / 2, 0, 0)
        }, matchWidth())

        setContentView(content)
    }

    override fun onResume() {
        super.onResume()
        if (!::serviceStatus.isInitialized) return

        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { service ->
                service.resolveInfo.serviceInfo.let {
                    it.packageName == packageName && it.name == "$packageName.ClashAccessibilityService"
                }
            }
        serviceStatus.text = if (enabled) {
            "Служба включена. Оверлей готов к работе."
        } else {
            "Служба выключена. Нажмите кнопку ниже и разрешите CR Advisor."
        }
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
