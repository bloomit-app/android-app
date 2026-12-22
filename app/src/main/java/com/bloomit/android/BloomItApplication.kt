package com.bloomit.android

import android.app.Application
import com.bloomit.android.data.AppContainer
import com.bloomit.android.work.StepSyncWorker

/** Starts the shared objects and the 15 minute background step reading */

class BloomItApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
        StepSyncWorker.schedule(this)
    }
}
