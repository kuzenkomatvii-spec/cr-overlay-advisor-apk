package dev.fandy.replay

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.util.Base64
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ReplayService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var panel: LinearLayout? = null
    private var status: TextView? = null
    private var mark: MarkView? = null
    private val capThread = HandlerThread("cap").apply { start() }
    private val net = Executors.newSingleThreadExecutor()
    private val busy = AtomicBoolean(false)
    private val ui = Handler(Looper.getMainLooper())
    private val known = LinkedHashSet<String>()
    @Volatile private var marker: IntArray? = null
    @Volatile private var calibrate = false
    private var last = 0L

    override fun onBind(i: Intent?) = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val data = i?.getParcelableExtra<Intent>("data")
        if (data == null || projection != null) return START_NOT_STICKY
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("r", "Replay", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "r").setContentTitle("Разбор повтора")
            .setSmallIcon(android.R.drawable.ic_menu_view).build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        marker = Gate.load(this)
        showUi()
        say(if (marker == null) "Открой повтор и нажми ◎" else "Жду повтор…")

        val prefs = getSharedPreferences("s", MODE_PRIVATE)
        val key = prefs.getString("key", "").orEmpty()
        val model = prefs.getString("model", DEFAULT_MODEL).orEmpty()
        val dm = resources.displayMetrics
        val w = dm.widthPixels / 2; val h = dm.heightPixels / 2
        val r = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2).also { reader = it }
        val p = getSystemService(MediaProjectionManager::class.java)
            .getMediaProjection(i.getIntExtra("res", Activity.RESULT_CANCELED), data)!!
        projection = p
        p.registerCallback(object : MediaProjection.Callback() { override fun onStop() = stopSelf() }, ui)

        r.setOnImageAvailableListener({ src ->
            val img = src.acquireLatestImage() ?: return@setOnImageAvailableListener
            val frame: Bitmap
            try {
                val now = SystemClock.elapsedRealtime()
                if (now - last < 1200) return@setOnImageAvailableListener
                last = now
                val pl = img.planes[0]
                val full = Bitmap.createBitmap(pl.rowStride / pl.pixelStride, h, Bitmap.Config.ARGB_8888)
                full.copyPixelsFromBuffer(pl.buffer)
                frame = Bitmap.createBitmap(full, 0, 0, w, h)
            } finally { img.close() }

            val sig = Gate.signature(frame)
            if (calibrate) {
                calibrate = false; marker = sig; Gate.save(this, sig); say("Повтор запомнен ✓")
                return@setOnImageAvailableListener
            }
            val m = marker
            if (m == null) { say("Открой повтор и нажми ◎"); return@setOnImageAvailableListener }
            if (!Gate.matches(sig, m)) { say("Жду повтор…"); ui.post { mark?.fx = -1f }; return@setOnImageAvailableListener }
            if (key.isEmpty()) { say("Нет ключа Groq"); return@setOnImageAvailableListener }
            if (!busy.compareAndSet(false, true)) return@setOnImageAvailableListener

            val small = Bitmap.createScaledBitmap(frame, 512, 512 * h / w, true)
            val b64 = ByteArrayOutputStream().use { o -> small.compress(Bitmap.CompressFormat.JPEG, 60, o); Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP) }
            val ctx = known.toList()
            net.execute {
                try { show(Groq.ask(key, model, b64, ctx)) }
                catch (e: Exception) { say("Ошибка: ${e.message}") }
                finally { busy.set(false) }
            }
        }, Handler(capThread.looper))

        p.createVirtualDisplay("cr", w, h, dm.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null)
        return START_NOT_STICKY
    }

    private fun show(a: Advice) {
        known.addAll(a.oppCards.filter { it.isNotBlank() })
        val sure = a.conf >= 0.5 && a.card.isNotBlank()
        val text = buildString {
            if (sure) append("▶ ${a.card}: ${a.why}\n") else append("Не уверен в ходе\n")
            append("Соперник: ${known.joinToString(", ").ifEmpty { "—" }}")
            a.oppElixir?.let { append("\nЭликсир ~%.0f".format(it)) }
        }
        say(text)
        ui.post { mark?.fx = if (sure) a.x else -1f; mark?.fy = if (sure) a.y else -1f; mark?.invalidate() }
    }

    private fun say(t: String) { ui.post { status?.text = t } }

    private fun showUi() {
        val wm = getSystemService(WindowManager::class.java)
        val full = WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
        mark = MarkView(this).also { wm.addView(it, full) }

        status = TextView(this).apply { setTextColor(Color.WHITE); textSize = 13f }
        fun btn(t: String, f: () -> Unit) = TextView(this).apply {
            text = t; setTextColor(Color.WHITE); textSize = 18f; setPadding(24, 8, 24, 8); setOnClickListener { f() }
        }
        val row = LinearLayout(this).apply {
            addView(btn("◎") { calibrate = true; say("Запоминаю экран…") }); addView(btn("✕") { stopSelf() })
        }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 20)
            background = GradientDrawable().apply { setColor(0xAA202028.toInt()); cornerRadius = 48f; setStroke(2, 0x66FFFFFF) }
            addView(status); addView(row)
        }
        val lp = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; lp.y = 120
        wm.addView(panel, lp)
    }

    override fun onDestroy() {
        val wm = getSystemService(WindowManager::class.java)
        panel?.let { runCatching { wm.removeView(it) } }; mark?.let { runCatching { wm.removeView(it) } }
        projection?.stop(); reader?.close(); capThread.quitSafely(); net.shutdownNow()
        super.onDestroy()
    }
}
