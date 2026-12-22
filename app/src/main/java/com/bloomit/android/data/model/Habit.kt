package com.bloomit.android.data.model

/** Tracked habits; values are steps, liters, meals, hours (sleep, fasting) and minutes (breathing) */

enum class Habit(
    val isPremium: Boolean,
    val defaultGoal: Float,
    val goalStep: Float,
    val minGoal: Float,
    val maxGoal: Float,
) {
    STEPS(isPremium = false, defaultGoal = 10_000f, goalStep = 500f, minGoal = 2_000f, maxGoal = 30_000f),
    WATER(isPremium = false, defaultGoal = 1.5f, goalStep = 0.25f, minGoal = 0.5f, maxGoal = 4f),
    NUTRITION(isPremium = true, defaultGoal = 5f, goalStep = 1f, minGoal = 1f, maxGoal = 10f),
    SLEEP(isPremium = true, defaultGoal = 8f, goalStep = 0.5f, minGoal = 5f, maxGoal = 10f),
    FASTING(isPremium = true, defaultGoal = 16f, goalStep = 1f, minGoal = 12f, maxGoal = 20f),
    BREATHING(isPremium = true, defaultGoal = 10f, goalStep = 5f, minGoal = 5f, maxGoal = 30f),
    ;

    companion object {
        val free: List<Habit> = entries.filter { !it.isPremium }
        val premium: List<Habit> = entries.filter { it.isPremium }

        // One breathing session lasts 5 minutes (365 method)
        const val BREATHING_SESSION_MINUTES = 5
    }
}
