package com.bloomit.android.ui.habit

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.bloomit.android.R
import com.bloomit.android.data.model.Habit
import com.bloomit.android.ui.theme.AppTheme

/** Labels, icons and colors of each habit */

@Immutable
data class HabitStyle(
    @StringRes val title: Int,
    @StringRes val category: Int,
    @StringRes val description: Int,
    @DrawableRes val icon: Int,
    val color: Color,
    val container: Color,
)

@Composable
@ReadOnlyComposable
fun Habit.style(): HabitStyle {
    val colors = AppTheme.colors
    return when (this) {
        Habit.STEPS -> HabitStyle(
            R.string.habit_steps, R.string.habit_steps_category, R.string.habit_steps_desc,
            R.drawable.ic_footprints, colors.steps, colors.stepsContainer,
        )
        Habit.WATER -> HabitStyle(
            R.string.habit_water, R.string.habit_water_category, R.string.habit_water_desc,
            R.drawable.ic_water_drop, colors.hydration, colors.hydrationContainer,
        )
        Habit.NUTRITION -> HabitStyle(
            R.string.habit_nutrition, R.string.habit_nutrition_category, R.string.habit_nutrition_desc,
            R.drawable.ic_apple, colors.nutrition, colors.nutritionContainer,
        )
        Habit.SLEEP -> HabitStyle(
            R.string.habit_sleep, R.string.habit_sleep_category, R.string.habit_sleep_desc,
            R.drawable.ic_moon, colors.sleep, colors.sleepContainer,
        )
        Habit.FASTING -> HabitStyle(
            R.string.habit_fasting, R.string.habit_fasting_category, R.string.habit_fasting_desc,
            R.drawable.ic_hourglass, colors.fasting, colors.fastingContainer,
        )
        Habit.BREATHING -> HabitStyle(
            R.string.habit_breathing, R.string.habit_breathing_category, R.string.habit_breathing_desc,
            R.drawable.ic_lotus, colors.breathing, colors.breathingContainer,
        )
    }
}

// Amount added by the plus button, null when the habit is filled in another way
val Habit.quickAddAmount: Float?
    get() = when (this) {
        Habit.WATER -> 0.25f
        Habit.NUTRITION -> 1f
        else -> null
    }

@StringRes
fun Habit.quickAddLabel(): Int = when (this) {
    Habit.NUTRITION -> R.string.quick_add_nutrition
    else -> R.string.quick_add_water
}
