package com.bloomit.android.ui.screen.stats.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme

/** Line chart and bar chart of the statistics screens */

// Week days on 7 days, spaced marks on 30 days
@Composable
fun chartLabels(days: List<DayRecord>): List<String> {
    val short = stringArrayResource(R.array.days_short)
    val today = stringResource(R.string.chart_today)
    return if (days.size <= 7) {
        days.map { if (it.isToday) today else short[it.dayOfWeek] }
    } else {
        days.mapIndexed { index, day ->
            val fromEnd = days.size - 1 - index
            when {
                day.isToday -> today
                fromEnd % 7 == 0 -> stringResource(R.string.chart_days_ago, fromEnd)
                else -> ""
            }
        }
    }
}

@Composable
private fun rememberChartReveal(key: Any): Animatable<Float, AnimationVector1D> {
    val reveal = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { reveal.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    return reveal
}

@Composable
fun LineChart(
    values: List<Float>,
    labels: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    goal: Float? = null,
    height: Dp = AppTheme.dimens.chartHeight,
) {
    val gridColor = AppTheme.colors.divider
    val reveal = rememberChartReveal(values)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            if (values.isEmpty()) return@Canvas
            val slot = size.width / values.size
            val padding = 10.dp.toPx()
            val chartHeight = size.height - 2 * padding
            val maxValue = maxOf(values.max(), goal ?: 0f).coerceAtLeast(1f)
            fun yOf(v: Float) = padding + chartHeight * (1f - v / maxValue * reveal.value)

            if (values.size <= 7) {
                values.indices.forEach { index ->
                    val x = slot * (index + 0.5f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                }
            }
            if (goal != null) {
                drawLine(
                    color = color.copy(alpha = 0.35f),
                    start = Offset(0f, yOf(goal)),
                    end = Offset(size.width, yOf(goal)),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                )
            }

            val line = Path()
            val area = Path()
            values.forEachIndexed { index, value ->
                val x = slot * (index + 0.5f)
                val y = yOf(value)
                if (index == 0) {
                    line.moveTo(x, y)
                    area.moveTo(x, size.height)
                    area.lineTo(x, y)
                } else {
                    line.lineTo(x, y)
                    area.lineTo(x, y)
                }
            }
            area.lineTo(slot * (values.size - 0.5f), size.height)
            area.close()
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.18f), Color.Transparent)))
            drawPath(
                path = line,
                color = color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val last = values.lastIndex
            drawCircle(color, radius = 5.dp.toPx(), center = Offset(slot * (last + 0.5f), yOf(values[last])))
            drawCircle(Color.White, radius = 2.5.dp.toPx(), center = Offset(slot * (last + 0.5f), yOf(values[last])))
        }
        AxisLabels(labels = labels)
    }
}

// The last bar is today and is highlighted, the goal is a dashed line
@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    color: Color,
    barColor: Color,
    modifier: Modifier = Modifier,
    goal: Float? = null,
    axisFormatter: ((Float) -> String)? = null,
    height: Dp = AppTheme.dimens.chartHeight,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val axisMax = maxOf(goal ?: 0f, values.maxOrNull() ?: 0f).coerceAtLeast(0.001f)
    val reveal = rememberChartReveal(values)

    Column(modifier = modifier) {
        Row {
            if (axisFormatter != null) {
                Column(
                    modifier = Modifier
                        .width(dimens.chartAxisWidth)
                        .height(height),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf(axisMax, axisMax / 2f, 0f).forEach { tick ->
                        Text(
                            text = axisFormatter(tick),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(height),
            ) {
                if (values.isEmpty()) return@Canvas
                val slot = size.width / values.size
                val barWidth = slot * if (values.size > 7) 0.62f else 0.6f
                listOf(0.5f, 1f).forEach { fraction ->
                    val y = size.height * (1f - fraction)
                    drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                drawLine(colors.divider, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
                values.forEachIndexed { index, value ->
                    val barHeight = size.height * (value / axisMax).coerceIn(0f, 1f) * reveal.value
                    if (barHeight > 0f) {
                        drawRoundRect(
                            color = if (index == values.lastIndex) color else barColor,
                            topLeft = Offset(slot * index + (slot - barWidth) / 2f, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                        )
                    }
                }
                if (goal != null) {
                    val y = size.height * (1f - goal / axisMax)
                    drawLine(
                        color = color.copy(alpha = 0.55f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                    )
                }
            }
        }
        AxisLabels(
            labels = labels,
            modifier = Modifier.padding(start = if (axisFormatter != null) dimens.chartAxisWidth else 0.dp),
        )
    }
}

@Composable
private fun AxisLabels(labels: List<String>, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(top = 4.dp)) {
        labels.forEach { label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = AppTheme.colors.textMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChartsPreview() {
    BloomItTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LineChart(
                values = listOf(3_200f, 6_800f, 6_100f, 6_200f, 8_300f, 8_200f, 7_854f),
                labels = listOf("LU", "MA", "ME", "JE", "VE", "SA", "Auj."),
                color = AppTheme.colors.steps,
                goal = 10_000f,
            )
            BarChart(
                values = listOf(0.9f, 1.4f, 1.2f, 1.5f, 1.3f, 1.5f, 0.8f),
                labels = listOf("LU", "MA", "ME", "JE", "VE", "SA", "Auj."),
                color = AppTheme.colors.hydration,
                barColor = AppTheme.colors.hydrationBar,
                goal = 1.5f,
                axisFormatter = { "${it}L" },
            )
        }
    }
}
