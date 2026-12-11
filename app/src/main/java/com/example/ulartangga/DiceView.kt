package com.example.ulartangga

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.View

/** Dadu bergambar titik-titik dengan animasi kocok singkat. */
class DiceView(context: Context) : View(context) {

    var value: Int = 1
        private set

    private val uiHandler = Handler(Looper.getMainLooper())
    private val rng = java.util.Random()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val dotPattern = mapOf(
        1 to intArrayOf(4),
        2 to intArrayOf(0, 8),
        3 to intArrayOf(0, 4, 8),
        4 to intArrayOf(0, 2, 6, 8),
        5 to intArrayOf(0, 2, 4, 6, 8),
        6 to intArrayOf(0, 2, 3, 5, 6, 8)
    )

    /** Kocok dadu, lalu tampilkan [result] dan panggil [onEnd]. */
    fun roll(result: Int, onEnd: () -> Unit) {
        var frames = 0
        val step = object : Runnable {
            override fun run() {
                frames++
                if (frames < 12) {
                    value = rng.nextInt(6) + 1
                    rotation = (rng.nextFloat() - 0.5f) * 40f
                    invalidate()
                    uiHandler.postDelayed(this, 60)
                } else {
                    value = result
                    rotation = 0f
                    invalidate()
                    onEnd()
                }
            }
        }
        uiHandler.post(step)
    }

    override fun onDetachedFromWindow() {
        uiHandler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = w * 0.06f
        val radius = w * 0.18f

        paint.style = Paint.Style.FILL
        paint.color = Color.argb(90, 0, 0, 0)
        canvas.drawRoundRect(RectF(pad + w * 0.03f, pad + h * 0.05f, w - pad + w * 0.03f, h - pad + h * 0.05f), radius, radius, paint)

        paint.color = Color.WHITE
        val face = RectF(pad, pad, w - pad, h - pad)
        canvas.drawRoundRect(face, radius, radius, paint)

        paint.style = Paint.Style.STROKE
        paint.color = Color.parseColor("#BDBDBD")
        paint.strokeWidth = w * 0.02f
        canvas.drawRoundRect(face, radius, radius, paint)

        paint.style = Paint.Style.FILL
        paint.color = if (value == 6) Color.parseColor("#E53935") else Color.parseColor("#263238")
        val dotR = w * 0.075f
        for (slot in dotPattern[value] ?: intArrayOf(4)) {
            val col = slot % 3
            val row = slot / 3
            val x = face.left + face.width() * (0.25f + 0.25f * col)
            val y = face.top + face.height() * (0.25f + 0.25f * row)
            canvas.drawCircle(x, y, dotR, paint)
        }
    }
}
