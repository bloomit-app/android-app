package com.bloomit.android.ui.tree

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.bloomit.android.data.model.DayPeriod
import com.bloomit.android.data.model.TreeDecor
import kotlinx.coroutines.delay
import java.time.LocalTime

/** Background of the tree: a sky that follows the hour, and a landscape per decor */

@Immutable
data class SkyColors(
    val top: Color,
    val bottom: Color,
    // Text and icons drawn on the sky
    val content: Color,
    val isDark: Boolean,
)

fun DayPeriod.sky(): SkyColors = when (this) {
    DayPeriod.MORNING -> SkyColors(Color(0xFF9ED7EE), Color(0xFFFFE2C6), Color(0xFF13283A), isDark = false)
    DayPeriod.NOON -> SkyColors(Color(0xFF7ECBF0), Color(0xFFD6F2F2), Color(0xFF13283A), isDark = false)
    DayPeriod.EVENING -> SkyColors(Color(0xFF5E5FA8), Color(0xFFFFB27F), Color.White, isDark = true)
    DayPeriod.NIGHT -> SkyColors(Color(0xFF121D42), Color(0xFF2E4A86), Color.White, isDark = true)
}

// Current part of the day, checked again every minute
@Composable
fun rememberDayPeriod(): DayPeriod {
    var period by remember { mutableStateOf(DayPeriod.ofHour(LocalTime.now().hour)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            period = DayPeriod.ofHour(LocalTime.now().hour)
        }
    }
    return period
}

@Composable
fun SceneryPreview(decor: TreeDecor, period: DayPeriod, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) { drawScenery(decor, period) }
}

// Landscape colors are tinted by the light of the moment
private fun Color.lit(period: DayPeriod): Color = when (period) {
    DayPeriod.MORNING -> lerp(this, Color(0xFFFFD9B0), 0.08f)
    DayPeriod.NOON -> this
    DayPeriod.EVENING -> lerp(this, Color(0xFFB85C55), 0.22f)
    DayPeriod.NIGHT -> lerp(this, Color(0xFF16224A), 0.58f)
}

internal fun DrawScope.drawScenery(decor: TreeDecor, period: DayPeriod) {
    val sky = period.sky()
    drawRect(Brush.verticalGradient(listOf(sky.top, sky.bottom)))
    drawSkyLights(period)
    when (decor) {
        TreeDecor.MEADOW -> drawMeadow(period)
        TreeDecor.MOUNTAIN -> drawMountain(period)
        TreeDecor.SEASIDE -> drawSeaside(period)
        TreeDecor.FOREST -> drawForest(period)
        TreeDecor.WINTER -> drawWinter(period)
    }
}

private val Stars = listOf(
    0.08f to 0.10f, 0.22f to 0.24f, 0.35f to 0.08f, 0.62f to 0.16f, 0.76f to 0.06f, 0.88f to 0.22f,
    0.14f to 0.40f, 0.9f to 0.38f, 0.48f to 0.30f, 0.70f to 0.34f, 0.04f to 0.30f, 0.55f to 0.05f,
)

private fun DrawScope.drawSkyLights(period: DayPeriod) {
    val w = size.width
    val h = size.height
    when (period) {
        DayPeriod.MORNING -> {
            drawCircle(Color(0xFFFFE6A8).copy(alpha = 0.55f), radius = w * 0.15f, center = Offset(w * 0.16f, h * 0.56f))
            drawCircle(Color(0xFFFFD27A), radius = w * 0.075f, center = Offset(w * 0.16f, h * 0.56f))
            drawCloud(Offset(w * 0.70f, h * 0.20f), w * 0.09f, Color.White.copy(alpha = 0.8f))
        }
        DayPeriod.NOON -> {
            drawCircle(Color(0xFFFFF3B0).copy(alpha = 0.5f), radius = w * 0.11f, center = Offset(w * 0.82f, h * 0.14f))
            drawCircle(Color(0xFFFFE070), radius = w * 0.06f, center = Offset(w * 0.82f, h * 0.14f))
            drawCloud(Offset(w * 0.22f, h * 0.22f), w * 0.10f, Color.White.copy(alpha = 0.9f))
            drawCloud(Offset(w * 0.58f, h * 0.36f), w * 0.07f, Color.White.copy(alpha = 0.75f))
        }
        DayPeriod.EVENING -> {
            drawCircle(Color(0xFFFFC46B).copy(alpha = 0.45f), radius = w * 0.2f, center = Offset(w * 0.80f, h * 0.60f))
            drawCircle(Color(0xFFFF9452), radius = w * 0.09f, center = Offset(w * 0.80f, h * 0.60f))
            Stars.take(3).forEach { (x, y) -> drawCircle(Color.White.copy(alpha = 0.6f), 1.5f, Offset(w * x, h * y)) }
        }
        DayPeriod.NIGHT -> {
            Stars.forEachIndexed { index, (x, y) ->
                drawCircle(Color.White.copy(alpha = 0.5f + (index % 3) * 0.17f), radius = 1.5f + (index % 2), center = Offset(w * x, h * y))
            }
            drawCircle(Color(0xFFFFF4C9), radius = w * 0.055f, center = Offset(w * 0.84f, h * 0.13f))
            drawCircle(period.sky().top, radius = w * 0.05f, center = Offset(w * 0.865f, h * 0.115f))
        }
    }
}

