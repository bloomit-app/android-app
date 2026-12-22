package com.bloomit.android.data.model

import kotlin.math.roundToInt

/** Estimates from the step count: 74 cm stride, 0.045 kcal per step, 110 steps per active minute */

object WalkMetrics {
    fun calories(steps: Float): Int = (steps * 0.045f).roundToInt()
    fun distanceKm(steps: Float): Float = steps * 0.00074f
    fun activeMinutes(steps: Float): Int = (steps / 110f).roundToInt()
}
