package com.example.ulartangga

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Papan 10x10 yang digambar dengan Canvas: kotak bernomor, tangga, ular, dan pion
 * yang bisa dianimasikan. Di bawah papan ada area kecil "MULAI" untuk pion yang belum masuk.
 */
class BoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /** Pemain yang sedang giliran (pionnya digambar sedikit lebih besar). */
    var activePlayer: Int = 0
        set(value) {
            field = value
            invalidate()
        }

    /** Kotak yang punya hukuman; diberi titik merah kecil. */
    var punishmentSquares: Set<Int> = emptySet()
        set(value) {
            field = value
            invalidate()
        }

    private var playerCount = 2
    private val shownPos = IntArray(MAX_PLAYERS)
    private val pawnPoint = Array(MAX_PLAYERS) { PointF() }
    private var cell = 0f
    private var band = 0f
    private var animator: Animator? = null

    private val tmpA = PointF()
    private val tmpB = PointF()
    private val path = Path()
    private val dp = resources.displayMetrics.density
    private val startLabel = context.getString(R.string.start_label)

    private fun fill(hex: String) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor(hex)
    }

    private fun stroke(hex: String) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor(hex)
    }

    private val lightCell = fill("#FFF3C4")
    private val darkCell = fill("#FFE08A")
    private val finishCell = fill("#A5D6A7")
    private val startBand = fill("#E8F5E9")
    private val gridPaint = stroke("#D7B96B").apply { strokeWidth = dp }
    private val numberPaint = fill("#8D6E63").apply { typeface = Typeface.DEFAULT_BOLD }
    private val startPaint = fill("#66BB6A").apply { typeface = Typeface.DEFAULT_BOLD }
    private val dotPaint = fill("#D32F2F")

    private val ladderRail = stroke("#8D5524")
    private val ladderRung = stroke("#A9703A")

    private val snakeOutline = stroke("#37474F")
    private val snakeBody = stroke("#43A047")
    private val headOutline = fill("#37474F")
    private val headFill = fill("#43A047")
    private val eyeWhite = fill("#FFFFFF")
    private val eyeBlack = fill("#101010")
    private val tongue = stroke("#E53935")

    private val pawnShadow = fill("#40000000")
    private val pawnFill = fill("#E53935")
    private val pawnStroke = stroke("#FFFFFF").apply { strokeWidth = 2f * dp }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        var side = w.toFloat()
        if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED) {
            side = min(side, h / HEIGHT_FACTOR)
        }
        val sideInt = side.toInt()
        setMeasuredDimension(sideInt, (sideInt * HEIGHT_FACTOR).toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cell = w / 10f
        band = h - w.toFloat()
        numberPaint.textSize = cell * 0.22f
        startPaint.textSize = cell * 0.26f
        ladderRail.strokeWidth = cell * 0.07f
        ladderRung.strokeWidth = cell * 0.05f
        snakeOutline.strokeWidth = cell * 0.2f
        snakeBody.strokeWidth = cell * 0.13f
        tongue.strokeWidth = cell * 0.03f
        if (animator == null) syncPawns()
    }

    fun setPlayerCount(count: Int) {
        playerCount = count.coerceIn(2, MAX_PLAYERS)
        reset()
    }

    /** Mengembalikan semua pion ke area MULAI. */
    fun reset() {
        cancelAnimation()
        shownPos.fill(0)
        syncPawns()
        invalidate()
    }

    /**
     * Menjalankan pion sesuai [result]: berjalan kotak demi kotak, lalu meluncur jika
     * mendarat di ular/tangga. [onEnd] dipanggil setelah semua animasi selesai.
     */
    fun animateMove(result: MoveResult, onEnd: () -> Unit) {
        cancelAnimation()
        if (result.path.isEmpty()) {
            onEnd()
            return
        }

        val player = result.player
        val points = ArrayList<PointF>()
        points.add(centerOf(result.from, PointF()))
        for (square in result.path) points.add(centerOf(square, PointF()))
        val lastIndex = points.size - 1

        val walk = ValueAnimator.ofFloat(0f, lastIndex.toFloat()).apply {
            duration = lastIndex * STEP_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                val v = it.animatedValue as Float
                val i = min(v.toInt(), lastIndex - 1)
                val f = v - i
                val a = points[i]
                val b = points[i + 1]
                pawnPoint[player].set(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
                invalidate()
            }
        }

        start(walk) {
            shownPos[player] = result.path.last()
            val jump = result.jump
            if (jump == null) {
                animator = null
                onEnd()
            } else {
                val from = PointF(points[lastIndex].x, points[lastIndex].y)
                val to = centerOf(jump.to, PointF())
                val slide = ValueAnimator.ofFloat(0f, 1f).apply {
                    startDelay = JUMP_DELAY_MS
                    duration = JUMP_MS
                    interpolator = AccelerateDecelerateInterpolator()
                    addUpdateListener {
                        val f = it.animatedValue as Float
                        pawnPoint[player].set(from.x + (to.x - from.x) * f, from.y + (to.y - from.y) * f)
                        invalidate()
                    }
                }
                start(slide) {
                    shownPos[player] = jump.to
                    animator = null
                    onEnd()
                }
            }
        }
    }

    private fun start(anim: ValueAnimator, onEnd: () -> Unit) {
        anim.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                onEnd()
            }
        })
        animator = anim
        anim.start()
    }

    private fun cancelAnimation() {
        animator?.let {
            it.removeAllListeners()
            it.cancel()
        }
        animator = null
    }

    override fun onDetachedFromWindow() {
        cancelAnimation()
        super.onDetachedFromWindow()
    }

    private fun syncPawns() {
        for (i in 0 until MAX_PLAYERS) centerOf(shownPos[i], pawnPoint[i])
    }

    /** Titik tengah [square] (0 = area MULAI) disimpan ke [out]. */
    private fun centerOf(square: Int, out: PointF): PointF {
        if (square <= 0) {
            out.set(cell * 0.5f, cell * 10f + band / 2f)
            return out
        }
        val idx = square - 1
        val row = idx / 10
        var col = idx % 10
        if (row % 2 == 1) col = 9 - col
        out.set(col * cell + cell / 2f, (9 - row) * cell + cell / 2f)
        return out
    }

    override fun onDraw(canvas: Canvas) {
        if (cell <= 0f) return
        drawSquares(canvas)
        drawStartBand(canvas)
        for ((foot, top) in GameEngine.LADDERS) drawLadder(canvas, foot, top)
        GameEngine.SNAKES.entries.forEachIndexed { index, entry ->
            drawSnake(canvas, entry.key, entry.value, index)
        }
        drawPawns(canvas)
    }

    private fun drawSquares(canvas: Canvas) {
        for (n in 1..GameEngine.BOARD_SIZE) {
            val c = centerOf(n, tmpA)
            val left = c.x - cell / 2f
            val top = c.y - cell / 2f
            val idx = n - 1
            val row = idx / 10
            var col = idx % 10
            if (row % 2 == 1) col = 9 - col
            val paint = when {
                n == GameEngine.BOARD_SIZE -> finishCell
                (row + col) % 2 == 0 -> lightCell
                else -> darkCell
            }
            canvas.drawRect(left, top, left + cell, top + cell, paint)
            canvas.drawRect(left, top, left + cell, top + cell, gridPaint)
            canvas.drawText(n.toString(), left + cell * 0.07f, top + cell * 0.27f, numberPaint)
            if (n in punishmentSquares) {
                canvas.drawCircle(left + cell * 0.86f, top + cell * 0.16f, cell * 0.07f, dotPaint)
            }
        }
    }

    private fun drawStartBand(canvas: Canvas) {
        val top = cell * 10f
        canvas.drawRect(0f, top, width.toFloat(), height.toFloat(), startBand)
        canvas.drawText(startLabel, cell * 1.15f, top + band * 0.62f, startPaint)
    }

    private fun drawLadder(canvas: Canvas, foot: Int, top: Int) {
        val a = centerOf(foot, tmpA)
        val b = centerOf(top, tmpB)
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx, dy)
        if (len == 0f) return
        val px = -dy / len * cell * 0.13f
        val py = dx / len * cell * 0.13f

        canvas.drawLine(a.x + px, a.y + py, b.x + px, b.y + py, ladderRail)
        canvas.drawLine(a.x - px, a.y - py, b.x - px, b.y - py, ladderRail)

        val steps = max(2, (len / (cell * 0.4f)).toInt())
        for (i in 1 until steps) {
            val t = i / steps.toFloat()
            val cx = a.x + dx * t
            val cy = a.y + dy * t
            canvas.drawLine(cx + px, cy + py, cx - px, cy - py, ladderRung)
        }
    }

    private fun drawSnake(canvas: Canvas, head: Int, tail: Int, index: Int) {
        val h = centerOf(head, tmpA)
        val t = centerOf(tail, tmpB)
        val dx = t.x - h.x
        val dy = t.y - h.y
        val len = hypot(dx, dy)
        if (len == 0f) return
        val ux = dx / len
        val uy = dy / len
        val nx = -uy
        val ny = ux

        val waves = max(1, (len / (cell * 2.5f)).roundToInt())
        val segments = 48
        path.reset()
        for (i in 0..segments) {
            val f = i / segments.toFloat()
            val amplitude = cell * 0.3f * sin(PI * f).toFloat()
            val offset = amplitude * sin(2.0 * PI * waves * f).toFloat()
            val x = h.x + dx * f + nx * offset
            val y = h.y + dy * f + ny * offset
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        val color = SNAKE_COLORS[index % SNAKE_COLORS.size]
        snakeBody.color = color
        headFill.color = color
        canvas.drawPath(path, snakeOutline)
        canvas.drawPath(path, snakeBody)

        // Kepala: menghadap menjauhi badan (dari ekor ke kepala).
        val hr = cell * 0.17f
        val fx = -ux
        val fy = -uy
        canvas.drawLine(h.x + fx * hr, h.y + fy * hr, h.x + fx * hr * 1.9f, h.y + fy * hr * 1.9f, tongue)
        canvas.drawCircle(h.x, h.y, hr + dp, headOutline)
        canvas.drawCircle(h.x, h.y, hr, headFill)
        for (side in intArrayOf(-1, 1)) {
            val ex = h.x + fx * hr * 0.35f + nx * hr * 0.5f * side
            val ey = h.y + fy * hr * 0.35f + ny * hr * 0.5f * side
            canvas.drawCircle(ex, ey, hr * 0.3f, eyeWhite)
            canvas.drawCircle(ex, ey, hr * 0.15f, eyeBlack)
        }
    }

    private fun drawPawns(canvas: Canvas) {
        // Pion pemain aktif digambar paling akhir supaya selalu terlihat di atas.
        val order = (0 until playerCount).sortedBy { if (it == activePlayer) 1 else 0 }
        for (i in order) {
            val p = pawnPoint[i]
            val cx = p.x + (i % 2 - 0.5f) * cell * 0.3f
            val cy = p.y + (i / 2 - 0.5f) * cell * 0.3f
            val r = cell * (if (i == activePlayer) 0.17f else 0.14f)
            canvas.drawCircle(cx, cy + dp, r, pawnShadow)
            pawnFill.color = PlayerStyle.COLORS[i]
            canvas.drawCircle(cx, cy, r, pawnFill)
            canvas.drawCircle(cx, cy, r, pawnStroke)
        }
    }

    private companion object {
        const val MAX_PLAYERS = 4
        const val HEIGHT_FACTOR = 1.075f
        const val STEP_MS = 230L
        const val JUMP_DELAY_MS = 250L
        const val JUMP_MS = 650L

        val SNAKE_COLORS = intArrayOf(
            Color.parseColor("#43A047"),
            Color.parseColor("#8E24AA"),
            Color.parseColor("#00897B"),
            Color.parseColor("#F4511E"),
        )
    }
}
