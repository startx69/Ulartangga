package com.example.ulartangga

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Papan 10x10 + area start di bawahnya. Semua digambar dengan Canvas:
 * kotak, ular, tangga, dan bidak berbentuk pion (bukan sekadar titik).
 */
class BoardView(context: Context) : View(context) {

    companion object {
        val PLAYER_COLORS = intArrayOf(
            Color.parseColor("#E53935"), // merah
            Color.parseColor("#1E88E5"), // biru
            Color.parseColor("#43A047"), // hijau
            Color.parseColor("#FB8C00")  // oranye
        )
        private val SNAKE_COLORS = arrayOf(
            intArrayOf(Color.parseColor("#2E7D32"), Color.parseColor("#81C784")),
            intArrayOf(Color.parseColor("#6A1B9A"), Color.parseColor("#CE93D8")),
            intArrayOf(Color.parseColor("#C62828"), Color.parseColor("#EF9A9A")),
            intArrayOf(Color.parseColor("#00838F"), Color.parseColor("#80DEEA"))
        )
        private const val STRIP = 1.15f // tinggi area start, dalam satuan kotak
    }

    /** Posisi tiap pemain: 0 = belum mulai (di area start), 1..100 = nomor kotak. */
    var positions: IntArray = IntArray(2)
        private set

    var playerCount: Int = 2
        private set

    /** Kotak yang punya teks hukuman (untuk menampilkan penanda "!"). */
    var punishmentCells: Set<Int> = emptySet()
        set(value) {
            field = value
            invalidate()
        }

    var onCellTap: ((Int) -> Unit)? = null
    var onCellLongPress: ((Int) -> Unit)? = null

    private var cs = 0f // ukuran satu kotak
    private var animPlayer = -1
    private var animX = 0f
    private var animY = 0f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    fun setPlayers(count: Int) {
        playerCount = count.coerceIn(2, 4)
        positions = IntArray(playerCount)
        invalidate()
    }

    // ------------------------------------------------------------------ ukuran

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        cs = width / 10f
        setMeasuredDimension(width, (cs * (10 + STRIP)).roundToInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        cs = w / 10f
    }

    // ------------------------------------------------------------------ koordinat

    private fun cellCenter(n: Int): PointF {
        val idx = n - 1
        val row = idx / 10
        val c = idx % 10
        val col = if (row % 2 == 0) c else 9 - c
        return PointF(col * cs + cs / 2f, (9 - row) * cs + cs / 2f)
    }

    private fun startCenter(player: Int): PointF =
        PointF(width * (player + 0.5f) / playerCount, 10 * cs + cs * STRIP / 2f + cs * 0.1f)

    private fun sharingCount(cell: Int): Int = (0 until playerCount).count { positions[it] == cell }

    private fun pawnPoint(player: Int, cell: Int): PointF {
        if (cell == 0) return startCenter(player)
        val c = cellCenter(cell)
        val sharing = (0 until playerCount).filter { positions[it] == cell }
        if (sharing.size > 1) {
            val slot = max(0, sharing.indexOf(player))
            c.x += ((slot % 2) - 0.5f) * cs * 0.42f
            c.y += ((slot / 2) - 0.25f) * cs * 0.22f
        }
        return c
    }

    private fun cellAt(x: Float, y: Float): Int? {
        if (cs <= 0f || y >= 10 * cs || y < 0f) return null
        val col = (x / cs).toInt().coerceIn(0, 9)
        val rowTop = (y / cs).toInt().coerceIn(0, 9)
        val rowBottom = 9 - rowTop
        return rowBottom * 10 + (if (rowBottom % 2 == 0) col + 1 else 10 - col)
    }

    // ------------------------------------------------------------------ sentuhan

