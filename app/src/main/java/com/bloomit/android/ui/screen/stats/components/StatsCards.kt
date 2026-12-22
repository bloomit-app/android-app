package com.bloomit.android.ui.screen.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.ui.components.IconCircle
import com.bloomit.android.ui.components.ProgressBar
import com.bloomit.android.ui.components.ProgressRing
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.habit.displayProgress
import com.bloomit.android.ui.habit.displayValue
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.util.formatProgress
import com.bloomit.android.util.formatRemaining
import com.bloomit.android.util.formatValueWithUnit
import kotlin.math.roundToInt

/** Cards of the statistics tab: habit cards, wellness score and history entry */

@Composable
fun HabitCategoryCard(
    habit: Habit,
    state: AppState,
    now: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = habit.style()
    val dimens = AppTheme.dimens
    val value = state.displayValue(habit, now)
    val goal = state.goal(habit)
    val percent = (state.displayProgress(habit, now) * 100).roundToInt()

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = style.container),
    ) {
        Row(
            modifier = Modifier.padding(dimens.spaceM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            IconCircle(icon = style.icon, tint = style.color, background = Color.White.copy(alpha = 0.6f), size = 56.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(style.category),
                        style = MaterialTheme.typography.headlineSmall,
                        color = style.color,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.stats_percent, percent),
                        style = MaterialTheme.typography.titleSmall,
                        color = style.color,
                    )
                }
                ProgressBar(progress = value / goal, color = style.color, trackColor = Color.White.copy(alpha = 0.7f))
                Text(
                    text = if (state.isDone(habit)) {
                        stringResource(R.string.stats_goal_reached, habit.formatProgress(value, goal))
                    } else {
                        stringResource(R.string.stats_remaining_format, habit.formatProgress(value, goal), habit.formatRemaining(value, goal))
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = style.color,
            )
        }
    }
}

@Composable
fun HabitMiniCard(
    habit: Habit,
    state: AppState,
    now: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = habit.style()
    val dimens = AppTheme.dimens
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = style.container),
    ) {
        Column(modifier = Modifier.padding(dimens.spaceM), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconCircle(icon = style.icon, tint = style.color, background = Color.White.copy(alpha = 0.6f), size = 36.dp)
                Text(
                    text = stringResource(style.category),
                    style = MaterialTheme.typography.titleSmall,
                    color = style.color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = habit.formatValueWithUnit(state.displayValue(habit, now)),
                style = MaterialTheme.typography.titleLarge,
                color = AppTheme.colors.textTitle,
                maxLines = 1,
            )
            ProgressBar(
                progress = state.displayProgress(habit, now),
                color = style.color,
                trackColor = Color.White.copy(alpha = 0.7f),
                height = 6.dp,
            )
        }
    }
}

@Composable
fun WellnessScoreCard(score: Int, trend: Int, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    SectionCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceL)) {
            ProgressRing(progress = score / 100f, color = colors.primary, modifier = Modifier.size(84.dp)) {
                Text(text = score.toString(), style = MaterialTheme.typography.headlineMedium, color = colors.textTitle)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_wellness_score),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textTitle,
                )
                Text(
                    text = stringResource(R.string.stats_wellness_score_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (trend >= 0) {
                        stringResource(R.string.stats_trend_up, trend)
                    } else {
                        stringResource(R.string.stats_trend_down, -trend)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (trend >= 0) colors.primaryDark else colors.steps,
                )
            }
        }
    }
}

@Composable
fun HistoryEntryCard(state: AppState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    SectionCard(modifier = modifier, onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(AppTheme.dimens.spaceM)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM)) {
            IconCircle(icon = com.bloomit.android.R.drawable.ic_calendar, tint = colors.primaryDark, background = colors.primaryContainer)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textTitle,
                )
                Text(
                    text = stringResource(
                        if (state.isPremium) R.string.history_entry_premium else R.string.history_entry_free,
                        state.recordStreak,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textMuted)
        }
    }
}

// Mean completion of the visible habits, each capped at 100 percent
fun AppState.wellnessScore(daysAgoStart: Int, count: Int): Int {
    val all = recentDays(daysAgoStart + count)
    val window = all.take(count).filter { it.hasData }
    if (window.isEmpty() || visibleHabits.isEmpty()) return 0
    val average = window.map { day ->
        visibleHabits.map { habit -> (day.value(habit) / goal(habit)).coerceIn(0f, 1f) }.average()
    }.average()
    return (average * 100).roundToInt()
}

@Composable
fun HabitMiniGrid(habits: List<Habit>, state: AppState, now: Long, onOpenHabit: (Habit) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM)) {
        habits.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM)) {
                row.forEach { habit ->
                    HabitMiniCard(habit, state, now, onClick = { onOpenHabit(habit) }, modifier = Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
