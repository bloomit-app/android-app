package com.bloomit.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.bloomit.android.data.AppContainer
import com.bloomit.android.ui.BloomItApp
import com.bloomit.android.ui.LaunchActions
import com.bloomit.android.widget.WidgetUpdater
import kotlinx.coroutines.launch

/** Single activity: app icon shortcuts, live step sensor, sync when the app comes back on screen */

class MainActivity : ComponentActivity() {

    // Shortcut or widget action waiting to be handled by the interface
    private var launchAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppContainer.init(this)
        // After a rotation the action was already handled
        if (savedInstanceState == null) launchAction = intent.launchActionOrNull()

        setContent {
            BloomItApp(
                launchAction = launchAction,
                onLaunchActionHandled = { launchAction = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.launchActionOrNull()?.let { launchAction = it }
    }

    override fun onStart() {
        super.onStart()
        AppContainer.repository.refreshDay()
        AppContainer.stepCounter.startLive()
        lifecycleScope.launch { AppContainer.healthConnect.importToday() }
        AppContainer.syncManager.requestSync()
    }

    override fun onStop() {
        AppContainer.stepCounter.stopLive()
        // Widgets show the latest values as soon as the user leaves the app
        lifecycleScope.launch { WidgetUpdater.updateAll(applicationContext) }
        super.onStop()
    }

    private fun Intent?.launchActionOrNull(): String? =
        this?.action?.takeIf { it == LaunchActions.ADD_WATER || it == LaunchActions.OPEN_STATS }
}
