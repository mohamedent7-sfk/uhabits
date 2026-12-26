package org.isoron.uhabits.activities.common.dialogs

import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import org.isoron.uhabits.activities.habits.list.views.timeColor
import org.isoron.uhabits.databinding.CheckmarkPopupBinding
import org.isoron.uhabits.utils.dp

/** Adds "done at another time" buttons; the choice is stored as an @tag in the note. */
fun CheckmarkPopupBinding.addDoneAtRow(onNotDone: (() -> Unit)? = null, onPick: () -> Unit) {
    val context = root.context
    val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        minimumHeight = root.dp(40f).toInt()
    }
    listOf("Sobh", "Duhr", "Asr", "Maghrib", "Isha").forEach { time ->
        val chip = TextView(context).apply {
            text = "@$time"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(timeColor(time))
            val pad = root.dp(6f).toInt()
            setPadding(pad, pad, pad, pad)
            setOnClickListener {
                val rest = notes.text.toString().replace(Regex("^@\\w+\\s*"), "")
                notes.setText("@$time $rest".trim())
                onPick()
            }
        }
        row.addView(chip, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
    }
    if (onNotDone != null) {
        val cross = TextView(context).apply {
            text = "✕"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.rgb(255, 138, 128))
            setOnClickListener { onNotDone() }
        }
        row.addView(cross, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
    }
    container.addView(row, LinearLayout.LayoutParams(root.dp(260f).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT))
}
