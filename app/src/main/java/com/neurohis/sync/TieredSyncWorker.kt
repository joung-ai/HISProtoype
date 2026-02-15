package com.neurohis.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker for tiered background sync
 *
 * Schedules different sync tiers at appropriate intervals:
 * - Critical: Every 5 minutes (when online)
 * - High: Every 15 minutes
 * - Medium: Every 2 hours
 * - Low: Every 24 hours
 */
@HiltWorker
class TieredSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: EnhancedSyncEngine
) : CoroutineWorker(context, params) {

    companion object {
        const val WORK_NAME_CRITICAL = "tiered_sync_critical"
        const val WORK_NAME_HIGH = "tiered_sync_high"
        const val WORK_NAME_MEDIUM = "tiered_sync_medium"
        const val WORK_NAME_LOW = "tiered_sync_low"

        /**
         * Schedule all tiered sync workers
         */
        fun scheduleAllTiers(context: Context) {
            val workManager = WorkManager.getInstance(context)

            // Critical sync - every 5 minutes when online
            val criticalRequest = PeriodicWorkRequestBuilder<TieredSyncWorker>(
                repeatInterval = 5,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .addTag("sync")
                .addTag("critical")
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME_CRITICAL,
                ExistingPeriodicWorkPolicy.KEEP,
                criticalRequest
            )

            // High priority sync - every 15 minutes
            val highRequest = PeriodicWorkRequestBuilder<TieredSyncWorker>(
                repeatInterval = 15,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .addTag("sync")
                .addTag("high")
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME_HIGH,
                ExistingPeriodicWorkPolicy.KEEP,
                highRequest
            )

            // Medium priority sync - every 2 hours
            val mediumRequest = PeriodicWorkRequestBuilder<TieredSyncWorker>(
                repeatInterval = 2,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .addTag("sync")
                .addTag("medium")
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME_MEDIUM,
                ExistingPeriodicWorkPolicy.KEEP,
                mediumRequest
            )

            // Low priority sync - every 24 hours
            val lowRequest = PeriodicWorkRequestBuilder<TieredSyncWorker>(
                repeatInterval = 24,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true) // Only when battery is good
                        .build()
                )
                .addTag("sync")
                .addTag("low")
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME_LOW,
                ExistingPeriodicWorkPolicy.KEEP,
                lowRequest
            )
        }

        /**
         * Trigger immediate one-time sync
         */
        fun triggerImmediateSync(context: Context) {
            val workManager = WorkManager.getInstance(context)

            val immediateSyncRequest = OneTimeWorkRequestBuilder<TieredSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .addTag("sync")
                .addTag("immediate")
                .build()

            workManager.enqueue(immediateSyncRequest)
        }

        /**
         * Cancel all scheduled sync workers
         */
        fun cancelAllSyncs(context: Context) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelAllWorkByTag("sync")
        }
    }

    override suspend fun doWork(): Result {
        return try {
            // Perform tiered sync
            val syncResult = syncEngine.performTieredSync()

            if (syncResult.success) {
                Result.success(
                    workDataOf(
                        "pushed" to syncResult.pushed,
                        "pulled" to syncResult.pulled,
                        "conflicts" to syncResult.conflicts,
                        "timestamp" to System.currentTimeMillis()
                    )
                )
            } else {
                Result.retry()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }
}
