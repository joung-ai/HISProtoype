package com.neurohis.philhealth.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * PhilHealthSyncWorker: Background worker for syncing pending claims.
 * 
 * Logic:
 * 1. Checks for internet connectivity (implicitly via WorkManager constraints).
 * 2. Fetches pending claims from PendingClaimDao via Repository.
 * 3. Encrypts and uploads to eClaims cloud.
 * 4. Updates local status.
 */
@HiltWorker
class PhilHealthSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: PhilHealthSyncRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // HCI Code would typically come from UserPrefs or secure storage
            val hciCode = "HCI-12345" 
            
            val result = repository.syncPendingClaims(hciCode)
            
            if (result.failed > 0 && result.synced == 0) {
                 // If all failed, retry
                 Result.retry()
            } else {
                // If at least some succeeded or queue empty, success
                Result.success()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
