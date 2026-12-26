package com.example.trianguloflotante

import android.content.Context
import android.graphics.*
import android.util.DisplayMetrics
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class TriangleFrameOverlayView(context: Context) : View(context) {

    enum class UnitMode(val label: String) {
        MM("mm"),
        CM("cm"),
        M("m")
    }

    private var sharedVertex: PointF? = null
    private var sideAEnd: PointF? = null
    private var sideBEnd: PointF? = null

    private var activeDragTarget = DragTarget.NONE
    private val touchRadius = 65f

    var scaleFactor: Double = 1.0
        set(value) {
            field = value.coerceAtLeast(0.01)
            invalidate()
        }

    var unitMode: UnitMode = UnitMode.CM
        set(value) {
            field = value
            invalidate()
        }

    private enum class DragTarget { NONE, SHARED, SIDE_A, SIDE_B }

    private val metrics: DisplayMetrics = resources.displayMetrics
    private val xDpi = metrics.xdpi
    private val yDpi = metrics.ydpi

    private val frameBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFB300")
        strokeWidth = 6f
        style = Paint.Style.STROKE
    }

    private val frameBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3310141A")
        style = Paint.Style.FILL
    }

    private val sideAPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFB300")
        strokeWidth = 7f
        style = Paint.Style.STROKE
    }

    private val sideBPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        strokeWidth = 7f
        style = Paint.Style.STROKE
    }

    private val autoClosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#AEEA00")
        strokeWidth = 6f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#28FFB300")
        style = Paint.Style.FILL
    }

    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val textBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D9000000")
        style = Paint.Style.FILL
    }

    fun clearPoints() {
        sharedVertex = null
        sideAEnd = null
        sideBEnd = null
        activeDragTarget = DragTarget.NONE
        invalidate()
    }

    fun clampAllPointsToBounds() {
        val maxX = max(0f, width.toFloat())
        val maxY = max(0f, height.toFloat())
        sharedVertex?.let { it.x = it.x.coerceIn(0f, maxX); it.y = it.y.coerceIn(0f, maxY) }
        sideAEnd?.let { it.x = it.x.coerceIn(0f, maxX); it.y = it.y.coerceIn(0f, maxY) }
        sideBEnd?.let { it.x = it.x.coerceIn(0f, maxX); it.y = it.y.coerceIn(0f, maxY) }
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        clampAllPointsToBounds()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x.coerceIn(0f, width.toFloat())
        val y = event.y.coerceIn(0f, height.toFloat())

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                activeDragTarget = when {
                    sharedVertex != null && hypot(sharedVertex!!.x - x, sharedVertex!!.y - y) <= touchRadius -> DragTarget.SHARED
                    sideAEnd != null && hypot(sideAEnd!!.x - x, sideAEnd!!.y - y) <= touchRadius -> DragTarget.SIDE_A
                    sideBEnd != null && hypot(sideBEnd!!.x - x, sideBEnd!!.y - y) <= touchRadius -> DragTarget.SIDE_B
                    else -> DragTarget.NONE
                }

                if (activeDragTarget == DragTarget.NONE) {
                    when {
                        sharedVertex == null -> {
                            sharedVertex = PointF(x, y)
                            sideAEnd = PointF((x + 160f).coerceAtMost(width - 24f), y)
                        }
                        sideBEnd == null -> {
                            if (sideAEnd != null && hypot(sideAEnd!!.x - x, sideAEnd!!.y - y) < 110f) {
                                sideAEnd = PointF(x, y)
                                activeDragTarget = DragTarget.SIDE_A
                            } else {
                                sideBEnd = PointF(x, y)
                                activeDragTarget = DragTarget.SIDE_B
                            }
                        }
                        else -> {
                            sideBEnd = PointF(x, y)
                            activeDragTarget = DragTarget.SIDE_B
                        }
                    }
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                when (activeDragTarget) {
                    DragTarget.SHARED -> sharedVertex?.set(x, y)
                    DragTarget.SIDE_A -> sideAEnd?.set(x, y)
                    DragTarget.SIDE_B -> sideBEnd?.set(x, y)
                    DragTarget.NONE -> Unit
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activeDragTarget = DragTarget.NONE
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        canvas.drawRect(0f, 0f, w, h, frameBgPaint)
        canvas.drawRect(3f, 3f, w - 3f, h - 3f, frameBorderPaint)

        canvas.save()
        canvas.clipRect(6f, 6f, max(6f, w - 6f), max(6f, h - 6f))

        val p0 = sharedVertex
        if (p0 == null) {
            drawLabel(canvas, "Toque 1: vértice base dentro del cuadro", 20f, 54f)
            canvas.restore()
            return
        }

        val p1 = sideAEnd
        val p2 = sideBEnd

        if (p1 != null && p2 != null) {
            val path = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p0.x, p0.y)
                lineTo(p2.x, p2.y)
                close()
            }
            canvas.drawPath(path, fillPaint)
        }

        if (p1 != null) {
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, sideAPaint)
            val dA = scaledLength(p0, p1)
            drawLabel(canvas, "A: ${formatValue(dA)}", (p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
        }

        if (p2 != null) {
            canvas.drawLine(p0.x, p0.y, p2.x, p2.y, sideBPaint)
            val dB = scaledLength(p0, p2)
            drawLabel(canvas, "B: ${formatValue(dB)}", (p0.x + p2.x) / 2f, (p0.y + p2.y) / 2f)

            if (p1 != null) {
                canvas.drawLine(p1.x, p1.y, p2.x, p2.y, autoClosePaint)
                val dA = scaledLength(p0, p1)
                val dC = scaledLength(p1, p2)

                val valid = dA + dB > dC && dA + dC > dB && dB + dC > dA
                val s = (dA + dB + dC) / 2.0
                val area = sqrt(max(0.0, s * (s - dA) * (s - dB) * (s - dC)))

                drawLabel(canvas, "C: ${formatValue(dC)}", (p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                val tag = if (valid) "OK" else "REVISAR"
                drawLabel(
                    canvas,
                    "$tag | P:${formatValue(dA + dB + dC)} | Área:${formatArea(area)}",
                    18f,
                    54f
                )
            }
        } else if (p1 != null) {
            drawLabel(canvas, "Toque 2: segundo lado para cerrar", 20f, 54f)
        }

        listOfNotNull(p0, p1, p2).forEach { p ->
            canvas.drawCircle(p.x, p.y, 16f, pointPaint)
        }

        canvas.restore()
    }

    private fun scaledLength(p1: PointF, p2: PointF): Double {
        val dxMm = ((p2.x - p1.x) / xDpi) * 25.4
        val dyMm = ((p2.y - p1.y) / yDpi) * 25.4
        val mm = hypot(dxMm, dyMm) * scaleFactor
        return when (unitMode) {
            UnitMode.MM -> mm
            UnitMode.CM -> mm / 10.0
            UnitMode.M -> mm / 1000.0
        }
    }

    private fun formatValue(v: Double): String = String.format("%.2f %s", v, unitMode.label)

    private fun formatArea(a: Double): String = String.format("%.2f %s²", a, unitMode.label)

    private fun drawLabel(canvas: Canvas, text: String, x: Float, y: Float) {
        val bounds = Rect()
        textPaint.getTextBounds(text, 0, text.length, bounds)
        val pad = 10f
        val safeX = x.coerceIn(14f, max(14f, width - bounds.width() - 28f))
        val safeY = y.coerceIn(bounds.height() + 20f, max(bounds.height() + 20f, height - 16f))
        val rect = RectF(
            safeX - pad,
            safeY - bounds.height() - pad,
            safeX + bounds.width() + pad,
            safeY + pad
        )
        canvas.drawRoundRect(rect, 8f, 8f, textBgPaint)
        canvas.drawText(text, safeX, safeY, textPaint)
    }
}
