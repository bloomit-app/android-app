package com.bloomit.android.ui.habit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bloomit.android.data.DayRules
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import kotlinx.coroutines.delay

/** Shown values of habits, with the live fasting timer */

// Current time, refreshed every intervalMillis for the fasting timer
@Composable
fun rememberNow(intervalMillis: Long = 30_000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMillis) {
        while (true) {
            delay(intervalMillis)
            now = System.currentTimeMillis()
        }
    }
    return now
}

// A running fast counts live in the shown value
fun AppState.displayValue(habit: Habit, now: Long): Float {
    val startedAt = fastingStartedAt
    return if (habit == Habit.FASTING && startedAt != null) {
        maxOf(todayValue(habit), DayRules.fastingHours(startedAt, now))
    } else {
        todayValue(habit)
    }
}

fun AppState.displayProgress(habit: Habit, now: Long): Float =
    (displayValue(habit, now) / goal(habit)).coerceIn(0f, 1f)

// Days without data are not counted in the average
fun List<com.bloomit.android.data.model.DayRecord>.averageOf(habit: Habit): Float {
    val withData = filter { it.hasData }
    if (withData.isEmpty()) return 0f
    return withData.sumOf { it.value(habit).toDouble() }.toFloat() / withData.size
}

fun List<com.bloomit.android.data.model.DayRecord>.daysReached(habit: Habit, goal: Float): Int =
    count { it.hasData && it.value(habit) >= goal - 0.001f }
