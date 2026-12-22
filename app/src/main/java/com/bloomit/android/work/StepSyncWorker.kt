package com.bloomit.android.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bloomit.android.data.AppContainer
import com.bloomit.android.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

/** Every 15 minutes: reads the step sensor, closes past days, syncs and refreshes the widgets */

class StepSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        AppContainer.init(applicationContext)
        val repository = AppContainer.repository
        repository.refreshDay()
        AppContainer.stepCounter.readOnce()
        AppContainer.healthConnect.importToday()
        val state = repository.state.value
        if (state.isSignedIn && (state.settingsDirty || (state.syncEnabled && state.dirtyDays.isNotEmpty()))) {
            AppContainer.syncManager.sync()
        }
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "bloomit-steps"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<StepSyncWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
