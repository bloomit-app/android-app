package com.bloomit.android.ui.tree

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeSpecies
import com.bloomit.android.data.model.TreeStage
import kotlin.math.min

/** Draws the tree for a stage, health and species, with a soft sway and a pop on changes */

// One shape of the tree, in TreeGeometry coordinates
internal sealed interface TreeShape {
    data class Circle(val cx: Float, val cy: Float, val r: Float, val top: TreeRole, val bottom: TreeRole) : TreeShape
    data class Fill(val pathData: String, val role: TreeRole) : TreeShape
}

@Immutable
private data class TreeLook(val stage: TreeStage, val health: TreeHealth, val species: TreeSpecies)

// Roles that stay still when the tree sways (ground, grass, seed)
private val StaticRoles = setOf(
    TreeRole.GROUND, TreeRole.GRASS_DARK, TreeRole.GRASS_MID, TreeRole.SOIL, TreeRole.SOIL_DARK,
    TreeRole.SEED, TreeRole.SEED_LIGHT, TreeRole.FALLEN, TreeRole.FALLEN_DARK,
)
private val Pivot = Offset(104f, 207f)

internal class PreparedShape(val shape: TreeShape, val path: Path?, val isStatic: Boolean)

internal fun prepareTree(stage: TreeStage, health: TreeHealth): List<PreparedShape> =
    TreeGeometry.shapes(stage, health).map { shape ->
        when (shape) {
            is TreeShape.Circle -> PreparedShape(shape, null, isStatic = shape.cy > 200f)
            is TreeShape.Fill -> PreparedShape(
                shape,
                PathParser().parsePathString(shape.pathData).toPath(),
                isStatic = shape.role in StaticRoles,
            )
        }
    }

internal fun treePalette(species: TreeSpecies, health: TreeHealth): Map<TreeRole, Color> =
    TreePalettes.palette(species, health)

@Composable
fun TreeArt(
    stage: TreeStage,
    health: TreeHealth,
    modifier: Modifier = Modifier,
    species: TreeSpecies = TreeSpecies.OAK,
    animated: Boolean = true,
) {
    val swayAmplitude = when {
        !animated -> 0f
        health == TreeHealth.WILTED -> 0.4f
        else -> 1.2f
    }
    val transition = rememberInfiniteTransition(label = "sway")
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3_400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "swayValue",
    )

    Crossfade(
        targetState = TreeLook(stage, health, species),
        animationSpec = tween(durationMillis = if (animated) 650 else 0),
        modifier = modifier.aspectRatio(TreeGeometry.VIEWPORT_WIDTH / TreeGeometry.VIEWPORT_HEIGHT),
        label = "treeLook",
    ) { look ->
        val shapes = remember(look.stage, look.health) { prepareTree(look.stage, look.health) }
        val palette = remember(look.species, look.health) { treePalette(look.species, look.health) }
        val pop = remember(look) { Animatable(if (animated) 0.9f else 1f) }
        LaunchedEffect(look) {
            pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    transformOrigin = TransformOrigin(0.5f, 0.96f)
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawTree(shapes, palette, sway * swayAmplitude)
            }
        }
    }
}

// Fits the tree in area, centered and standing on its bottom edge
internal fun DrawScope.drawTree(
    shapes: List<PreparedShape>,
    palette: Map<TreeRole, Color>,
    swayDegrees: Float,
    area: Size = size,
    origin: Offset = Offset.Zero,
) {
    val factor = min(area.width / TreeGeometry.VIEWPORT_WIDTH, area.height / TreeGeometry.VIEWPORT_HEIGHT)
    val dx = origin.x + (area.width - TreeGeometry.VIEWPORT_WIDTH * factor) / 2f
    val dy = origin.y + area.height - TreeGeometry.VIEWPORT_HEIGHT * factor
    withTransform({
        translate(left = dx, top = dy)
        scale(scaleX = factor, scaleY = factor, pivot = Offset.Zero)
    }) {
        shapes.forEach { prepared ->
            val degrees = if (prepared.isStatic) 0f else swayDegrees
            rotate(degrees = degrees, pivot = Pivot) {
                when (val shape = prepared.shape) {
                    is TreeShape.Circle -> {
                        val top = palette.getValue(shape.top)
                        val bottom = palette.getValue(shape.bottom)
                        drawCircle(
                            brush = Brush.verticalGradient(
                                colors = listOf(top, bottom),
                                startY = shape.cy - shape.r,
                                endY = shape.cy + shape.r,
                            ),
                            radius = shape.r,
                            center = Offset(shape.cx, shape.cy),
                        )
                    }
                    is TreeShape.Fill -> drawPath(
                        path = prepared.path ?: return@rotate,
                        color = palette.getValue(shape.role),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFD6F2F2, widthDp = 640)
@Composable
private fun TreeArtStagesPreview() {
    androidx.compose.foundation.layout.Row {
        TreeStage.entries.forEach { stage ->
            TreeArt(stage = stage, health = TreeHealth.HEALTHY, animated = false, modifier = Modifier.height(120.dp))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFD6F2F2, widthDp = 640)
@Composable
private fun TreeArtWiltedPreview() {
    androidx.compose.foundation.layout.Row {
        TreeStage.entries.forEach { stage ->
            TreeArt(stage = stage, health = TreeHealth.WILTED, animated = false, modifier = Modifier.height(120.dp))
        }
    }
}
