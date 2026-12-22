package com.bloomit.android.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeStage
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.data.repository.NoOpActions
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.MetricProgressCard
import com.bloomit.android.ui.components.PillButton
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.SectionTitle
import com.bloomit.android.ui.habit.displayProgress
import com.bloomit.android.ui.habit.displayValue
import com.bloomit.android.ui.habit.quickAddLabel
import com.bloomit.android.ui.habit.rememberNow
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.tree.TreeEvolutionSheet
import com.bloomit.android.ui.tree.TreeScene
import com.bloomit.android.util.formatProgress

/** Home: the tree and its streak, then one card per active habit */

// The scene fits the screen with the 2 free habits, with more habits it shrinks while scrolling
@Composable
fun HomeScreen(
    state: AppState,
    actions: BloomItActions,
    onOpenHabit: (Habit) -> Unit,
    onManageHabits: () -> Unit,
    modifier: Modifier = Modifier,
    stepsPermissionMissing: Boolean = false,
    onAllowSteps: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val haptic = LocalHapticFeedback.current
    val now = rememberNow()
    var showEvolution by rememberSaveable { mutableStateOf(false) }

    // Small party when the day was just validated
    var celebration by remember { mutableIntStateOf(0) }
    var wasValidated by remember { mutableStateOf(state.todayValidated) }
    LaunchedEffect(state.todayValidated) {
        if (state.todayValidated && !wasValidated) {
            celebration++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasValidated = state.todayValidated
    }

    val habits = state.visibleHabits

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val contentHeight = 150.dp + (dimens.metricCardHeight + dimens.spaceM) * habits.size
        val sceneHeight = (maxHeight - contentHeight).coerceIn(300.dp, 470.dp)
        val collapsedHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 190.dp

        CollapsingHeaderLayout(
            collapsedHeight = minOf(collapsedHeight, sceneHeight),
            expandedHeight = sceneHeight,
            header = { fraction, heightModifier ->
                TreeScene(
                    stage = state.treeStage,
                    health = state.treeHealth,
                    species = state.effectiveSpecies,
                    decor = state.effectiveDecor,
                    streakDays = state.currentStreak,
                    partner = state.activeDuoPartner,
                    celebrationTrigger = celebration,
                    onTreeClick = { showEvolution = true },
                    collapseFraction = fraction,
                    modifier = heightModifier,
                )
            },
        ) {
            Column(
                modifier = Modifier.padding(horizontal = dimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
            ) {
                Column(
                    modifier = Modifier.padding(top = dimens.spaceS),
                    verticalArrangement = Arrangement.spacedBy(dimens.spaceXxs),
                ) {
                    Text(
                        text = stringResource(R.string.home_greeting, state.userName),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textTitle,
                    )
                    Text(
                        text = stringResource(taglineFor(state)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }

                if (stepsPermissionMissing && Habit.STEPS in habits) {
                    SectionCard(containerColor = colors.stepsContainer) {
                        Text(
                            text = stringResource(R.string.steps_permission_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textTitle,
                        )
                        Text(
                            text = stringResource(R.string.steps_permission_text),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(dimens.spaceS))
                        PillButton(
                            text = stringResource(R.string.steps_permission_allow),
                            onClick = onAllowSteps,
                            color = colors.steps,
                            icon = null,
                            filled = true,
                        )
                    }
                }

                SectionTitle(
                    text = stringResource(R.string.home_today),
                    action = stringResource(R.string.home_manage_habits),
                    onAction = onManageHabits,
                )

                habits.forEach { habit ->
                    val style = habit.style()
                    val canQuickAdd = habit == Habit.WATER || habit == Habit.NUTRITION
                    MetricProgressCard(
                        title = stringResource(style.title),
                        valueText = habit.formatProgress(state.displayValue(habit, now), state.goal(habit)),
                        progress = state.displayProgress(habit, now),
                        icon = style.icon,
                        accentColor = style.color,
                        containerColor = style.container,
                        done = state.isDone(habit),
                        onClick = { onOpenHabit(habit) },
                        quickAddLabel = if (canQuickAdd) stringResource(habit.quickAddLabel()) else null,
                        onQuickAdd = if (canQuickAdd) {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                actions.addToHabit(habit, if (habit == Habit.WATER) 0.25f else 1f)
                            }
                        } else {
                            null
                        },
                    )
                }
                Spacer(Modifier.height(dimens.spaceL))
            }
        }
    }

    if (showEvolution) {
        TreeEvolutionSheet(state = state, onDismiss = { showEvolution = false })
    }
}

private fun taglineFor(state: AppState): Int = when {
    state.todayValidated -> R.string.home_tagline_done
    state.treeHealth == TreeHealth.WILTED -> R.string.home_tagline_wilted
    state.treeStage == TreeStage.SEED && state.history.isEmpty() -> R.string.home_tagline_new
    else -> R.string.home_tagline
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun HomeScreenPreview() {
    BloomItTheme {
        HomeScreen(state = PreviewData.previewState, actions = NoOpActions, onOpenHabit = {}, onManageHabits = {})
    }
}

@Preview(name = "Shared tree (Premium)", showBackground = true, heightDp = 800)
@Composable
private fun HomeScreenDuoPreview() {
    BloomItTheme {
        HomeScreen(state = PreviewData.previewPremiumState, actions = NoOpActions, onOpenHabit = {}, onManageHabits = {})
    }
}
