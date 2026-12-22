package com.bloomit.android.ui.screen.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.data.repository.NoOpActions
import com.bloomit.android.ui.components.IconCircle
import com.bloomit.android.ui.components.LocalSnackbarHostState
import com.bloomit.android.ui.components.PremiumBadge
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.components.SectionTitle
import com.bloomit.android.ui.components.Stepper
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.util.formatGoal
import com.bloomit.android.util.formatValueWithUnit
import kotlinx.coroutines.launch

/** My habits screen: turn habits on or off and change their goals */

@Composable
fun HabitsScreen(
    state: AppState,
    actions: BloomItActions,
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = AppTheme.dimens
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val keepOneMessage = stringResource(R.string.habits_keep_one)
    var editedHabit by rememberSaveable { mutableStateOf<Habit?>(null) }
    val available = Habit.entries.filter { state.isAvailable(it) }
    val activeCount = state.visibleHabits.size

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = true),
        modifier = modifier,
        background = AppTheme.colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.habits_title),
                subtitle = stringResource(
                    if (state.isPremium) R.string.habits_subtitle_premium else R.string.habits_subtitle_free,
                    activeCount,
                    available.size,
                ),
                icon = R.drawable.ic_seedling,
                onBack = onBack,
                collapseFraction = fraction,
                modifier = heightModifier,
            )
        },
    ) {

        Column(
            modifier = Modifier.padding(horizontal = dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceS),
        ) {
            SectionTitle(text = stringResource(if (state.isPremium) R.string.habits_section_all else R.string.habits_section_active))
            available.forEach { habit ->
                HabitRow(
                    habit = habit,
                    subtitle = stringResource(R.string.habits_goal, habit.formatGoal(state.goal(habit))),
                    onClick = { editedHabit = habit },
                ) {
                    Switch(
                        checked = habit in state.activeHabits,
                        onCheckedChange = { checked ->
                            if (!actions.setHabitActive(habit, checked)) {
                                scope.launch { snackbar.showSnackbar(keepOneMessage) }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AppTheme.colors.primary,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = AppTheme.colors.track,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }

            if (!state.isPremium) {
                SectionTitle(
                    text = stringResource(R.string.habits_section_premium),
                    modifier = Modifier.padding(top = dimens.spaceS),
                )
                Habit.premium.forEach { habit ->
                    HabitRow(
                        habit = habit,
                        subtitle = stringResource(habit.style().description),
                        onClick = onOpenPremium,
                    ) {
                        PremiumBadge()
                    }
                }
            }
            Spacer(Modifier.height(dimens.spaceL))
        }
    }

    editedHabit?.let { habit ->
        GoalSheet(
            habit = habit,
            initialGoal = state.goal(habit),
            onSave = { goal ->
                actions.setGoal(habit, goal)
                editedHabit = null
            },
            onDismiss = { editedHabit = null },
        )
    }
}

@Composable
private fun HabitRow(
    habit: Habit,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val style = habit.style()
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppTheme.dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = AppTheme.colors.surface),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppTheme.dimens.spaceM, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM),
        ) {
            IconCircle(icon = style.icon, tint = style.color, background = style.container, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(style.category),
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textTitle,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            trailing()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalSheet(
    habit: Habit,
    initialGoal: Float,
    onSave: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = habit.style()
    var goal by remember(habit) { mutableFloatStateOf(initialGoal) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppTheme.dimens.screenPadding)
                .padding(bottom = AppTheme.dimens.spaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceL),
        ) {
            IconCircle(icon = style.icon, tint = style.color, background = style.container, size = 56.dp)
            Text(
                text = stringResource(R.string.goal_sheet_title, stringResource(style.category)),
                style = MaterialTheme.typography.headlineSmall,
                color = AppTheme.colors.textTitle,
            )
            Stepper(
                valueText = habit.formatValueWithUnit(goal),
                onDecrease = { goal = (goal - habit.goalStep).coerceAtLeast(habit.minGoal) },
                onIncrease = { goal = (goal + habit.goalStep).coerceAtMost(habit.maxGoal) },
                color = style.color,
                canDecrease = goal > habit.minGoal,
                canIncrease = goal < habit.maxGoal,
            )
            PrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(goal) },
                icon = null,
                containerColor = style.color,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun HabitsScreenPreview() {
    BloomItTheme {
        HabitsScreen(state = PreviewData.previewState, actions = NoOpActions, onBack = {}, onOpenPremium = {})
    }
}
