package com.bloomit.android.ui.screen.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.data.repository.NoOpActions
import com.bloomit.android.ui.components.PillButton
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.SectionTitle
import com.bloomit.android.ui.components.StatTile
import com.bloomit.android.ui.components.StatTileRow
import com.bloomit.android.ui.screen.stats.components.BarChart
import com.bloomit.android.ui.screen.stats.components.chartLabels
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.util.formatProgress
import com.bloomit.android.util.toCompactString

/** Water statistics: bar chart, today tiles and last days */

@Composable
fun HydrationStatsScreen(
    state: AppState,
    actions: BloomItActions,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    var range by rememberSaveable { mutableStateOf(ChartRange.WEEK) }
    val days = state.recentDays(if (state.isPremium) range.days else ChartRange.WEEK.days)
    val today = state.todayValue(Habit.WATER)
    val goal = state.goal(Habit.WATER)
    val liter = stringResource(R.string.stats_unit_liter)

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = true),
        modifier = modifier,
        background = colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.stats_title),
                subtitle = stringResource(R.string.stats_hydration),
                icon = R.drawable.ic_water_drop,
                containerColor = colors.hydration,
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
                    title = stringResource(R.string.metric_water),
                    subtitle = Habit.WATER.formatProgress(today, goal),
                    range = range,
                    isPremium = state.isPremium,
                    accent = colors.hydration,
                    onRangeChange = { range = it },
                    onLockedRange = onOpenPremium,
                )
                BarChart(
                    values = days.map { it.value(Habit.WATER) },
                    labels = chartLabels(days),
                    color = colors.hydration,
                    barColor = colors.hydrationBar,
                    goal = goal,
                    axisFormatter = { "${it.toCompactString()}$liter" },
                )
                Spacer(Modifier.height(dimens.spaceS))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PillButton(
                        text = stringResource(R.string.quick_add_water),
                        onClick = { actions.addToHabit(Habit.WATER, 0.25f) },
                        color = colors.hydration,
                    )
                }
            }

            StatTileRow {
                StatTile(
                    icon = R.drawable.ic_glass,
                    label = stringResource(R.string.stats_today),
                    value = today.toCompactString(),
                    unit = liter,
                    accentColor = colors.hydration,
                    containerColor = colors.hydrationContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = R.drawable.ic_water_drop,
                    label = stringResource(R.string.stats_remaining),
                    value = (goal - today).coerceAtLeast(0f).toCompactString(),
                    unit = liter,
                    accentColor = colors.hydration,
                    containerColor = colors.hydrationContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = R.drawable.ic_target,
                    label = stringResource(R.string.stats_daily),
                    value = goal.toCompactString(),
                    unit = liter,
                    accentColor = colors.hydration,
                    containerColor = colors.hydrationContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            SectionCard {
                SectionTitle(
                    text = stringResource(R.string.stats_history),
                    action = stringResource(R.string.stats_see_all),
                    onAction = onOpenHistory,
                )
                Spacer(Modifier.height(dimens.spaceS))
                HydrationHistoryGrid(days = state.recentDays(7).dropLast(1).reversed(), goal = goal)
            }
            Spacer(Modifier.height(dimens.spaceL))
        }
    }
}

// Last 6 closed days on 2 columns, so the page fits without scrolling
@Composable
private fun HydrationHistoryGrid(days: List<DayRecord>, goal: Float) {
    val names = stringArrayResource(R.array.days_long)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        days.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceL)) {
                pair.forEach { day ->
                    val liters = day.value(Habit.WATER)
                    val reached = day.hasData && liters >= goal - 0.001f
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = names[day.dayOfWeek],
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (day.hasData) stringResource(R.string.history_value, liters.toCompactString()) else "-",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (reached) AppTheme.colors.hydration else AppTheme.colors.textSecondary,
                        )
                        if (reached) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AppTheme.colors.hydration,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(14.dp),
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun HydrationStatsScreenPreview() {
    BloomItTheme {
        HydrationStatsScreen(
            state = PreviewData.previewState,
            actions = NoOpActions,
            onBack = {},
            onOpenHistory = {},
            onOpenPremium = {},
        )
    }
}
