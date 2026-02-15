package com.neurohis.data.repository

import com.neurohis.data.local.dao.*
import com.neurohis.data.remote.api.SyncApi
import com.neurohis.data.remote.dto.*
import com.neurohis.security.TokenStore
import com.neurohis.sync.EnhancedSyncEngine
import com.neurohis.sync.SyncResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sync Repository
 *
 * Provides abstraction for all sync-related operations.
 * Coordinates between local database and remote API for data synchronization.
 */
@Singleton
class SyncRepository @Inject constructor(
    private val syncApi: SyncApi,
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao,
    private val observationDao: ObservationDao,
    private val medicationRequestDao: MedicationRequestDao,
    private val clinicalNoteDao: ClinicalNoteDao,
    private val tokenStore: TokenStore,
    private val syncEngine: EnhancedSyncEngine
) {

    /**
     * Get total pending sync count across all entities
     */
    fun getTotalPendingSyncCount(): Flow<Int> {
        return combine(
            patientDao.getPendingSyncCount(),
            encounterDao.getPendingSyncCount(),
            observationDao.getPendingSyncCount(),
            medicationRequestDao.getPendingSyncCount(),
            clinicalNoteDao.getPendingSyncCount()
        ) { patients, encounters, observations, medications, notes ->
            patients + encounters + observations + medications + notes
        }.flowOn(Dispatchers.IO)
    }

    /**
     * Get detailed sync queue status
     */
    suspend fun getSyncQueueStatus(): SyncQueueStatus = withContext(Dispatchers.IO) {
        SyncQueueStatus(
            pendingPatients = patientDao.getPendingSyncPatients().size,
            pendingEncounters = encounterDao.getPendingSyncEncounters().size,
            pendingObservations = observationDao.getPendingSyncObservations().size,
            pendingMedications = medicationRequestDao.getPendingSyncMedications().size,
            pendingNotes = clinicalNoteDao.getPendingSyncNotes().size
        )
    }

    /**
     * Perform full tiered sync
     */
    suspend fun performFullSync(): SyncResult = withContext(Dispatchers.IO) {
        syncEngine.performTieredSync()
    }

    /**
     * Get sync status from server
     */
    suspend fun getServerSyncStatus(): Result<SyncStatusResponse> = withContext(Dispatchers.IO) {
        try {
            val deviceId = tokenStore.getDeviceId()
                ?: return@withContext Result.failure(Exception("Device ID not configured"))

            val response = syncApi.getSyncStatus(deviceId)

            if (!response.isSuccessful || response.body() == null) {
                return@withContext Result.failure(
                    Exception("Failed to get sync status: ${response.code()}")
                )
            }

            val apiResponse = response.body()!!

            if (!apiResponse.success || apiResponse.data == null) {
                return@withContext Result.failure(
                    Exception(apiResponse.error?.message ?: "Unknown error")
                )
            }

            Result.success(apiResponse.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Verify sync checksum with server
     */
    suspend fun verifySyncChecksum(
        encounterId: String,
        checksum: String
    ): Result<SyncVerifyResponse> = withContext(Dispatchers.IO) {
        try {
            val request = SyncVerifyRequest(
                encounterId = encounterId,
                checksum = checksum,
                syncTimestamp = LocalDateTime.now().toString()
            )

            val response = syncApi.verifySyncChecksum(request)

            if (!response.isSuccessful || response.body() == null) {
                return@withContext Result.failure(
                    Exception("Checksum verification failed: ${response.code()}")
                )
            }

            val apiResponse = response.body()!!

            if (!apiResponse.success || apiResponse.data == null) {
                return@withContext Result.failure(
                    Exception(apiResponse.error?.message ?: "Unknown error")
                )
            }

            Result.success(apiResponse.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get last sync time for this device
     */
    suspend fun getLastSyncTime(): LocalDateTime? = withContext(Dispatchers.IO) {
        try {
            val status = getServerSyncStatus()
            status.getOrNull()?.lastSyncAt?.let { LocalDateTime.parse(it) }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Check if sync is needed based on pending items
     */
    suspend fun isSyncNeeded(): Boolean = withContext(Dispatchers.IO) {
        val status = getSyncQueueStatus()
        status.totalPending > 0
    }

    /**
     * Reset sync status for failed items (allows retry)
     */
    suspend fun resetFailedSyncItems() = withContext(Dispatchers.IO) {
        patientDao.resetFailedSyncStatus()
        encounterDao.resetFailedSyncStatus()
        observationDao.resetFailedSyncStatus()
        medicationRequestDao.resetFailedSyncStatus()
        clinicalNoteDao.resetFailedSyncStatus()
    }
}

/**
 * Data class representing sync queue status
 */
data class SyncQueueStatus(
    val pendingPatients: Int = 0,
    val pendingEncounters: Int = 0,
    val pendingObservations: Int = 0,
    val pendingMedications: Int = 0,
    val pendingNotes: Int = 0
) {
    val totalPending: Int
        get() = pendingPatients + pendingEncounters + pendingObservations + pendingMedications + pendingNotes

    val isEmpty: Boolean
        get() = totalPending == 0
}
