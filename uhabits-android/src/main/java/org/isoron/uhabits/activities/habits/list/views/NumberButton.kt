/*
 * Copyright (C) 2016-2025 Álinson Santos Xavier <git@axavier.org>
 *
 * This file is part of Loop Habit Tracker.
 *
 * Loop Habit Tracker is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * Loop Habit Tracker is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for
 * more details.
 *
 * You should have received a copy of the GNU General Public License along
 * with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package org.isoron.uhabits.activities.habits.list.views

import android.content.Context
import org.isoron.uhabits.core.ui.screens.habits.list.CellExtra
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.view.View
import android.view.View.OnClickListener
import android.view.View.OnLongClickListener
import me.tatarka.inject.annotations.Inject
import org.isoron.uhabits.R
import org.isoron.uhabits.core.models.Entry
import org.isoron.uhabits.core.preferences.Preferences
import org.isoron.uhabits.inject.ActivityContext
import org.isoron.uhabits.utils.InterfaceUtils.getDimension
import org.isoron.uhabits.utils.dim
import org.isoron.uhabits.utils.drawNotesIndicator
import org.isoron.uhabits.utils.getFontAwesome
import org.isoron.uhabits.utils.sres
import java.text.DecimalFormat

data class NumberButtonState(
    val color: Int,
    val value: Double,
    val completed: Boolean,
    val units: String,
    val notes: String
) {
    var extra = CellExtra()
    var exact: Boolean = false
    var isCause: Boolean = false
}

private fun CellExtra.isCauseOnly(state: NumberButtonState) = state.isCause && cause.isNotEmpty()

private val BOLD_TYPEFACE = Typeface.create("sans-serif-condensed", Typeface.BOLD)
private val NORMAL_TYPEFACE = Typeface.create("sans-serif-condensed", Typeface.NORMAL)

fun Double.toShortString(): String = when {
    this >= 1e9 -> String.format("%.1fG", this / 1e9)
    this >= 1e8 -> String.format("%.0fM", this / 1e6)
    this >= 1e7 -> String.format("%.1fM", this / 1e6)
    this >= 1e6 -> String.format("%.1fM", this / 1e6)
    this >= 1e5 -> String.format("%.0fk", this / 1e3)
    this >= 1e4 -> String.format("%.1fk", this / 1e3)
    this >= 1e3 -> String.format("%.1fk", this / 1e3)
    this >= 1e2 -> DecimalFormat("#").format(this)
    this >= 1e1 -> DecimalFormat("#.#").format(this)
    else -> DecimalFormat("#.##").format(this)
}

class NumberButtonView(
    @ActivityContext context: Context,
    val preferences: Preferences
) : View(context),
    OnClickListener,
    OnLongClickListener {

    private var state = NumberButtonState(0, 0.0, false, "", "")

    var onEdit: () -> Unit = { }

    private var drawer: Drawer = Drawer(context)

    fun setState(newState: NumberButtonState) {
        state = newState
        invalidate()
    }

    init {
        setOnClickListener(this)
        setOnLongClickListener(this)
    }

    override fun onClick(v: View) {
        onEdit()
    }

    override fun onLongClick(v: View): Boolean {
        onEdit()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawer.draw(canvas)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = getDimension(context, R.dimen.checkmarkWidth).toInt()
        val height = getDimension(context, R.dimen.checkmarkHeight).toInt()
        setMeasuredDimension(width, height)
    }

    private inner class Drawer(context: Context) {

        private val em: Float
        private val rect: RectF = RectF()

        private val lowContrast: Int
        private val mediumContrast: Int

        private val pNotesIndicator = Paint()

        private val paint = TextPaint().apply {
            typeface = getFontAwesome()
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        private val pUnit: TextPaint = TextPaint().apply {
            textSize = getDimension(context, R.dimen.smallerTextSize)
            typeface = NORMAL_TYPEFACE
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        private val pNumber: TextPaint = TextPaint().apply {
            textSize = dim(R.dimen.smallTextSize)
            typeface = BOLD_TYPEFACE
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        init {
            em = pNumber.measureText("m")
            lowContrast = sres.getColor(R.attr.contrast40)
            mediumContrast = sres.getColor(R.attr.contrast60)
        }

        fun draw(canvas: Canvas) {
            val activeColor = when {
                state.completed -> state.color
                state.value < 0.0 -> lowContrast
                else -> mediumContrast
            }

            var label: String
            val typeface: Typeface
            val textSize: Float

            when {
                state.value == Entry.SKIP.toDouble() / 1000 -> {
                    label = resources.getString(R.string.fa_skipped)
                    textSize = dim(R.dimen.smallTextSize)
                    typeface = getFontAwesome()
                }

                state.value >= 0 -> {
                    label = state.value.toShortString()
                    typeface = BOLD_TYPEFACE
                    textSize = dim(R.dimen.smallTextSize)
                }

                preferences.areQuestionMarksEnabled -> {
                    label = resources.getString(R.string.fa_question)
                    typeface = getFontAwesome()
                    textSize = dim(R.dimen.smallerTextSize)
                }

                else -> {
                    label = "0"
                    typeface = BOLD_TYPEFACE
                    textSize = dim(R.dimen.smallTextSize)
                }
            }

            pNumber.textSize = textSize
            val extra = state.extra
            if (extra.doneAt.isNotEmpty()) {
                if (state.exact) {
                    drawDoneElsewhere(canvas, extra.doneAt, width.toFloat(), height.toFloat(), em)
                } else {
                    pNumber.color = timeColor(extra.doneAt)
                    pNumber.typeface = typeface
                    canvas.drawText(label, width / 2f, height * 0.48f, pNumber)
                    drawTag(canvas, extra.doneAt, width.toFloat(), height.toFloat(), em)
                }
                return
            }
            val notDone = state.value == 0.0 && !state.completed && !state.isCause
            if (notDone) {
                if (extra.cause.isEmpty()) {
                    drawMissedMark(canvas, width / 2f, height / 2f, em)
                    drawNotesIndicator(pNotesIndicator, canvas, state.color, em, state.notes)
                } else {
                    drawMissedMark(canvas, width / 2f, height * 0.36f, em * 0.75f)
                    drawCause(canvas, extra, width.toFloat(), height.toFloat(), em)
                }
                return
            }
            if (extra.cause.isNotEmpty()) {
                // a Cause habit shows only its text; a missed habit keeps its number above it
                if (!extra.isCauseOnly(state)) {
                    pNumber.color = activeColor
                    pNumber.typeface = typeface
                    canvas.drawText(label, width / 2f, height * 0.45f, pNumber)
                }
                drawCause(canvas, extra, width.toFloat(), height.toFloat(), em, extra.isCauseOnly(state))
                return
            }
            if (state.exact) {
                drawDoneMark(canvas, state.color, width / 2f, height / 2f, em)
                drawNotesIndicator(pNotesIndicator, canvas, state.color, em, state.notes)
                return
            }
            if (state.value > 0 && state.value != Entry.SKIP.toDouble() / 1000) {
                val dy = if (state.units.isBlank()) 0f else -0.35f * em
                drawPill(canvas, activeColor, state.completed, width / 2f, height / 2f + dy, em)
            }
            pNumber.color = activeColor
            pNumber.typeface = typeface
            pUnit.color = activeColor

            if (state.units.isBlank()) {
                // Draw number without units
                rect.set(0f, 0f, width.toFloat(), height.toFloat())
                rect.offset(0f, 0.5f * em)
                canvas.drawText(label, rect.centerX(), rect.centerY(), pNumber)
            } else {
                // Draw number
                rect.set(0f, 0f, width.toFloat(), height.toFloat())
                canvas.drawText(label, rect.centerX(), rect.centerY(), pNumber)

                // Draw units
                val maxUnitsWidth = width * 0.9f
                var trimmedUnits = state.units
                while (trimmedUnits.length > 2 && pUnit.measureText(trimmedUnits) > maxUnitsWidth) {
                    trimmedUnits = trimmedUnits.dropLast(2) + "…"
                }
                rect.offset(0f, 1.3f * em)
                canvas.drawText(trimmedUnits, rect.centerX(), rect.centerY(), pUnit)
            }

            drawNotesIndicator(
                pNotesIndicator = pNotesIndicator,
                canvas = canvas,
                color = state.color,
                size = em,
                notes = state.notes
            )
        }
    }
}

@Inject
class NumberButtonViewFactory(
    @ActivityContext val context: Context,
    val preferences: Preferences
) {
    fun create() = NumberButtonView(context, preferences)
}
