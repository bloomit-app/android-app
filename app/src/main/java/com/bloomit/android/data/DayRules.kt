package com.bloomit.android.data

import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.Habit
import java.util.TimeZone

/** Tree rules without Android code: streak, growth, wilting and day rollover (same rules as the server) */

object DayRules {

    const val GROWTH_PENALTY = 2
    const val MAX_HISTORY_DAYS = 400
    private const val MAX_CATCH_UP_DAYS = 60
    private const val MILLIS_PER_DAY = 86_400_000L
    private const val MILLIS_PER_HOUR = 3_600_000f

    fun epochDay(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
        Math.floorDiv(nowMillis + timeZone.getOffset(nowMillis), MILLIS_PER_DAY)

    fun fastingHours(startedAt: Long, nowMillis: Long): Float =
        ((nowMillis - startedAt).coerceAtLeast(0L) / MILLIS_PER_HOUR)

    // From the 2nd missed day in a row the tree loses GROWTH_PENALTY growth days, the first day never counts as missed
    fun closeDay(state: AppState): AppState {
        val validated = state.todayValidated
        val isFirstDay = state.history.isEmpty()
        val record = DayRecord(
            epochDay = state.todayEpochDay,
            values = state.today,
            validated = validated,
        )

        val streak: Int
        val growth: Int
        val missed: Int
        if (validated) {
            streak = state.streakDays + 1
            growth = state.growthDays + 1
            missed = 0
        } else if (isFirstDay) {
            streak = 0
            growth = state.growthDays
            missed = 0
        } else {
            streak = 0
            missed = state.missedDays + 1
            growth = if (missed >= 2) (state.growthDays - GROWTH_PENALTY).coerceAtLeast(0) else state.growthDays
        }

        return state.copy(
            history = (state.history + record).takeLast(MAX_HISTORY_DAYS),
            todayEpochDay = state.todayEpochDay + 1,
            today = emptyMap(),
            streakDays = streak,
            bestStreak = maxOf(state.bestStreak, streak),
            growthDays = growth,
            missedDays = missed,
        )
    }

    // Closes every day passed since the app was last opened
    fun rollover(state: AppState, currentEpochDay: Long): AppState {
        if (state.todayEpochDay == 0L || !state.onboardingDone) return state.copy(todayEpochDay = currentEpochDay)
        if (currentEpochDay <= state.todayEpochDay) return state
        var result = state
        val elapsed = (currentEpochDay - state.todayEpochDay).coerceAtMost(MAX_CATCH_UP_DAYS.toLong())
        repeat(elapsed.toInt()) { result = closeDay(result) }
        return result.copy(todayEpochDay = currentEpochDay)
    }

    // Adds an amount to today's value, never below zero
    fun add(state: AppState, habit: Habit, amount: Float): AppState {
        val value = (state.todayValue(habit) + amount).coerceAtLeast(0f)
        return state.copy(today = state.today + (habit to value))
    }
}
