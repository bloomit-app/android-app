package com.bloomit.android.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.bloomit.android.MainActivity
import com.bloomit.android.R
import com.bloomit.android.data.AppContainer
import com.bloomit.android.data.model.DayPeriod
import com.bloomit.android.ui.tree.renderTreeScene
import com.bloomit.android.ui.tree.sky
import java.time.LocalTime

/** Home screen widget with the tree in its landscape and the current streak */

class TreeWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        AppContainer.init(context)
        val state = AppContainer.repository.state.value
        val period = DayPeriod.ofHour(LocalTime.now().hour)
        val scene = renderTreeScene(
            widthPx = SCENE_WIDTH,
            heightPx = SCENE_HEIGHT,
            density = context.resources.displayMetrics.density,
            stage = state.treeStage,
            health = state.treeHealth,
            species = state.effectiveSpecies,
            decor = state.effectiveDecor,
            period = period,
        )
        val streak = state.currentStreak
        val label = context.resources.getQuantityString(R.plurals.widget_streak_days, streak)
        val description = context.getString(R.string.widget_tree_description, streak)
        val textColor = ColorProvider(period.sky().content)

        provideContent {
            TreeWidgetContent(scene, streak.toString(), label, description, textColor)
        }
    }

    private companion object {
        // Small enough for the widget memory limit, sharp enough for a 2x2 widget
        const val SCENE_WIDTH = 420
        const val SCENE_HEIGHT = 420
    }
}

@Composable
private fun TreeWidgetContent(
    scene: android.graphics.Bitmap,
    streak: String,
    label: String,
    description: String,
    textColor: ColorProvider,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Image(
            provider = ImageProvider(scene),
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.fillMaxSize(),
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = streak, style = TextStyle(color = textColor, fontSize = 28.sp, fontWeight = FontWeight.Bold))
            Text(text = label, style = TextStyle(color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium))
        }
    }
}

class TreeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TreeWidget()
}
