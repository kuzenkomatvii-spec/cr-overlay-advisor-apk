package dev.fandy.replay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/** Анализ включается только на экране, который пользователь сам запомнил кнопкой ◎ во время повтора. */
object Gate {
    private const val W = 24
    private const val H = 8
    private const val THRESHOLD = 20.0   // подбирается по тестам на устройстве

    fun signature(frame: Bitmap): IntArray {
        val top = (frame.height * 0.78f).toInt()
        val strip = Bitmap.createBitmap(frame, 0, top, frame.width, frame.height - top)
        val s = Bitmap.createScaledBitmap(strip, W, H, true)
        return IntArray(W * H) { val c = s.getPixel(it % W, it / W); (Color.red(c) + Color.green(c) + Color.blue(c)) / 3 }
    }

    fun matches(a: IntArray, b: IntArray): Boolean {
        if (a.size != b.size) return false
        var d = 0L
        for (i in a.indices) d += abs(a[i] - b[i])
        return d.toDouble() / a.size < THRESHOLD
    }

    fun save(c: Context, sig: IntArray) =
        c.getSharedPreferences("s", Context.MODE_PRIVATE).edit().putString("marker", sig.joinToString(",")).apply()

    fun load(c: Context): IntArray? =
        c.getSharedPreferences("s", Context.MODE_PRIVATE).getString("marker", null)
            ?.split(",")?.mapNotNull { it.toIntOrNull() }?.toIntArray()?.takeIf { it.size == W * H }
}
