package com.bloomit.android.ui.tree

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeStage
import com.bloomit.android.ui.components.ProgressBar
import com.bloomit.android.ui.theme.AppTheme

/** Bottom sheet with the current stage, the next one, all stages and the wilting rule */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeEvolutionSheet(state: AppState, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val stage = state.treeStage
    val next = stage.next
    val growth = state.effectiveGrowthDays

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.screenPadding)
                .navigationBarsPadding()
                .padding(bottom = dimens.spaceL),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            Text(
                text = stringResource(R.string.evolution_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textTitle,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.skyBottom, RoundedCornerShape(dimens.cardCorner))
                    .padding(dimens.spaceM),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
            ) {
                TreeArt(
                    stage = stage,
                    health = state.treeHealth,
                    species = state.effectiveSpecies,
                    modifier = Modifier.height(104.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(dimens.spaceXs),
                ) {
                    Text(
                        text = stringResource(stage.labelRes()),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textTitle,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.evolution_growth_days, growth, growth),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    if (next != null) {
                        val range = (next.minGrowthDays - stage.minGrowthDays).coerceAtLeast(1)
                        val remaining = next.minGrowthDays - growth
                        ProgressBar(
                            progress = (growth - stage.minGrowthDays).toFloat() / range,
                            color = colors.primary,
                            trackColor = colors.surface,
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.evolution_next_stage,
                                remaining,
                                remaining,
                                stringResource(next.labelRes()),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryDark,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.evolution_max_stage),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryDark,
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TreeStage.entries.forEach { item ->
                    val reached = item.ordinal <= stage.ordinal
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (reached) 1f else 0.38f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(modifier = Modifier.height(54.dp), contentAlignment = Alignment.BottomCenter) {
                            TreeArt(
                                stage = item,
                                health = TreeHealth.HEALTHY,
                                species = state.effectiveSpecies,
                                animated = false,
                                modifier = Modifier.height(54.dp),
                            )
                        }
                        Text(
                            text = stringResource(item.labelRes()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (item == stage) FontWeight.Bold else FontWeight.Medium,
                            color = if (item == stage) colors.primaryDeep else colors.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        Text(
                            text = pluralStringResource(R.plurals.evolution_threshold, item.minGrowthDays, item.minGrowthDays),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.lockedCard, RoundedCornerShape(dimens.cardCorner))
                    .padding(dimens.spaceM),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
            ) {
                TreeArt(
                    stage = stage.coerceAtLeastSapling(),
                    health = TreeHealth.WILTED,
                    species = state.effectiveSpecies,
                    animated = false,
                    modifier = Modifier.height(64.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.evolution_wilt_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTitle,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.evolution_wilt_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

private fun TreeStage.coerceAtLeastSapling(): TreeStage =
    if (ordinal < TreeStage.SAPLING.ordinal) TreeStage.SAPLING else this
