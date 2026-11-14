package com.example.ulartangga

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** Dadu bergambar titik-titik. Atur [value] (1..6) untuk mengganti sisi yang tampil. */
class DiceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var value: Int = 1
        set(newValue) {
            field = newValue.coerceIn(1, 6)
            contentDescription = context.getString(R.string.dice_description, field)
            invalidate()
        }

    /** Warna tepi dadu (warna pemain yang sedang giliran). */
    var accent: Int = Color.parseColor("#546E7A")
        set(newValue) {
            field = newValue
            invalidate()
        }

    private val density = resources.displayMetrics.density

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f * density
    }
    private val pipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#263238")
    }
    private val rect = RectF()

    init {
        contentDescription = context.getString(R.string.dice_description, value)
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        val inset = borderPaint.strokeWidth / 2f
        rect.set(inset, inset, size - inset, size - inset)
        val radius = size * 0.18f

        borderPaint.color = accent
        canvas.drawRoundRect(rect, radius, radius, facePaint)
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val pipRadius = size * 0.085f
        for (index in PIPS.getValue(value)) {
            val col = index % 3
            val row = index / 3
            canvas.drawCircle(size * (0.25f + 0.25f * col), size * (0.25f + 0.25f * row), pipRadius, pipPaint)
        }
    }

    private companion object {
        // Posisi titik pada grid 3x3 (0 = kiri atas, 8 = kanan bawah).
        val PIPS: Map<Int, List<Int>> = mapOf(
            1 to listOf(4),
            2 to listOf(0, 8),
            3 to listOf(0, 4, 8),
            4 to listOf(0, 2, 6, 8),
            5 to listOf(0, 2, 4, 6, 8),
            6 to listOf(0, 2, 3, 5, 6, 8),
        )
    }
}