    private val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            cellAt(e.x, e.y)?.let { onCellTap?.invoke(it) }
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            cellAt(e.x, e.y)?.let { onCellLongPress?.invoke(it) }
        }
    })

    override fun onTouchEvent(event: MotionEvent): Boolean = detector.onTouchEvent(event)

    // ------------------------------------------------------------------ animasi

    /**
     * Gerakkan bidak melewati [cells] satu per satu. [hop] = true untuk lompatan kecil
     * antar kotak, false untuk meluncur (tangga / ular).
     */
    fun animateMove(player: Int, cells: List<Int>, stepMs: Long, hop: Boolean, onEnd: () -> Unit) {
        var i = 0
        fun step() {
            if (i >= cells.size) {
                animPlayer = -1
                invalidate()
                onEnd()
                return
            }
            val target = cells[i]
            val from = pawnPoint(player, positions[player])
            val to = cellCenter(target)
            val animator = ValueAnimator.ofFloat(0f, 1f)
            animator.duration = stepMs
            animator.interpolator = AccelerateDecelerateInterpolator()
            animator.addUpdateListener {
                val t = it.animatedValue as Float
                animPlayer = player
                animX = from.x + (to.x - from.x) * t
                animY = from.y + (to.y - from.y) * t -
                    (if (hop) sin(t * PI.toFloat()) * cs * 0.3f else 0f)
                invalidate()
            }
            animator.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    positions[player] = target
                    animPlayer = -1
                    i++
                    step()
                }
            })
            animator.start()
        }
        step()
    }

    // ------------------------------------------------------------------ gambar

    override fun onDraw(canvas: Canvas) {
        if (cs <= 0f) cs = width / 10f
        drawFrame(canvas)
        drawCells(canvas)
        drawLadders(canvas)
        drawSnakes(canvas)
        drawPawns(canvas)
    }

    private fun drawFrame(canvas: Canvas) {
        // area start (di bawah papan)
        fill.shader = null
        fill.color = Color.parseColor("#FFF8E1")
        val tray = RectF(cs * 0.1f, 10 * cs + cs * 0.12f, width - cs * 0.1f, height - cs * 0.04f)
        canvas.drawRoundRect(tray, cs * 0.3f, cs * 0.3f, fill)
        text.color = Color.parseColor("#8D6E63")
        text.textSize = cs * 0.2f
        canvas.drawText("AREA START  -  butuh dadu 6 untuk keluar", width / 2f, 10 * cs + cs * 0.38f, text)
    }

    private fun drawCells(canvas: Canvas) {
        val gridStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#BCAAA4")
            strokeWidth = max(1f, cs * 0.02f)
        }
        for (n in 1..100) {
            val c = cellCenter(n)
            val rect = RectF(c.x - cs / 2, c.y - cs / 2, c.x + cs / 2, c.y + cs / 2)
            val idx = n - 1
            val row = idx / 10
            val colInRow = idx % 10
            val col = if (row % 2 == 0) colInRow else 9 - colInRow
            fill.color = when {
                n == 100 -> Color.parseColor("#FFD54F")
                BoardConfig.isLadderCell(n) -> Color.parseColor("#C8E6C9")
                BoardConfig.isSnakeCell(n) -> Color.parseColor("#FFCDD2")
                (row + col) % 2 == 0 -> Color.parseColor("#FFF3E0")
                else -> Color.parseColor("#FFE0B2")
            }
            canvas.drawRect(rect, fill)
            canvas.drawRect(rect, gridStroke)

            text.color = Color.parseColor("#5D4037")
            text.textSize = cs * 0.26f
            text.textAlign = Paint.Align.LEFT
            canvas.drawText(n.toString(), rect.left + cs * 0.07f, rect.top + cs * 0.3f, text)
            text.textAlign = Paint.Align.CENTER

            if (n == 100) {
                text.textSize = cs * 0.2f
                canvas.drawText("FINISH", c.x, c.y + cs * 0.3f, text)
            }

            if (n in punishmentCells) {
                fill.color = Color.parseColor("#E65100")
                canvas.drawCircle(rect.right - cs * 0.17f, rect.bottom - cs * 0.17f, cs * 0.13f, fill)
                text.color = Color.WHITE
                text.textSize = cs * 0.2f
                canvas.drawText("!", rect.right - cs * 0.17f, rect.bottom - cs * 0.1f, text)
            }
        }
    }

    private fun drawLadders(canvas: Canvas) {
        for ((a, b) in BoardConfig.ladders) {
            val pa = cellCenter(a)
            val pb = cellCenter(b)
            val dx = pb.x - pa.x
            val dy = pb.y - pa.y
            val len = sqrt(dx * dx + dy * dy)
            val ux = dx / len
            val uy = dy / len
            val px = -uy
            val py = ux
            val off = cs * 0.15f

            stroke.shader = null
            stroke.color = Color.parseColor("#8D5A2B")
            stroke.strokeWidth = cs * 0.075f
            canvas.drawLine(pa.x + px * off, pa.y + py * off, pb.x + px * off, pb.y + py * off, stroke)
            canvas.drawLine(pa.x - px * off, pa.y - py * off, pb.x - px * off, pb.y - py * off, stroke)

            stroke.color = Color.parseColor("#B8844A")
            stroke.strokeWidth = cs * 0.055f
            val rungs = max(2, (len / (cs * 0.32f)).toInt())
            for (k in 1 until rungs) {
                val f = len * k / rungs
                val cx = pa.x + ux * f
                val cy = pa.y + uy * f
                canvas.drawLine(cx + px * off, cy + py * off, cx - px * off, cy - py * off, stroke)
            }
        }
    }

    private fun drawSnakes(canvas: Canvas) {
        var index = 0
        for ((head, tail) in BoardConfig.snakes) {
            val colors = SNAKE_COLORS[index % SNAKE_COLORS.size]
            index++
            val ph = cellCenter(head)
            val pt = cellCenter(tail)
            val dx = pt.x - ph.x
            val dy = pt.y - ph.y
            val len = sqrt(dx * dx + dy * dy)
            val ux = dx / len
            val uy = dy / len
            val px = -uy
            val py = ux
            val waves = max(2, (len / (cs * 1.8f)).roundToInt())
            val amp = cs * 0.33f
            val samples = 56

            val xs = FloatArray(samples + 1)
            val ys = FloatArray(samples + 1)
            for (j in 0..samples) {
                val t = j / samples.toFloat()
                val lateral = sin(t * PI.toFloat() * waves) * amp
                xs[j] = ph.x + dx * t + px * lateral
                ys[j] = ph.y + dy * t + py * lateral
            }

            // badan (dari ekor ke kepala supaya kepala di atas)
            for (j in samples downTo 0) {
                val t = j / samples.toFloat()
                val r = cs * (0.17f - 0.12f * t)
                fill.color = if ((j / 4) % 2 == 0) colors[0] else colors[1]
                canvas.drawCircle(xs[j], ys[j], r, fill)
            }

            // kepala
            val hx = xs[0]
            val hy = ys[0]
            var fx = xs[0] - xs[2]
            var fy = ys[0] - ys[2]
            val fl = sqrt(fx * fx + fy * fy).let { if (it == 0f) 1f else it }
            fx /= fl
            fy /= fl
            val fpx = -fy
            val fpy = fx

            fill.color = colors[0]
            canvas.drawCircle(hx + fx * cs * 0.03f, hy + fy * cs * 0.03f, cs * 0.21f, fill)

            // lidah
            stroke.color = Color.parseColor("#D50000")
            stroke.strokeWidth = cs * 0.03f
            val tx = hx + fx * cs * 0.2f
            val ty = hy + fy * cs * 0.2f
            val ex = hx + fx * cs * 0.33f
            val ey = hy + fy * cs * 0.33f
            canvas.drawLine(tx, ty, ex, ey, stroke)
            canvas.drawLine(ex, ey, ex + fx * cs * 0.05f + fpx * cs * 0.05f, ey + fy * cs * 0.05f + fpy * cs * 0.05f, stroke)
            canvas.drawLine(ex, ey, ex + fx * cs * 0.05f - fpx * cs * 0.05f, ey + fy * cs * 0.05f - fpy * cs * 0.05f, stroke)

            // mata
            for (side in intArrayOf(-1, 1)) {
                val ex1 = hx + fx * cs * 0.07f + fpx * cs * 0.09f * side
                val ey1 = hy + fy * cs * 0.07f + fpy * cs * 0.09f * side
                fill.color = Color.WHITE
                canvas.drawCircle(ex1, ey1, cs * 0.06f, fill)
                fill.color = Color.BLACK
                canvas.drawCircle(ex1 + fx * cs * 0.015f, ey1 + fy * cs * 0.015f, cs * 0.03f, fill)
            }
        }
    }

    private fun drawPawns(canvas: Canvas) {
        for (p in 0 until playerCount) {
            if (p == animPlayer) continue
            val pt = pawnPoint(p, positions[p])
            val size = if (positions[p] != 0 && sharingCount(positions[p]) > 1) cs * 0.62f else cs * 0.82f
            drawPawn(canvas, pt.x, pt.y, size, PLAYER_COLORS[p], p + 1)
        }
        if (animPlayer in 0 until playerCount) {
            drawPawn(canvas, animX, animY, cs * 0.82f, PLAYER_COLORS[animPlayer], animPlayer + 1)
        }
    }

    /** Bidak berbentuk pion: bayangan, badan meruncing, kepala bulat berkilau, nomor pemain. */
    private fun drawPawn(canvas: Canvas, cx: Float, cy: Float, size: Float, color: Int, number: Int) {
        val r = size / 2f
        val dark = darken(color)
        val light = lighten(color)

        // bayangan
        fill.shader = null
        fill.color = Color.argb(70, 0, 0, 0)
        canvas.drawOval(RectF(cx - r * 0.95f, cy + r * 0.72f, cx + r * 0.95f, cy + r * 1.08f), fill)

        // badan
        val body = Path().apply {
            moveTo(cx - r * 0.85f, cy + r * 0.88f)
            quadTo(cx - r * 0.55f, cy - r * 0.05f, cx - r * 0.25f, cy - r * 0.2f)
            lineTo(cx + r * 0.25f, cy - r * 0.2f)
            quadTo(cx + r * 0.55f, cy - r * 0.05f, cx + r * 0.85f, cy + r * 0.88f)
            close()
        }
        fill.shader = LinearGradient(cx - r, cy, cx + r, cy, light, dark, Shader.TileMode.CLAMP)
        canvas.drawPath(body, fill)
        stroke.shader = null
        stroke.color = dark
        stroke.strokeWidth = max(1.5f, r * 0.08f)
        canvas.drawPath(body, stroke)

        // kepala
        val hy = cy - r * 0.55f
        fill.shader = RadialGradient(
            cx - r * 0.15f, hy - r * 0.15f, r * 0.6f, light, color, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, hy, r * 0.46f, fill)
        canvas.drawCircle(cx, hy, r * 0.46f, stroke)
        fill.shader = null
        fill.color = Color.argb(170, 255, 255, 255)
        canvas.drawCircle(cx - r * 0.16f, hy - r * 0.16f, r * 0.12f, fill)

        // nomor pemain di badan
        text.color = Color.WHITE
        text.textSize = r * 0.62f
        canvas.drawText(number.toString(), cx, cy + r * 0.58f, text)
    }

    private fun darken(c: Int): Int = Color.rgb(
        (Color.red(c) * 0.65f).toInt(), (Color.green(c) * 0.65f).toInt(), (Color.blue(c) * 0.65f).toInt()
    )

    private fun lighten(c: Int): Int = Color.rgb(
        (Color.red(c) + (255 - Color.red(c)) * 0.45f).toInt(),
        (Color.green(c) + (255 - Color.green(c)) * 0.45f).toInt(),
        (Color.blue(c) + (255 - Color.blue(c)) * 0.45f).toInt()
    )
}
