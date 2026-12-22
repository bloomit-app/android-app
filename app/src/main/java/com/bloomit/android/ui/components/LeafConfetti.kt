package com.bloomit.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Rain of leaves and petals for celebrations */

private class Leaf(
    val x: Float,
    val delay: Float,
    val speed: Float,
    val drift: Float,
    val spin: Float,
    val size: Float,
    val color: Color,
)

// Leaf of 1 by 0.4 units, scaled when drawn
private val LeafPath = Path().apply {
    moveTo(0f, 0f)
    cubicTo(0.18f, -0.32f, 0.62f, -0.44f, 1f, -0.22f)
    cubicTo(0.74f, 0.1f, 0.3f, 0.2f, 0f, 0f)
    close()
}

// Plays again for each new trigger value, draws nothing while trigger is 0
@Composable
fun LeafConfetti(
    trigger: Int,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(
        Color(0xFF92C548), Color(0xFF6BA125), Color(0xFFA6D65F), Color(0xFFF7B9D0), Color(0xFFF6C94C),
    ),
    count: Int = 42,
    durationMillis: Int = 2_600,
) {
    if (trigger == 0) return
    val leaves = remember(trigger) {
        val random = Random(trigger)
        List(count) {
            Leaf(
                x = random.nextFloat(),
                delay = random.nextFloat() * 0.35f,
                speed = 0.75f + random.nextFloat() * 0.5f,
                drift = 10f + random.nextFloat() * 26f,
                spin = (random.nextFloat() - 0.5f) * 720f,
                size = 12f + random.nextFloat() * 12f,
                color = colors[random.nextInt(colors.size)],
            )
        }
    }
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.animateTo(1f, tween(durationMillis, easing = LinearEasing))
    }
    Canvas(modifier = modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        leaves.forEach { leaf ->
            val local = ((t - leaf.delay) / (1f - leaf.delay)).coerceIn(0f, 1f) * leaf.speed
            if (local <= 0f || local >= 1f) return@forEach
            val y = -40.dp.toPx() + local * (size.height + 80.dp.toPx())
            val x = leaf.x * size.width + sin(local * 3f * PI.toFloat()) * leaf.drift.dp.toPx()
            val leafScale = leaf.size.dp.toPx()
            val alpha = if (local > 0.8f) ((1f - local) / 0.2f).coerceIn(0f, 1f) else 1f
            withTransform({
                translate(left = x, top = y)
                rotate(degrees = leaf.spin * local, pivot = Offset.Zero)
                scale(scaleX = leafScale, scaleY = leafScale, pivot = Offset.Zero)
            }) {
                drawPath(LeafPath, leaf.color.copy(alpha = alpha))
            }
        }
    }
}
