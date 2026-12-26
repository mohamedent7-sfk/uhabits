package org.isoron.uhabits.activities.habits.list.views

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import org.isoron.uhabits.core.ui.screens.habits.list.CellExtra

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

/** The colour of each prayer time, used for "done at another time". */
fun timeColor(time: String): Int = when (time) {
    "Sobh" -> Color.rgb(255, 204, 128)
    "Duhr" -> Color.rgb(244, 143, 177)
    "Asr" -> Color.rgb(105, 240, 174)
    "Maghrib" -> Color.rgb(100, 181, 246)
    else -> Color.rgb(206, 147, 216)
}

private fun words(color: Int, size: Float) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color
    textSize = size
    textAlign = Paint.Align.CENTER
}

private fun line(canvas: Canvas, text: String, x: Float, y: Float, max: Float, paint: TextPaint) {
    val fitted = TextUtils.ellipsize(text, paint, max, TextUtils.TruncateAt.END).toString()
    canvas.drawText(fitted, x, y, paint)
}

fun drawTag(canvas: Canvas, time: String, width: Float, height: Float, em: Float) {
    line(canvas, "@$time", width / 2f, height * 0.9f, width, words(timeColor(time), em * 0.65f))
}

/** A dashed circle with a tick in the other time's colour, tagged underneath. */
fun drawDoneElsewhere(canvas: Canvas, time: String, width: Float, height: Float, em: Float) {
    val color = timeColor(time)
    val x = width / 2f
    val y = height * 0.4f
    val ring = brush(color, stroke = em * 0.14f)
    ring.pathEffect = DashPathEffect(floatArrayOf(em * 0.35f, em * 0.25f), 0f)
    canvas.drawCircle(x, y, em * 0.85f, ring)
    val tick = Path().apply {
        moveTo(x - em * 0.4f, y)
        lineTo(x - em * 0.1f, y + em * 0.3f)
        lineTo(x + em * 0.44f, y - em * 0.3f)
    }
    canvas.drawPath(tick, brush(color, stroke = em * 0.2f))
    drawTag(canvas, time, width, height, em)
}

/** The cause under a day, with a yellow badge when it repeats this week. */
fun drawCause(
    canvas: Canvas,
    extra: CellExtra,
    width: Float,
    height: Float,
    em: Float,
    centred: Boolean = false
) {
    val paint = words(Color.rgb(255, 193, 184), em * 0.68f)
    val max = width * 0.95f
    val y = if (centred) height * 0.45f else height * 0.8f
    val fits = paint.breakText(extra.cause, true, max, null)
    if (fits >= extra.cause.length) {
        canvas.drawText(extra.cause, width / 2f, y, paint)
    } else {
        val space = extra.cause.lastIndexOf(' ', fits)
        val cut = if (space > 0) space else fits
        line(canvas, extra.cause.substring(0, cut), width / 2f, y, max, paint)
        line(canvas, extra.cause.substring(cut).trim(), width / 2f, y + em * 0.75f, max, paint)
    }
    if (extra.repeat > 1) {
        val bx = width - em * 0.65f
        val by = em * 0.55f
        val box = RectF(bx - em * 0.6f, by - em * 0.42f, bx + em * 0.6f, by + em * 0.42f)
        canvas.drawRoundRect(box, em * 0.4f, em * 0.4f, brush(Color.rgb(255, 213, 79)))
        canvas.drawText("×${extra.repeat}", bx, by + em * 0.22f, words(DARK, em * 0.62f))
    }
}
