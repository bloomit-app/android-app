package com.bloomit.android.ui.screen.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.WalkMetrics
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.components.SectionTitle
import com.bloomit.android.ui.components.StatTile
import com.bloomit.android.ui.components.StatTileRow
import com.bloomit.android.ui.habit.rememberNow
import com.bloomit.android.ui.screen.stats.components.HabitCategoryCard
import com.bloomit.android.ui.screen.stats.components.HabitMiniGrid
import com.bloomit.android.ui.screen.stats.components.HistoryEntryCard
import com.bloomit.android.ui.screen.stats.components.WellnessScoreCard
import com.bloomit.android.ui.screen.stats.components.wellnessScore
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.util.toOneDecimalString

/** Statistics tab: today activity, one card per habit and the history entry */

@Composable
fun StatsScreen(
    state: AppState,
    onOpenHabit: (Habit) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val now = rememberNow()
    val steps = state.todayValue(Habit.STEPS)
    val freeHabits = state.visibleHabits.filter { !it.isPremium }
    val premiumHabits = state.visibleHabits.filter { it.isPremium }

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = false),
        modifier = modifier,
        background = colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.stats_title),
                subtitle = stringResource(if (state.isPremium) R.string.stats_subtitle_premium else R.string.stats_subtitle),
                icon = R.drawable.ic_nav_stats,
                collapseFraction = fraction,
                modifier = heightModifier,
            )
        },
    ) {

        Column(
            modifier = Modifier.padding(horizontal = dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            if (Habit.STEPS in state.visibleHabits) {
                SectionTitle(text = stringResource(R.string.stats_your_activity))
                StatTileRow {
                    StatTile(
                        icon = R.drawable.ic_location,
                        label = stringResource(R.string.stats_distance),
                        value = WalkMetrics.distanceKm(steps).toOneDecimalString(),
                        unit = stringResource(R.string.stats_distance_unit),
                        accentColor = colors.steps,
                        containerColor = colors.stepsContainer,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = R.drawable.ic_flame,
                        label = stringResource(R.string.stats_calories),
                        value = WalkMetrics.calories(steps).toString(),
                        unit = stringResource(R.string.stats_calories_unit),
                        accentColor = colors.steps,
                        containerColor = colors.stepsContainer,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = R.drawable.ic_timer,
                        label = stringResource(R.string.stats_active_time),
                        value = WalkMetrics.activeMinutes(steps).toString(),
                        unit = stringResource(R.string.stats_active_time_unit),
                        accentColor = colors.steps,
                        containerColor = colors.stepsContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (state.isPremium) {
                WellnessScoreCard(
                    score = state.wellnessScore(0, 7),
                    trend = state.wellnessScore(0, 7) - state.wellnessScore(7, 7),
                )
            }

            freeHabits.forEach { habit ->
                HabitCategoryCard(habit = habit, state = state, now = now, onClick = { onOpenHabit(habit) })
            }
            if (premiumHabits.isNotEmpty()) {
                HabitMiniGrid(habits = premiumHabits, state = state, now = now, onOpenHabit = onOpenHabit)
            }

            HistoryEntryCard(state = state, onClick = onOpenHistory)
            Spacer(Modifier.height(dimens.spaceL))
        }
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun StatsScreenPreview() {
    BloomItTheme {
        StatsScreen(state = PreviewData.previewState, onOpenHabit = {}, onOpenHistory = {})
    }
}

@Preview(name = "Premium", showBackground = true, heightDp = 1100)
@Composable
private fun StatsScreenPremiumPreview() {
    BloomItTheme {
        StatsScreen(state = PreviewData.previewPremiumState, onOpenHabit = {}, onOpenHistory = {})
    }
}
