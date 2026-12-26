package dev.fandy.replay

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

const val DEFAULT_MODEL = "qwen/qwen3.8-27b"

class MainActivity : Activity() {
    private lateinit var key: EditText
    private lateinit var model: EditText

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val p = getSharedPreferences("s", MODE_PRIVATE)
        key = EditText(this).apply {
            hint = "Groq API key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(p.getString("key", ""))
        }
        model = EditText(this).apply { setText(p.getString("model", DEFAULT_MODEL)) }
        val go = Button(this).apply { text = "Запустить разбор повтора"; setOnClickListener { start() } }
        val help = TextView(this).apply {
            text = "1) Вставь ключ Groq и нажми запуск.\n" +
                "2) Открой повтор в Clash Royale.\n" +
                "3) На панели сверху нажми ◎, когда на экране повтор (один раз).\n" +
                "Живой бой приложение не анализирует."
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 96, 48, 48)
            addView(key); addView(model); addView(go); addView(help)
        })
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
    }

    private fun start() {
        getSharedPreferences("s", MODE_PRIVATE).edit()
            .putString("key", key.text.toString().trim())
            .putString("model", model.text.toString().trim().ifEmpty { DEFAULT_MODEL }).apply()
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        startActivityForResult(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent(), 1)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        if (req != 1 || res != RESULT_OK || data == null) return
        startForegroundService(Intent(this, ReplayService::class.java).putExtra("res", res).putExtra("data", data))
        moveTaskToBack(true)
    }
}
