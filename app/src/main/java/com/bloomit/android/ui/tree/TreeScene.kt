package com.bloomit.android.ui.tree

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.DayPeriod
import com.bloomit.android.data.model.DuoPartner
import com.bloomit.android.data.model.TreeDecor
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeSpecies
import com.bloomit.android.data.model.TreeStage
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.ui.components.LeafConfetti
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.theme.HillBottomShape
import kotlin.math.roundToInt

/** Tree banner of the home screen, and the labels of stages, species and decors */

@StringRes
fun TreeStage.labelRes(): Int = when (this) {
    TreeStage.SEED -> R.string.stage_seed
    TreeStage.SPROUT -> R.string.stage_sprout
    TreeStage.SAPLING -> R.string.stage_sapling
    TreeStage.YOUNG_TREE -> R.string.stage_young_tree
    TreeStage.TREE -> R.string.stage_tree
    TreeStage.BLOOMING -> R.string.stage_blooming
}

@StringRes
fun TreeSpecies.labelRes(): Int = when (this) {
    TreeSpecies.OAK -> R.string.species_oak
    TreeSpecies.CHERRY -> R.string.species_cherry
    TreeSpecies.MAPLE -> R.string.species_maple
    TreeSpecies.JACARANDA -> R.string.species_jacaranda
}

@StringRes
fun TreeDecor.labelRes(): Int = when (this) {
    TreeDecor.MEADOW -> R.string.decor_meadow
    TreeDecor.MOUNTAIN -> R.string.decor_mountain
    TreeDecor.SEASIDE -> R.string.decor_seaside
    TreeDecor.FOREST -> R.string.decor_forest
    TreeDecor.WINTER -> R.string.decor_winter
}

// collapseFraction goes from 0 (full size) to 1 (smallest size while scrolling)
@Composable
fun TreeScene(
    stage: TreeStage,
    health: TreeHealth,
    species: TreeSpecies,
    decor: TreeDecor,
    streakDays: Int,
    onTreeClick: () -> Unit,
    modifier: Modifier = Modifier,
    partner: DuoPartner? = null,
    celebrationTrigger: Int = 0,
    collapseFraction: Float = 0f,
    period: DayPeriod = rememberDayPeriod(),
) {
    val sky = period.sky()
    val stageLabel = stringResource(stage.labelRes())
    val treeDescription = stringResource(
        if (health == TreeHealth.WILTED) R.string.tree_description_wilted else R.string.tree_description,
        stageLabel,
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(HillBottomShape),
    ) {
        val sceneHeight = maxHeight
        Canvas(modifier = Modifier.matchParentSize()) { drawScenery(decor, period) }

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = AppTheme.dimens.spaceS),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.home_streak_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = sky.content,
                    modifier = Modifier.collapsible(1f - collapseFraction * 2f),
                )
                val numberScale = 1f - collapseFraction * 0.35f
                if (partner != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(56.dp),
                        modifier = Modifier.scaled(numberScale),
                    ) {
                        StreakCount(streakDays, stringResource(R.string.home_streak_you), sky.content)
                        StreakCount(partner.streakDays, partner.name, sky.content)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.scaled(numberScale)) {
                        Text(
                            text = streakDays.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            color = sky.content,
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_leaf),
                            contentDescription = null,
                            tint = if (health == TreeHealth.WILTED) Color(0xFFB5A44E) else AppTheme.colors.primary,
                            modifier = Modifier
                                .padding(start = AppTheme.dimens.spaceXs)
                                .size(34.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = sceneHeight * 0.075f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = stringResource(R.string.tree_open_evolution),
                        role = Role.Button,
                        onClick = onTreeClick,
                    )
                    .semantics { contentDescription = treeDescription },
                contentAlignment = Alignment.BottomCenter,
            ) {
                if (partner != null) {
                    Row(
                        modifier = Modifier.fillMaxHeight(0.94f),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        TreeArt(
                            stage = stage,
                            health = health,
                            species = species,
                            modifier = Modifier
                                .fillMaxHeight(0.92f)
                                .offset(x = 14.dp),
                        )
                        TreeArt(
                            stage = partner.stage,
                            health = partner.health,
                            species = species,
                            modifier = Modifier
                                .fillMaxHeight()
                                .offset(x = (-14).dp),
                        )
                    }
                } else {
                    TreeArt(
                        stage = stage,
                        health = health,
                        species = species,
                        modifier = Modifier.fillMaxHeight(),
                    )
                }
            }
        }

        StagePill(
            text = stageLabel,
            darkDecor = sky.isDark,
            onClick = onTreeClick,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = AppTheme.dimens.screenPadding, bottom = sceneHeight * 0.12f)
                .graphicsLayer { alpha = 1f - collapseFraction },
        )

        LeafConfetti(trigger = celebrationTrigger, modifier = Modifier.matchParentSize())
    }
}

// Fades and folds an element while the scene collapses
private fun Modifier.collapsible(visibility: Float): Modifier {
    val value = visibility.coerceIn(0f, 1f)
    return this
        .graphicsLayer { alpha = value }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, (placeable.height * value).roundToInt()) { placeable.placeRelative(0, 0) }
        }
}

private fun Modifier.scaled(scale: Float): Modifier = this
    .graphicsLayer {
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0.5f, 0f)
    }
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, (placeable.height * scale).roundToInt()) { placeable.placeRelative(0, 0) }
    }

@Composable
private fun StreakCount(value: Int, caption: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value.toString(), style = MaterialTheme.typography.displayLarge, color = color)
        Text(
            text = caption,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.offset(y = (-6).dp),
        )
    }
}

@Composable
private fun StagePill(text: String, darkDecor: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (darkDecor) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.78f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_seedling),
            contentDescription = null,
            tint = if (darkDecor) Color.White else AppTheme.colors.primaryDark,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (darkDecor) Color.White else AppTheme.colors.primaryDeep,
        )
    }
}

@Preview(showBackground = true, heightDp = 380)
@Composable
private fun TreeScenePreview() {
    BloomItTheme {
        TreeScene(
            stage = TreeStage.TREE,
            health = TreeHealth.HEALTHY,
            species = TreeSpecies.OAK,
            decor = TreeDecor.MEADOW,
            streakDays = 25,
            onTreeClick = {},
            modifier = Modifier.height(380.dp),
        )
    }
}

@Preview(name = "Duo at night by the sea", showBackground = true, heightDp = 380)
@Composable
private fun TreeSceneDuoPreview() {
    BloomItTheme {
        TreeScene(
            stage = TreeStage.TREE,
            health = TreeHealth.HEALTHY,
            species = TreeSpecies.CHERRY,
            decor = TreeDecor.SEASIDE,
            streakDays = 25,
            partner = PreviewData.previewPremiumState.duoPartner,
            onTreeClick = {},
            period = DayPeriod.NIGHT,
            modifier = Modifier.height(380.dp),
        )
    }
}
