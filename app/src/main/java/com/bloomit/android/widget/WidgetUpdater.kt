package com.bloomit.android.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException

/** Redraws every Bloomit widget on the home screen */

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        try {
            TreeWidget().updateAll(context)
            GoalsWidget().updateAll(context)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A widget that cannot be drawn now is drawn again at the next update
        }
    }
}
