package org.isoron.uhabits.activities.habits.list.views

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

private val CORAL = Color.rgb(255, 138, 128)
private val DARK = Color.rgb(34, 34, 34)

private fun brush(color: Int, alpha: Int = 255, stroke: Float = 0f) =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.alpha = alpha
        if (stroke > 0f) {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }

/** A solid circle in the habit's colour with a dark tick. */
fun drawDoneMark(canvas: Canvas, color: Int, x: Float, y: Float, em: Float) {
    canvas.drawCircle(x, y, em * 1.05f, brush(color))
    val tick = Path().apply {
        moveTo(x - em * 0.5f, y)
        lineTo(x - em * 0.12f, y + em * 0.38f)
        lineTo(x + em * 0.55f, y - em * 0.38f)
    }
    canvas.drawPath(tick, brush(DARK, stroke = em * 0.24f))
}

/** A coral cross inside a faint circle. */
fun drawMissedMark(canvas: Canvas, x: Float, y: Float, em: Float) {
    canvas.drawCircle(x, y, em * 1.05f, brush(CORAL, alpha = 46))
    val d = em * 0.38f
    val line = brush(CORAL, stroke = em * 0.2f)
    canvas.drawLine(x - d, y - d, x + d, y + d, line)
    canvas.drawLine(x - d, y + d, x + d, y - d, line)
}

/** A rounded background for numbers, outlined once the target is met. */
fun drawPill(canvas: Canvas, color: Int, full: Boolean, x: Float, y: Float, em: Float) {
    val box = RectF(x - em * 1.6f, y - em * 0.85f, x + em * 1.6f, y + em * 0.6f)
    canvas.drawRoundRect(box, em * 0.7f, em * 0.7f, brush(color, alpha = 40))
    if (full) canvas.drawRoundRect(box, em * 0.7f, em * 0.7f, brush(color, stroke = em * 0.1f))
}
