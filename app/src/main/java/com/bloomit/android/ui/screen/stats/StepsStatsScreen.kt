package com.bloomit.android.ui.screen.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.WalkMetrics
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.data.repository.NoOpActions
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.StatTile
import com.bloomit.android.ui.components.StatTileRow
import com.bloomit.android.ui.screen.stats.components.LineChart
import com.bloomit.android.ui.screen.stats.components.chartLabels
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.util.formatProgress
import com.bloomit.android.util.toOneDecimalString

/** Walk statistics: step chart, today tiles and summary */

@Composable
fun StepsStatsScreen(
    state: AppState,
    actions: BloomItActions,
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    var range by rememberSaveable { mutableStateOf(ChartRange.WEEK) }
    val days = state.recentDays(if (state.isPremium) range.days else ChartRange.WEEK.days)
    val steps = state.todayValue(Habit.STEPS)

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = true),
        modifier = modifier,
        background = colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.stats_title),
                subtitle = stringResource(R.string.stats_walk),
                icon = R.drawable.ic_footprints,
                containerColor = colors.steps,
                onBack = onBack,
                collapseFraction = fraction,
                modifier = heightModifier,
            )
        },
    ) {

        Column(
            modifier = Modifier.padding(horizontal = dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            SectionCard {
                ChartCardHeader(
                    title = stringResource(R.string.metric_steps),
                    subtitle = Habit.STEPS.formatProgress(steps, state.goal(Habit.STEPS)),
                    range = range,
                    isPremium = state.isPremium,
                    accent = colors.steps,
                    onRangeChange = { range = it },
                    onLockedRange = onOpenPremium,
                )
                LineChart(
                    values = days.map { it.value(Habit.STEPS) },
                    labels = chartLabels(days),
                    color = colors.steps,
                    goal = state.goal(Habit.STEPS),
                )
                Spacer(Modifier.height(dimens.spaceS))
                Text(
                    text = stringResource(if (state.healthConnectEnabled) R.string.steps_source_health else R.string.steps_source_sensor),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }

            StatTileRow {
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
                    icon = R.drawable.ic_location,
                    label = stringResource(R.string.stats_distance),
                    value = WalkMetrics.distanceKm(steps).toOneDecimalString(),
                    unit = stringResource(R.string.stats_distance_unit),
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

            PeriodSummaryRow(habit = Habit.STEPS, days = days, state = state, accent = colors.steps)
            Spacer(Modifier.height(dimens.spaceL))
        }
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun StepsStatsScreenPreview() {
    BloomItTheme {
        StepsStatsScreen(state = PreviewData.previewState, actions = NoOpActions, onBack = {}, onOpenPremium = {})
    }
}
