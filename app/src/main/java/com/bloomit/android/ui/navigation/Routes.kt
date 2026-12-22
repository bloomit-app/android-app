package com.bloomit.android.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bloomit.android.R
import com.bloomit.android.data.model.Habit
import com.bloomit.android.ui.components.BottomNavItem
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.theme.AppTheme

/** Main tabs (in a pager, swipe to change) and the screens stacked above them */

enum class MainTab { HOME, STATS, PREMIUM, PROFILE }

object Routes {
    const val TABS = "tabs"
    const val STEPS = "stats/steps"
    const val WATER = "stats/water"
    const val HABIT_ARG = "habit"
    const val HABIT_STATS = "stats/habit/{$HABIT_ARG}"
    const val HISTORY = "stats/history"
    const val HABITS = "habits"
    const val PROFILE_EDIT = "profile/edit"
    const val BREATHING = "wellness/breathing"
    const val AUTH = "account/sign-in"

    fun habitStats(habit: Habit): String = when (habit) {
        Habit.STEPS -> STEPS
        Habit.WATER -> WATER
        else -> "stats/habit/${habit.name}"
    }

    // Tab highlighted for a screen: sub screens keep their parent tab
    fun tabFor(route: String?): MainTab = when (route) {
        STEPS, WATER, HABIT_STATS, HISTORY -> MainTab.STATS
        HABITS -> MainTab.HOME
        BREATHING -> MainTab.PREMIUM
        PROFILE_EDIT, AUTH -> MainTab.PROFILE
        else -> MainTab.HOME
    }

    // Full screen pages hide the bottom bar
    fun showsBottomBar(route: String?): Boolean = route != PROFILE_EDIT && route != BREATHING && route != AUTH
}

// The Premium tab becomes the Premium space once subscribed
fun bottomNavItems(isPremium: Boolean): List<BottomNavItem> = listOf(
    BottomNavItem("home", R.string.nav_home, R.drawable.ic_nav_home),
    BottomNavItem("stats", R.string.nav_stats, R.drawable.ic_nav_stats),
    if (isPremium) {
        BottomNavItem("wellness", R.string.nav_wellness, R.drawable.ic_nav_wellness)
    } else {
        BottomNavItem("premium", R.string.nav_premium, R.drawable.ic_nav_premium)
    },
    BottomNavItem("profile", R.string.nav_profile, R.drawable.ic_nav_profile),
)

// Active tab color: the color of the habit on screen, or the brand green
@Composable
fun accentColorFor(route: String?, habit: Habit?): Color = when (route) {
    Routes.STEPS -> Habit.STEPS.style().color
    Routes.WATER -> Habit.WATER.style().color
    Routes.HABIT_STATS -> habit?.style()?.color ?: AppTheme.colors.primary
    else -> AppTheme.colors.primary
}
