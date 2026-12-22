package com.bloomit.android.ui.screen.wellness

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.bloomit.android.ui.components.IconCircle
import com.bloomit.android.ui.components.PillButton
import com.bloomit.android.ui.components.ProgressBar
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.components.SectionTitle
import com.bloomit.android.ui.habit.displayProgress
import com.bloomit.android.ui.habit.displayValue
import com.bloomit.android.ui.habit.rememberNow
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.tree.TreeArt
import com.bloomit.android.ui.tree.SceneryPreview
import com.bloomit.android.ui.tree.rememberDayPeriod
import com.bloomit.android.ui.tree.labelRes
import com.bloomit.android.util.formatProgress

/** Premium space that replaces the Premium tab: the 4 extra habits, the shared tree and the garden */

@Composable
fun WellnessScreen(
    state: AppState,
    actions: BloomItActions,
    duo: DuoHandlers,
    busy: Boolean,
    onOpenHabit: (Habit) -> Unit,
    onStartBreathing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = AppTheme.dimens
    val now = rememberNow()
    var showDuo by rememberSaveable { mutableStateOf(false) }
    var showGarden by rememberSaveable { mutableStateOf(false) }

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = false),
        modifier = modifier,
        background = AppTheme.colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.wellness_title),
                subtitle = stringResource(R.string.wellness_subtitle),
                icon = R.drawable.ic_lotus,
                collapseFraction = fraction,
                modifier = heightModifier,
            )
        },
    ) {

        Column(
            modifier = Modifier.padding(horizontal = dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            SectionTitle(text = stringResource(R.string.wellness_activities))
            Habit.premium.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
                ) {
                    row.forEach { habit ->
                        ActivityTile(
                            habit = habit,
                            state = state,
                            now = now,
                            actions = actions,
                            onOpen = { onOpenHabit(habit) },
                            onStartBreathing = onStartBreathing,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
            ) {
                DuoCard(
                    state = state,
                    onClick = { showDuo = true },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                GardenCard(
                    state = state,
                    onClick = { showGarden = true },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            Spacer(Modifier.height(dimens.spaceL))
        }
    }

    if (showDuo) DuoSheet(state = state, handlers = duo, busy = busy, onDismiss = { showDuo = false })
    if (showGarden) GardenSheet(state = state, actions = actions, onDismiss = { showGarden = false })
}

// Shows an activate button instead of the quick action when the habit is off
@Composable
private fun ActivityTile(
    habit: Habit,
    state: AppState,
    now: Long,
    actions: BloomItActions,
    onOpen: () -> Unit,
    onStartBreathing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = habit.style()
    val active = habit in state.activeHabits
    Card(
        onClick = onOpen,
        modifier = modifier,
        shape = RoundedCornerShape(AppTheme.dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = style.container),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppTheme.dimens.spaceM),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconCircle(icon = style.icon, tint = style.color, background = Color.White.copy(alpha = 0.65f), size = 36.dp)
                Text(
                    text = stringResource(style.category),
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textTitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = habit.formatProgress(state.displayValue(habit, now), state.goal(habit)),
                style = MaterialTheme.typography.labelMedium,
                color = AppTheme.colors.textSecondary,
                maxLines = 1,
            )
            ProgressBar(
                progress = state.displayProgress(habit, now),
                color = style.color,
                trackColor = Color.White.copy(alpha = 0.7f),
                height = 6.dp,
            )
            Spacer(Modifier.weight(1f))
            when {
                !active -> PillButton(
                    text = stringResource(R.string.wellness_activate),
                    onClick = { actions.setHabitActive(habit, true) },
                    color = style.color,
                )
                habit == Habit.NUTRITION -> PillButton(
                    text = stringResource(R.string.quick_add_nutrition),
                    onClick = { actions.addToHabit(Habit.NUTRITION, 1f) },
                    color = style.color,
                    icon = Icons.Rounded.Add,
                )
                habit == Habit.FASTING -> PillButton(
                    text = stringResource(if (state.isFasting) R.string.fasting_stop_short else R.string.fasting_start_short),
                    onClick = { if (state.isFasting) actions.stopFasting() else actions.startFasting() },
                    color = style.color,
                    icon = if (state.isFasting) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                )
                habit == Habit.BREATHING -> PillButton(
                    text = stringResource(R.string.breathing_start_short),
                    onClick = onStartBreathing,
                    color = style.color,
                    icon = Icons.Rounded.PlayArrow,
                )
                else -> PillButton(
                    text = stringResource(R.string.sleep_log_short),
                    onClick = onOpen,
                    color = style.color,
                    icon = null,
                )
            }
        }
    }
}

@Composable
private fun DuoCard(state: AppState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val partner = state.duoPartner
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(AppTheme.dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = AppTheme.colors.surface),
    ) {
        Column(modifier = Modifier.padding(AppTheme.dimens.spaceM), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(AppTheme.colors.skyBottom, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    TreeArt(
                        stage = state.treeStage,
                        health = state.treeHealth,
                        species = state.effectiveSpecies,
                        animated = false,
                        modifier = Modifier.height(54.dp).offset(x = 6.dp),
                    )
                    if (partner != null) {
                        TreeArt(
                            stage = partner.stage,
                            health = partner.health,
                            species = state.effectiveSpecies,
                            animated = false,
                            modifier = Modifier.height(58.dp).offset(x = (-6).dp),
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.duo_title),
                style = MaterialTheme.typography.titleSmall,
                color = AppTheme.colors.textTitle,
            )
            Text(
                text = if (partner != null) {
                    stringResource(R.string.duo_with, partner.name)
                } else {
                    stringResource(R.string.duo_invite_short)
                },
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GardenCard(state: AppState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val period = rememberDayPeriod()
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(AppTheme.dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = AppTheme.colors.surface),
    ) {
        Column(modifier = Modifier.padding(AppTheme.dimens.spaceM), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SceneryPreview(decor = state.effectiveDecor, period = period, modifier = Modifier.matchParentSize())
                TreeArt(
                    stage = TreeStage.TREE,
                    health = TreeHealth.HEALTHY,
                    species = state.effectiveSpecies,
                    animated = false,
                    modifier = Modifier.height(58.dp),
                )
            }
            Text(
                text = stringResource(R.string.garden_title),
                style = MaterialTheme.typography.titleSmall,
                color = AppTheme.colors.textTitle,
            )
            Text(
                text = stringResource(
                    R.string.garden_current,
                    stringResource(state.effectiveSpecies.labelRes()),
                    stringResource(state.effectiveDecor.labelRes()),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun WellnessScreenPreview() {
    BloomItTheme {
        WellnessScreen(
            state = PreviewData.previewPremiumState,
            actions = NoOpActions,
            duo = DuoHandlers.None,
            busy = false,
            onOpenHabit = {},
            onStartBreathing = {},
        )
    }
}