private fun DrawScope.drawCloud(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius, center)
    drawCircle(color, radius * 0.75f, center + Offset(-radius * 1.0f, radius * 0.25f))
    drawCircle(color, radius * 0.8f, center + Offset(radius * 1.0f, radius * 0.2f))
    drawRect(color, topLeft = center + Offset(-radius * 1.0f, radius * 0.25f), size = Size(radius * 2f, radius * 0.75f))
}

private fun DrawScope.frontHill(top: Color, bottom: Color) {
    val w = size.width
    val h = size.height
    drawOval(
        brush = Brush.verticalGradient(listOf(top, bottom), startY = h * 0.76f, endY = h),
        topLeft = Offset(-w * 0.25f, h * 0.76f),
        size = Size(w * 1.5f, h * 0.6f),
    )
}

private fun DrawScope.drawMeadow(period: DayPeriod) {
    val w = size.width
    val h = size.height
    val far = Color(0xFF9CD3C2).lit(period)
    drawOval(far, topLeft = Offset(w * 0.40f, h * 0.60f), size = Size(w * 0.95f, h * 0.5f))
    drawOval(far.copy(alpha = 0.75f), topLeft = Offset(-w * 0.35f, h * 0.66f), size = Size(w * 0.85f, h * 0.5f))
    frontHill(Color(0xFFA6D65F).lit(period), Color(0xFF7DB83A).lit(period))
}

private fun DrawScope.drawMountain(period: DayPeriod) {
    val w = size.width
    val h = size.height
    val back = Color(0xFF8E9FC2).lit(period)
    val front = Color(0xFF6C7FA6).lit(period)
    val snow = Color(0xFFF4F8FF).lit(period)

    // Far range
    drawPath(
        Path().apply {
            moveTo(-w * 0.05f, h * 0.72f)
            lineTo(w * 0.18f, h * 0.36f)
            lineTo(w * 0.32f, h * 0.55f)
            lineTo(w * 0.52f, h * 0.24f)
            lineTo(w * 0.74f, h * 0.52f)
            lineTo(w * 0.88f, h * 0.38f)
            lineTo(w * 1.05f, h * 0.60f)
            lineTo(w * 1.05f, h * 0.9f)
            lineTo(-w * 0.05f, h * 0.9f)
            close()
        },
        back,
    )
    // Snow caps of the highest peaks
    drawPath(
        Path().apply {
            moveTo(w * 0.52f, h * 0.24f)
            lineTo(w * 0.585f, h * 0.325f)
            lineTo(w * 0.55f, h * 0.31f)
            lineTo(w * 0.52f, h * 0.34f)
            lineTo(w * 0.49f, h * 0.30f)
            lineTo(w * 0.455f, h * 0.33f)
            close()
        },
        snow,
    )
    drawPath(
        Path().apply {
            moveTo(w * 0.18f, h * 0.36f)
            lineTo(w * 0.225f, h * 0.42f)
            lineTo(w * 0.19f, h * 0.41f)
            lineTo(w * 0.15f, h * 0.43f)
            close()
        },
        snow,
    )
    // Near range
    drawPath(
        Path().apply {
            moveTo(-w * 0.05f, h * 0.80f)
            lineTo(w * 0.10f, h * 0.58f)
            lineTo(w * 0.28f, h * 0.74f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.86f, h * 0.70f)
            lineTo(w * 1.05f, h * 0.62f)
            lineTo(w * 1.05f, h)
            lineTo(-w * 0.05f, h)
            close()
        },
        front,
    )
    // Small pines on the slope
    val pine = Color(0xFF3F6B4A).lit(period)
    listOf(0.08f to 0.80f, 0.14f to 0.79f, 0.84f to 0.79f, 0.91f to 0.78f).forEach { (x, y) ->
        drawPine(Offset(w * x, h * y), h * 0.07f, pine)
    }
    frontHill(Color(0xFF9CCB6A).lit(period), Color(0xFF6E9E45).lit(period))
}

