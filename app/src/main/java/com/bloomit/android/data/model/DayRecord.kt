package com.bloomit.android.data.model

/** One day: values per habit, keyed by local epoch day */

data class DayRecord(
    val epochDay: Long,
    val values: Map<Habit, Float>,
    val validated: Boolean,
    val isToday: Boolean = false,
    // False for a day with no data at all, like days before the install
    val hasData: Boolean = true,
) {
    fun value(habit: Habit): Float = values[habit] ?: 0f

    // 0 is Monday, 1970-01-01 was a Thursday
    val dayOfWeek: Int get() = Math.floorMod(epochDay + 3, 7L).toInt()
}
