package com.blazeecran.behavioradjustment

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.util.Calendar

object Health {
    val PERMS = setOf(HealthPermission.getReadPermission(StepsRecord::class))
    const val BG_PERM = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"

    fun available(c: Context) =
        HealthConnectClient.getSdkStatus(c) == HealthConnectClient.SDK_AVAILABLE

    suspend fun granted(c: Context): Boolean = try {
        available(c) && HealthConnectClient.getOrCreate(c).permissionController
            .getGrantedPermissions().containsAll(PERMS)
    } catch (e: Exception) { false }

    suspend fun stepsSince(c: Context, startMs: Long): Long = try {
        val res = HealthConnectClient.getOrCreate(c).aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(Instant.ofEpochMilli(startMs), Instant.now()),
            )
        )
        res[StepsRecord.COUNT_TOTAL] ?: 0L
    } catch (e: Exception) { 0L }

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    suspend fun stepsToday(c: Context) = stepsSince(c, startOfToday())
}