private fun DrawScope.drawSeaside(period: DayPeriod) {
    val w = size.width
    val h = size.height
    val horizon = h * 0.62f
    val sea = Brush.verticalGradient(
        listOf(Color(0xFF3FA7C9).lit(period), Color(0xFF1F7FAE).lit(period)),
        startY = horizon,
        endY = h,
    )
    drawRect(sea, topLeft = Offset(0f, horizon), size = Size(w, h - horizon))
    // Light on the water
    val glint = when (period) {
        DayPeriod.NIGHT -> Color(0xFFFFF4C9).copy(alpha = 0.35f)
        DayPeriod.EVENING -> Color(0xFFFFB066).copy(alpha = 0.6f)
        else -> Color.White.copy(alpha = 0.55f)
    }
    listOf(0.04f to 0.45f, 0.09f to 0.30f, 0.14f to 0.18f).forEachIndexed { index, (dy, len) ->
        val y = horizon + h * dy
        val x = w * (0.62f + index * 0.04f)
        drawLine(glint, Offset(x, y), Offset(x + w * len * 0.3f, y), strokeWidth = 3f, cap = StrokeCap.Round)
    }
    // Waves
    val wave = Color.White.copy(alpha = 0.5f)
    listOf(0.12f to 0.70f, 0.40f to 0.74f, 0.78f to 0.69f).forEach { (x, y) ->
        drawArc(wave, 200f, 140f, false, Offset(w * x, h * y), Size(w * 0.08f, h * 0.04f), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
    }
    // Sailboat on the horizon
    val sail = Color(0xFFFDFBF3).lit(period)
    drawPath(
        Path().apply {
            moveTo(w * 0.24f, horizon - h * 0.005f)
            lineTo(w * 0.24f, horizon - h * 0.10f)
            lineTo(w * 0.285f, horizon - h * 0.005f)
            close()
        },
        sail,
    )
    drawRect(Color(0xFF8A4B2D).lit(period), topLeft = Offset(w * 0.215f, horizon - h * 0.005f), size = Size(w * 0.08f, h * 0.018f))
    // Gulls
    if (period != DayPeriod.NIGHT) {
        val gull = Color(0xFF3A4A5C).copy(alpha = 0.7f)
        listOf(0.36f to 0.22f, 0.44f to 0.28f).forEach { (x, y) ->
            val c = Offset(w * x, h * y)
            drawLine(gull, c, c + Offset(-w * 0.025f, -h * 0.015f), 2.5f, StrokeCap.Round)
            drawLine(gull, c, c + Offset(w * 0.025f, -h * 0.015f), 2.5f, StrokeCap.Round)
        }
    }
    frontHill(Color(0xFFF3DFA6).lit(period), Color(0xFFDDBD78).lit(period))
}

private fun DrawScope.drawForest(period: DayPeriod) {
    val w = size.width
    val h = size.height
    val back = Color(0xFF4E8F6A).lit(period)
    val mid = Color(0xFF2F6E4E).lit(period)
    drawRect(back.copy(alpha = 0.35f), topLeft = Offset(0f, h * 0.62f), size = Size(w, h * 0.38f))
    for (i in 0..9) {
        val x = w * (i / 9f)
        drawPine(Offset(x, h * 0.72f), h * (0.22f + (i % 3) * 0.04f), back)
    }
    for (i in 0..6) {
        val x = w * (0.05f + i / 6.5f)
        drawPine(Offset(x, h * 0.84f), h * (0.26f + (i % 2) * 0.05f), mid)
    }
    // Fireflies at night, light dust during the day
    val dots = if (period == DayPeriod.NIGHT || period == DayPeriod.EVENING) Color(0xFFFFF59D) else Color.White.copy(alpha = 0.6f)
    listOf(0.2f to 0.6f, 0.35f to 0.52f, 0.68f to 0.58f, 0.8f to 0.5f).forEach { (x, y) ->
        drawCircle(dots, 2.5f, Offset(w * x, h * y))
    }
    frontHill(Color(0xFF7FB656).lit(period), Color(0xFF4F8A33).lit(period))
}

private fun DrawScope.drawWinter(period: DayPeriod) {
    val w = size.width
    val h = size.height
    val far = Color(0xFFDCE7F2).lit(period)
    drawOval(far, topLeft = Offset(w * 0.35f, h * 0.58f), size = Size(w * 0.95f, h * 0.5f))
    drawOval(Color(0xFFC9D8E8).lit(period), topLeft = Offset(-w * 0.35f, h * 0.64f), size = Size(w * 0.85f, h * 0.5f))
    val pine = Color(0xFF4C6E66).lit(period)
    val snow = Color.White.lit(period)
    listOf(0.12f to 0.74f, 0.19f to 0.76f, 0.80f to 0.72f, 0.88f to 0.74f).forEach { (x, y) ->
        drawPine(Offset(w * x, h * y), h * 0.12f, pine)
        drawPine(Offset(w * x, h * y - h * 0.06f), h * 0.05f, snow)
    }
    // Falling snow
    val flake = Color.White.copy(alpha = 0.85f)
    for (i in 0 until 26) {
        val x = ((i * 37) % 100) / 100f
        val y = ((i * 53) % 70) / 100f
        drawCircle(flake, 1.6f + (i % 3), Offset(w * x, h * y))
    }
    frontHill(Color(0xFFF7FBFF).lit(period), Color(0xFFCFDDEB).lit(period))
}

private fun DrawScope.drawPine(base: Offset, height: Float, color: Color) {
    val half = height * 0.32f
    drawPath(
        Path().apply {
            moveTo(base.x, base.y - height)
            lineTo(base.x + half, base.y)
            lineTo(base.x - half, base.y)
            close()
        },
        color,
    )
}
