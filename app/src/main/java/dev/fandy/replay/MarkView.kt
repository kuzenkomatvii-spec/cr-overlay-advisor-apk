package dev.fandy.replay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.sin

/** Пульсирующее кольцо в точке, где стоит выложить карту. Координаты — доли экрана. */
class MarkView(c: Context) : View(c) {
    var fx = -1f; var fy = -1f
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 8f; color = Color.argb(230, 120, 220, 255) }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 120, 220, 255) }

    override fun onDraw(cv: Canvas) {
        if (fx !in 0f..1f || fy !in 0f..1f) return
        val t = (System.currentTimeMillis() % 1200) / 1200f
        val r = width * 0.07f * (1f + 0.25f * sin(t * 6.2832f))
        cv.drawCircle(fx * width, fy * height, r, fill)
        cv.drawCircle(fx * width, fy * height, r, ring)
        postInvalidateOnAnimation()
    }
}
