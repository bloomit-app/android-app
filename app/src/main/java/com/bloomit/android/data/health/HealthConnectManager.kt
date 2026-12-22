package com.bloomit.android.data.health

import android.content.Context
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.repository.BloomItRepository
import kotlinx.coroutines.CancellationException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Reads today's steps, water and last night's sleep from Health Connect (Premium) */

class HealthConnectManager(context: Context, private val repository: BloomItRepository) {
    private val appContext = context.applicationContext

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
    )

    val isAvailable: Boolean
        get() = HealthConnectClient.getSdkStatus(appContext) == HealthConnectClient.SDK_AVAILABLE

    val needsProviderUpdate: Boolean
        get() = HealthConnectClient.getSdkStatus(appContext) == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

    fun permissionContract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract()

    suspend fun hasPermissions(): Boolean {
        if (!isAvailable) return false
        return runCatching {
            HealthConnectClient.getOrCreate(appContext).permissionController.getGrantedPermissions().containsAll(permissions)
        }.getOrDefault(false)
    }

    // Values are merged with the phone values, the highest wins
    suspend fun importToday(): Boolean {
        val state = repository.state.value
        if (!state.isPremium || !state.healthConnectEnabled || !hasPermissions()) return false
        return try {
            val client = HealthConnectClient.getOrCreate(appContext)
            val zone = ZoneId.systemDefault()
            val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant()
            val now = Instant.now()

            val day = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL, HydrationRecord.VOLUME_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now),
                ),
            )
            day[StepsRecord.COUNT_TOTAL]?.let { repository.recordMeasuredValue(Habit.STEPS, it.toFloat()) }
            day[HydrationRecord.VOLUME_TOTAL]?.let { repository.recordMeasuredValue(Habit.WATER, it.inLiters.toFloat()) }

            // Last night: sleep that ended today, started after 6 pm the day before
            val night = client.aggregate(
                AggregateRequest(
                    metrics = setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay.minus(Duration.ofHours(6)), now),
                ),
            )
            night[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.let {
                repository.recordMeasuredValue(Habit.SLEEP, it.toMinutes() / 60f)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Background reads need an extra permission, they simply wait for the next app opening
            false
        }
    }
}
