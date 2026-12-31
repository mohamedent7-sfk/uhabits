package org.isoron.uhabits.activities.habits.list.views

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.isoron.uhabits.core.commands.ChangeHabitCategoryCommand
import org.isoron.uhabits.core.commands.CommandRunner
import org.isoron.uhabits.core.models.Entry
import org.isoron.uhabits.core.models.HabitList
import org.isoron.uhabits.utils.dp

/** Neon chips for the categories, each with what is done today. */
class CategoryBar(
    context: Context,
    private val adapter: HabitCardListAdapter,
    private val habits: HabitList,
    private val commandRunner: CommandRunner,
    private val onComplete: () -> Unit
) : HorizontalScrollView(context) {

    private val prefs = context.getSharedPreferences("mohabits", Context.MODE_PRIVATE)
    private val row = LinearLayout(context)
    private var wasComplete: Boolean? = null
    private var lastShown: String? = null

    private val neon = intArrayOf(
        0xFF00E5FF.toInt(),
        0xFFFF4FD8.toInt(),
        0xFF39FF88.toInt(),
        0xFFFFB020.toInt(),
        0xFFA875FF.toInt(),
        0xFFFF5C5C.toInt()
    )

    init {
        isHorizontalScrollBarEnabled = false
        setBackgroundColor(0xFF07070D.toInt())
        row.setPadding(px(6f), px(8f), px(6f), px(8f))
        addView(row)
        render()
    }

    private fun px(value: Float) = dp(value).toInt()

    private fun saved(): List<String> =
        prefs.getString("chips", "Salat\nAzkar\nQur'an")!!.split("\n").filter { it.isNotBlank() }

    private fun save(names: List<String>) {
        prefs.edit().putString("chips", names.distinct().joinToString("\n")).apply()
    }

    private fun names(): List<String> =
        (saved() + habits.map { it.category }.filter { it.isNotBlank() }).distinct()

    private fun progress(category: String?): Pair<Int, Int> {
        val today = adapter.cards.filter {
            (category == null || it.category == category) &&
                !it.name.trim().equals("Cause", ignoreCase = true) &&
                it.checkmarks.isNotEmpty() &&
                (it.isNumerical || it.checkmarks[0] != Entry.SKIP)
        }
        val done = today.count {
            if (it.isNumerical) {
                it.completed.firstOrNull() == true
            } else {
                it.checkmarks[0] == Entry.YES_MANUAL || it.checkmarks[0] == Entry.YES_AUTO
            }
        }
        return done to today.size
    }

    fun render() {
        row.removeAllViews()
        val shown = adapter.shownCategory
        addChip("All", null, shown == null, 0xFFFFFFFF.toInt())
        names().forEachIndexed { index, name ->
            addChip(name, name, shown == name, neon[index % neon.size])
        }
        val add = chip("+ Add", false, 0xFF8FA8FF.toInt())
        add.setOnClickListener { edit(null) }
        row.addView(add)

        // Celebrate when the last habit of the shown group is done.
        val (done, total) = progress(shown)
        val complete = total > 0 && done == total
        if (lastShown == shown && wasComplete == false && complete) onComplete()
        wasComplete = if (total == 0) null else complete
        lastShown = shown
    }

    private fun chip(text: String, selected: Boolean, color: Int): TextView {
        val view = TextView(context)
        view.text = text
        view.textSize = 14f
        view.gravity = Gravity.CENTER
        view.setTextColor(if (selected) Color.BLACK else Color.WHITE)
        view.setPadding(px(14f), px(8f), px(14f), px(8f))
        view.background = GradientDrawable().apply {
            cornerRadius = dp(20f)
            setColor(if (selected) color else (color and 0x00FFFFFF) or 0x22000000)
            setStroke(px(1.5f), color)
        }
        view.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = px(8f) }
        return view
    }

    private fun addChip(title: String, category: String?, selected: Boolean, color: Int) {
        val (done, total) = progress(category)
        val count = when {
            total == 0 -> ""
            done == total -> "  🏆"
            else -> "  $done/$total"
        }
        val view = chip(title + count, selected, color)
        view.setOnClickListener {
            if (category != null && habits.none { it.category == category }) {
                edit(category)
            } else {
                adapter.category = category
            }
        }
        if (category != null) {
            view.setOnLongClickListener {
                edit(category)
                true
            }
        }
        row.addView(view)
    }

    /** Creates a category, or changes the name and habits of one. */
    private fun edit(old: String?) {
        val form = LinearLayout(context)
        form.orientation = LinearLayout.VERTICAL
        form.setPadding(px(20f), px(8f), px(20f), 0)
        val name = EditText(context)
        name.hint = "Category name"
        name.setSingleLine()
        name.setText(old.orEmpty())
        form.addView(name)
        val all = habits.filter { !it.isArchived }
        val boxes = all.map { habit ->
            val box = CheckBox(context)
            box.text = if (habit.category.isBlank() || habit.category == old) {
                habit.name
            } else {
                "${habit.name}  (${habit.category})"
            }
            box.isChecked = old != null && habit.category == old
            form.addView(box)
            habit to box
        }
        val scroll = ScrollView(context)
        scroll.addView(form)

        val builder = AlertDialog.Builder(context)
            .setTitle(if (old == null) "New category" else "Edit category")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val title = name.text.toString().trim()
                if (title.isEmpty()) return@setPositiveButton
                val members = boxes.filter { it.second.isChecked }.map { it.first }
                val removed = habits.filter { old != null && it.category == old && it !in members }
                val list = saved().toMutableList()
                val at = list.indexOf(old)
                if (at >= 0) list[at] = title else list.add(title)
                save(list)
                adapter.category = title
                if (removed.isNotEmpty()) {
                    commandRunner.run(ChangeHabitCategoryCommand(habits, removed, ""))
                }
                if (members.isNotEmpty()) {
                    commandRunner.run(ChangeHabitCategoryCommand(habits, members, title))
                }
                render()
            }
        if (old != null) {
            builder.setNeutralButton("Delete") { _, _ ->
                save(saved() - old)
                adapter.category = null
                val members = habits.filter { it.category == old }
                if (members.isNotEmpty()) {
                    commandRunner.run(ChangeHabitCategoryCommand(habits, members, ""))
                }
                render()
            }
        }
        builder.show()
    }
}
