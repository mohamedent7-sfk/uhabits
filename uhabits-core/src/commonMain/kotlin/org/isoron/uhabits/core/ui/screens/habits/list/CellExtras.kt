package org.isoron.uhabits.core.ui.screens.habits.list

import org.isoron.platform.time.LocalDate
import org.isoron.uhabits.core.models.Entry
import org.isoron.uhabits.core.models.Habit

/** What to show under one day of one habit, on top of its value. */
data class CellExtra(
    val cause: String = "",
    val repeat: Int = 1,
    val doneAt: String = ""
)

private val DONE_AT = Regex("^@(Sobh|Duhr|Asr|Maghrib|Isha)\\b\\s*")

fun Habit.isCauseHabit() = name.trim().equals("Cause", ignoreCase = true)

/** The "Cause" habit of this habit's group: same category, else the next one in the list. */
fun causeHabitFor(habit: Habit, all: List<Habit>): Habit? {
    val causes = all.filter { it.isCauseHabit() && !it.isArchived }
    if (habit.category.isNotBlank()) {
        causes.firstOrNull { it.category == habit.category }?.let { return it }
    }
    val from = all.indexOfFirst { it.id == habit.id }
    return all.drop(from + 1).firstOrNull { it in causes } ?: causes.lastOrNull()
}

/** Extras for the last [count] days, newest first. */
fun cellExtras(habit: Habit, all: List<Habit>, today: LocalDate, count: Int): List<CellExtra> {
    // six older days so that repeats can be counted back to Friday
    val from = today.minus(count + 5)
    val entries = habit.computedEntries.getByInterval(from, today)
    val isCause = habit.isCauseHabit()
    val causeEntries = if (isCause) {
        null
    } else {
        causeHabitFor(habit, all)?.computedEntries?.getByInterval(from, today)
    }
    val target = habit.targetValue * 1000

    fun done(e: Entry) = if (habit.isNumerical) {
        e.value != Entry.SKIP && e.value >= 0 && e.value >= target
    } else {
        e.value == Entry.YES_MANUAL || e.value == Entry.YES_AUTO
    }

    fun missed(e: Entry) = if (habit.isNumerical) {
        e.value != Entry.SKIP && e.value >= 0 && e.value < target
    } else {
        e.value == Entry.NO
    }

    fun cause(i: Int): String {
        val e = entries[i]
        val own = e.notes.replace(DONE_AT, "").trim()
        if (isCause) return own
        if (!missed(e)) return ""
        return own.ifEmpty { causeEntries?.getOrNull(i)?.notes?.trim().orEmpty() }
    }

    return (0 until count).map { i ->
        val text = cause(i)
        val sinceFriday = (today.minus(i).dayOfWeek.daysSinceSunday + 2) % 7
        val repeat = if (text.isEmpty()) {
            1
        } else {
            (i..i + sinceFriday).count {
                it < entries.size && cause(it).equals(text, ignoreCase = true)
            }
        }
        val at = DONE_AT.find(entries[i].notes)?.groupValues?.get(1).orEmpty()
        CellExtra(text, repeat, if (done(entries[i])) at else "")
    }
}
