package com.bloomit.android.data.steps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.bloomit.android.data.DayRules
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.repository.BloomItRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Counts today's steps from the phone step sensor, which counts steps since the last reboot */

class StepCounter(context: Context, private val repository: BloomItRepository) {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val prefs = appContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
    private var liveListener: SensorEventListener? = null

    val isAvailable: Boolean get() = sensor != null

    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

    // Live updates while the app is on screen
    fun startLive() {
        val stepSensor = sensor ?: return
        if (liveListener != null || !hasPermission()) return
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) = onCounter(event.values[0])
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        liveListener = listener
        sensorManager?.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stopLive() {
        liveListener?.let { sensorManager?.unregisterListener(it) }
        liveListener = null
    }

    // One reading for background work; the sensor sends its current value right after registration
    suspend fun readOnce(timeoutMs: Long = 5_000L): Boolean {
        val stepSensor = sensor ?: return false
        val manager = sensorManager ?: return false
        if (!hasPermission()) return false
        val value: Float = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Float> { continuation ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        manager.unregisterListener(this)
                        if (continuation.isActive) {
                            continuation.resumeWith(Result.success(event.values[0]))
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                manager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
                continuation.invokeOnCancellation { manager.unregisterListener(listener) }
            }
        } ?: return false
        onCounter(value)
        return true
    }

    @Synchronized
    private fun onCounter(counter: Float) {
        val today = DayRules.epochDay(System.currentTimeMillis())
        val lastCounter = prefs.getFloat(KEY_LAST_COUNTER, -1f)
        val lastDay = prefs.getLong(KEY_LAST_DAY, today)
        var steps = if (lastDay == today) prefs.getFloat(KEY_STEPS_TODAY, 0f) else 0f
        if (lastCounter >= 0f) {
            // The counter starts again from 0 after a reboot
            steps += if (counter >= lastCounter) counter - lastCounter else counter
        }
        prefs.edit()
            .putFloat(KEY_LAST_COUNTER, counter)
            .putLong(KEY_LAST_DAY, today)
            .putFloat(KEY_STEPS_TODAY, steps)
            .apply()
        repository.recordMeasuredValue(Habit.STEPS, steps)
    }

    private companion object {
        const val FILE_NAME = "bloomit_steps"
        const val KEY_LAST_COUNTER = "last_counter"
        const val KEY_LAST_DAY = "last_day"
        const val KEY_STEPS_TODAY = "steps_today"
    }
}
