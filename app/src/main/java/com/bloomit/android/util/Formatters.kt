package com.bloomit.android.util

import com.bloomit.android.data.model.Habit
import java.util.Locale
import kotlin.math.roundToInt

/** Value formats of the French interface: grouped thousands, comma decimals and units */

private const val SPACE = ' '

fun Int.toGroupedString(): String {
    val digits = kotlin.math.abs(this).toString().reversed().chunked(3).joinToString(SPACE.toString()).reversed()
    return if (this < 0) "-$digits" else digits
}

// 1.5 gives "1,5", at most 2 decimals with the French separator
fun Float.toCompactString(): String =
    String.format(Locale.FRANCE, "%.2f", this).trimEnd('0').trimEnd(',')

fun Float.toOneDecimalString(): String = String.format(Locale.FRANCE, "%.1f", this)

// 7.5 gives "7 h 30"
fun Float.toHoursString(): String {
    val totalMinutes = (this * 60).roundToInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (minutes == 0) "$hours${SPACE}h" else "$hours${SPACE}h$SPACE${minutes.toString().padStart(2, '0')}"
}

fun Habit.formatValue(value: Float): String = when (this) {
    Habit.STEPS -> value.roundToInt().toGroupedString()
    Habit.WATER -> "${value.toCompactString()}${SPACE}L"
    Habit.NUTRITION -> value.roundToInt().toString()
    Habit.SLEEP, Habit.FASTING -> value.toHoursString()
    Habit.BREATHING -> "${value.roundToInt()}${SPACE}min"
}

fun Habit.formatValueWithUnit(value: Float): String = when (this) {
    Habit.STEPS -> "${formatValue(value)}${SPACE}pas"
    Habit.NUTRITION -> value.roundToInt().let { "$it${SPACE}portion${if (it > 1) "s" else ""}" }
    else -> formatValue(value)
}

fun Habit.formatProgress(value: Float, goal: Float): String = when (this) {
    Habit.STEPS -> "${formatValue(value)} / ${formatValue(goal)}"
    Habit.NUTRITION -> "${value.roundToInt()} / ${formatValueWithUnit(goal)}"
    Habit.BREATHING -> "${value.roundToInt()} / ${formatValue(goal)}"
    else -> "${formatValue(value)} / ${formatValue(goal)}"
}

fun Habit.formatRemaining(value: Float, goal: Float): String =
    formatValueWithUnit((goal - value).coerceAtLeast(0f))

fun Habit.formatGoal(goal: Float): String = "${formatValueWithUnit(goal)} / jour"

fun Int.toClockString(): String = "${this / 60}:${(this % 60).toString().padStart(2, '0')}"
