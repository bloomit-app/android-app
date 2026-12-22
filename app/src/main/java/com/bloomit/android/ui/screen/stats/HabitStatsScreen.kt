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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.data.repository.NoOpActions
import com.bloomit.android.ui.components.IconCircle
import com.bloomit.android.ui.components.PillButton
import com.bloomit.android.ui.components.ProgressRing
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.Stepper
import com.bloomit.android.ui.habit.displayProgress
import com.bloomit.android.ui.habit.displayValue
import com.bloomit.android.ui.habit.rememberNow
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.screen.stats.components.BarChart
import com.bloomit.android.ui.screen.stats.components.chartLabels
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.util.formatProgress
import com.bloomit.android.util.formatValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Statistics of a Premium habit: today input, chart, summary and tip */

@Composable
fun HabitStatsScreen(
    habit: Habit,
    state: AppState,
    actions: BloomItActions,
    onBack: () -> Unit,
    onStartBreathing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = habit.style()
    val dimens = AppTheme.dimens
    val now = rememberNow()
    var range by rememberSaveable { mutableStateOf(ChartRange.WEEK) }
    val days = state.recentDays(range.days)

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = true),
        modifier = modifier,
        background = AppTheme.colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.stats_title),
                subtitle = stringResource(style.category),
                icon = style.icon,
                containerColor = style.color,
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
            HabitActionCard(habit, state, actions, now, onStartBreathing)

            SectionCard {
                ChartCardHeader(
                    title = stringResource(style.title),
                    subtitle = habit.formatProgress(state.displayValue(habit, now), state.goal(habit)),
                    range = range,
                    isPremium = true,
                    accent = style.color,
                    onRangeChange = { range = it },
                    onLockedRange = {},
                )
                BarChart(
                    values = days.map { if (it.isToday) state.displayValue(habit, now) else it.value(habit) },
                    labels = chartLabels(days),
                    color = style.color,
                    barColor = style.color.copy(alpha = 0.35f),
                    goal = state.goal(habit),
                )
            }

            PeriodSummaryRow(habit = habit, days = days, state = state, accent = style.color)

            SectionCard(containerColor = style.container) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.spaceM)) {
                    IconCircle(icon = R.drawable.ic_leaf, tint = style.color, background = AppTheme.colors.surface, size = 40.dp)
                    Text(
                        text = stringResource(tipFor(habit)),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(dimens.spaceL))
        }
    }
}

@Composable
private fun HabitActionCard(
    habit: Habit,
    state: AppState,
    actions: BloomItActions,
    now: Long,
    onStartBreathing: () -> Unit,
) {
    val style = habit.style()
    val colors = AppTheme.colors
    val value = state.displayValue(habit, now)
    val goal = state.goal(habit)

    SectionCard {
        when (habit) {
            Habit.FASTING -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceL),
            ) {
                ProgressRing(
                    progress = state.displayProgress(habit, now),
                    color = style.color,
                    modifier = Modifier.size(96.dp),
                ) {
                    Text(text = habit.formatValue(value), style = MaterialTheme.typography.titleMedium, color = colors.textTitle)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val startedAt = state.fastingStartedAt
                    Text(
                        text = if (startedAt != null) {
                            stringResource(R.string.fasting_running_since, formatClock(startedAt))
                        } else {
                            stringResource(R.string.fasting_idle)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTitle,
                    )
                    Text(
                        text = stringResource(R.string.fasting_goal, habit.formatValue(goal)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    PillButton(
                        text = stringResource(if (startedAt != null) R.string.fasting_stop else R.string.fasting_start),
                        onClick = { if (startedAt != null) actions.stopFasting() else actions.startFasting() },
                        color = style.color,
                        icon = if (startedAt != null) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        filled = true,
                    )
                }
            }

            Habit.BREATHING -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM),
            ) {
                IconCircle(icon = style.icon, tint = style.color, background = style.container, size = 56.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.breathing_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTitle,
                    )
                    Text(
                        text = stringResource(R.string.breathing_card_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    PillButton(
                        text = stringResource(R.string.breathing_start),
                        onClick = onStartBreathing,
                        color = style.color,
                        icon = Icons.Rounded.PlayArrow,
                        filled = true,
                    )
                }
            }

            else -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceS),
            ) {
                Text(
                    text = stringResource(if (habit == Habit.SLEEP) R.string.sleep_input_title else R.string.nutrition_input_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textTitle,
                )
                Stepper(
                    valueText = habit.formatValue(value),
                    onDecrease = { actions.setHabitValue(habit, (value - habit.inputStep()).coerceAtLeast(0f)) },
                    onIncrease = { actions.setHabitValue(habit, value + habit.inputStep()) },
                    color = style.color,
                    canDecrease = value > 0f,
                    canIncrease = value < habit.maxGoal * 2,
                )
                Text(
                    text = stringResource(R.string.input_goal, habit.formatProgress(value, goal)),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

private fun Habit.inputStep(): Float = when (this) {
    Habit.SLEEP -> 0.5f
    else -> 1f
}

private fun tipFor(habit: Habit): Int = when (habit) {
    Habit.NUTRITION -> R.string.tip_nutrition
    Habit.SLEEP -> R.string.tip_sleep
    Habit.FASTING -> R.string.tip_fasting
    Habit.BREATHING -> R.string.tip_breathing
    Habit.STEPS -> R.string.tip_steps
    Habit.WATER -> R.string.tip_water
}

private fun formatClock(millis: Long): String = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(millis))

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun HabitStatsScreenPreview() {
    BloomItTheme {
        HabitStatsScreen(
            habit = Habit.FASTING,
            state = PreviewData.previewPremiumState,
            actions = NoOpActions,
            onBack = {},
            onStartBreathing = {},
        )
    }
}
