package com.bloomit.android.ui.screen.stats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.Habit
import com.bloomit.android.ui.components.SegmentedToggle
import com.bloomit.android.ui.components.StatTile
import com.bloomit.android.ui.components.StatTileRow
import com.bloomit.android.ui.habit.averageOf
import com.bloomit.android.ui.habit.daysReached
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.util.formatValue

/** Parts shared by the detail statistics screens: chart header and period summary */

enum class ChartRange(val days: Int) { WEEK(7), MONTH(30) }

// For free users the 30 day choice shows a lock and opens the Premium offer
@Composable
fun ChartCardHeader(
    title: String,
    subtitle: String,
    range: ChartRange,
    isPremium: Boolean,
    accent: Color,
    onRangeChange: (ChartRange) -> Unit,
    onLockedRange: () -> Unit,
) {
    Row(verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = AppTheme.colors.textTitle,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = AppTheme.colors.textSecondary,
            )
        }
        SegmentedToggle(
            options = listOf(stringResource(R.string.range_week), stringResource(R.string.range_month)),
            selectedIndex = range.ordinal,
            onSelect = { index ->
                val target = ChartRange.entries[index]
                if (target == ChartRange.MONTH && !isPremium) onLockedRange() else onRangeChange(target)
            },
            accent = accent,
            lockedIndexes = if (isPremium) emptySet() else setOf(ChartRange.MONTH.ordinal),
        )
    }
    Spacer(Modifier.height(AppTheme.dimens.spaceM))
}

@Composable
fun PeriodSummaryRow(habit: Habit, days: List<DayRecord>, state: AppState, accent: Color) {
    val withData = days.filter { it.hasData }
    val best = withData.maxOfOrNull { it.value(habit) } ?: 0f
    StatTileRow {
        StatTile(
            label = stringResource(R.string.summary_average),
            value = habit.formatValue(days.averageOf(habit)),
            accentColor = accent,
            containerColor = AppTheme.colors.surface,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.summary_best),
            value = habit.formatValue(best),
            accentColor = accent,
            containerColor = AppTheme.colors.surface,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.summary_reached),
            value = "${days.daysReached(habit, state.goal(habit))}/${withData.size.coerceAtLeast(1)}",
            accentColor = accent,
            containerColor = AppTheme.colors.surface,
            modifier = Modifier.weight(1f),
        )
    }
}
