package com.bloomit.android.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.bloomit.android.MainActivity
import com.bloomit.android.R
import com.bloomit.android.data.AppContainer
import com.bloomit.android.data.model.Habit
import com.bloomit.android.ui.theme.Amber500
import com.bloomit.android.ui.theme.Gray300
import com.bloomit.android.ui.theme.Gray700
import com.bloomit.android.ui.theme.Green500
import com.bloomit.android.ui.theme.Indigo500
import com.bloomit.android.ui.theme.Navy900
import com.bloomit.android.ui.theme.Orange500
import com.bloomit.android.ui.theme.Pink500
import com.bloomit.android.ui.theme.Red500
import com.bloomit.android.ui.theme.Teal500
import com.bloomit.android.util.formatProgress

/** Home screen widget with today's goals and a button to add a glass of water */

private data class GoalLine(val title: String, val value: String, val progress: Float, val color: Color, val done: Boolean)

class GoalsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        AppContainer.init(context)
        val state = AppContainer.repository.state.value
        val lines = state.visibleHabits.take(MAX_LINES).map { habit ->
            GoalLine(
                title = context.getString(titleOf(habit)),
                value = habit.formatProgress(state.todayValue(habit), state.goal(habit)),
                progress = state.progress(habit),
                color = colorOf(habit),
                done = state.isDone(habit),
            )
        }
        val title = context.getString(if (state.todayValidated) R.string.widget_goals_done else R.string.widget_goals_title)
        val showWater = Habit.WATER in state.visibleHabits
        val waterLabel = context.getString(R.string.widget_add_water)

        provideContent { GoalsWidgetContent(title, lines, showWater, waterLabel) }
    }

    private fun titleOf(habit: Habit): Int = when (habit) {
        Habit.STEPS -> R.string.habit_steps
        Habit.WATER -> R.string.habit_water
        Habit.NUTRITION -> R.string.habit_nutrition
        Habit.SLEEP -> R.string.habit_sleep
        Habit.FASTING -> R.string.habit_fasting
        Habit.BREATHING -> R.string.habit_breathing
    }

    private fun colorOf(habit: Habit): Color = when (habit) {
        Habit.STEPS -> Red500
        Habit.WATER -> Teal500
        Habit.NUTRITION -> Orange500
        Habit.SLEEP -> Indigo500
        Habit.FASTING -> Amber500
        Habit.BREATHING -> Pink500
    }

    private companion object {
        const val MAX_LINES = 3
    }
}

@Composable
private fun GoalsWidgetContent(title: String, lines: List<GoalLine>, showWater: Boolean, waterLabel: String) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = TextStyle(color = ColorProvider(Navy900), fontSize = 15.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
            )
            if (showWater) {
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(14.dp)
                        .background(Teal500)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .clickable(actionRunCallback<AddWaterAction>()),
                ) {
                    Text(text = waterLabel, style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
        lines.forEach { line ->
            Spacer(GlanceModifier.height(8.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = line.title,
                    style = TextStyle(color = ColorProvider(Gray700), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    text = line.value,
                    style = TextStyle(color = ColorProvider(if (line.done) Green500 else Navy900), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                )
            }
            Spacer(GlanceModifier.height(3.dp))
            LinearProgressIndicator(
                progress = line.progress,
                modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                color = ColorProvider(if (line.done) Green500 else line.color),
                backgroundColor = ColorProvider(Gray300),
            )
        }
    }
}

class AddWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        AppContainer.init(context)
        AppContainer.repository.addToHabit(Habit.WATER, WATER_GLASS_LITERS)
        WidgetUpdater.updateAll(context)
    }

    private companion object {
        const val WATER_GLASS_LITERS = 0.25f
    }
}

class GoalsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GoalsWidget()
}
