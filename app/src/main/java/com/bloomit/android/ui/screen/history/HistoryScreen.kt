package com.bloomit.android.ui.screen.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.ui.components.IconCircle
import com.bloomit.android.ui.components.LockedFeatureCard
import com.bloomit.android.ui.components.ProgressBar
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.StatTile
import com.bloomit.android.ui.components.StatTileRow
import com.bloomit.android.ui.components.WeekChecks
import com.bloomit.android.ui.habit.averageOf
import com.bloomit.android.ui.habit.daysReached
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.util.formatValue
import kotlin.math.roundToInt

/** History screen: streak, record, validated days and averages (30 days with Premium) */

@Composable
fun HistoryScreen(
    state: AppState,
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val days = state.recentDays(state.historyWindow)
    val withData = days.filter { it.hasData && !it.isToday }
    val validated = withData.count { it.validated }

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = true),
        modifier = modifier,
        background = colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.history_title),
                subtitle = stringResource(if (state.isPremium) R.string.history_subtitle_premium else R.string.history_subtitle_free),
                icon = R.drawable.ic_chart_bars,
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.spaceM)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_flame),
                        contentDescription = null,
                        tint = Color(0xFFF08A3C),
                        modifier = Modifier.size(40.dp),
                    )
                    Column {
                        Text(
                            text = pluralStringResource(R.plurals.history_streak, state.currentStreak, state.currentStreak),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textTitle,
                        )
                        Text(
                            text = pluralStringResource(R.plurals.history_record, state.recordStreak, state.recordStreak),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            SectionCard {
                if (state.isPremium) {
                    MonthCalendar(days = days)
                } else {
                    WeekChecks(days = days)
                }
            }

            StatTileRow {
                StatTile(
                    label = stringResource(R.string.history_validated_days),
                    value = "$validated / ${withData.size}",
                    accentColor = colors.primary,
                    containerColor = colors.primaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(R.string.history_steps_average),
                    value = Habit.STEPS.formatValue(withData.averageOf(Habit.STEPS)),
                    accentColor = colors.steps,
                    containerColor = colors.stepsContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(R.string.history_water_average),
                    value = Habit.WATER.formatValue(withData.averageOf(Habit.WATER)),
                    accentColor = colors.hydration,
                    containerColor = colors.hydrationContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.isPremium) {
                SectionCard {
                    Text(
                        text = stringResource(R.string.history_success_by_habit),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textTitle,
                    )
                    Spacer(Modifier.height(dimens.spaceM))
                    Column(verticalArrangement = Arrangement.spacedBy(dimens.spaceM)) {
                        state.visibleHabits.forEach { habit ->
                            val style = habit.style()
                            val rate = if (withData.isEmpty()) 0f else withData.daysReached(habit, state.goal(habit)).toFloat() / withData.size
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.spaceM)) {
                                IconCircle(icon = style.icon, tint = style.color, background = style.container, size = 32.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(style.category),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textPrimary,
                                    )
                                    ProgressBar(progress = rate, color = style.color, height = 6.dp)
                                }
                                Text(
                                    text = stringResource(R.string.stats_percent, (rate * 100).roundToInt()),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.color,
                                    modifier = Modifier.width(44.dp),
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }
                }
            } else {
                LockedFeatureCard(
                    title = stringResource(R.string.history_locked_title),
                    text = stringResource(R.string.history_locked_text),
                    onClick = onOpenPremium,
                )
            }
            Spacer(Modifier.height(dimens.spaceL))
        }
    }
}

@Composable
private fun MonthCalendar(days: List<DayRecord>) {
    val colors = AppTheme.colors
    val labels = stringArrayResource(R.array.days_short)
    val leading = days.firstOrNull()?.dayOfWeek ?: 0
    val cells: List<DayRecord?> = List(leading) { null } + days

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until 7).forEach { index ->
                    val day = week.getOrNull(index)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(
                                color = when {
                                    day == null -> Color.Transparent
                                    day.validated -> colors.primary
                                    day.isToday -> colors.primaryContainer
                                    day.hasData -> colors.stepsContainer
                                    else -> colors.divider
                                },
                                shape = RoundedCornerShape(8.dp),
                            )
                            .then(
                                if (day?.isToday == true) {
                                    Modifier.border(2.dp, colors.primary, RoundedCornerShape(8.dp))
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(colors.primary, stringResource(R.string.history_legend_validated))
            Legend(colors.stepsContainer, stringResource(R.string.history_legend_missed))
            Legend(colors.divider, stringResource(R.string.history_legend_empty))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.textSecondary)
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun HistoryScreenPreview() {
    BloomItTheme { HistoryScreen(state = PreviewData.previewState, onBack = {}, onOpenPremium = {}) }
}

@Preview(name = "Premium", showBackground = true, heightDp = 1100)
@Composable
private fun HistoryScreenPremiumPreview() {
    BloomItTheme { HistoryScreen(state = PreviewData.previewPremiumState, onBack = {}, onOpenPremium = {}) }
}
