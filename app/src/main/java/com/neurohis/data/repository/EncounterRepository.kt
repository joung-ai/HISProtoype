package com.neurohis.data.repository

import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.remote.api.EncounterApi
import com.neurohis.data.remote.dto.*
import com.neurohis.security.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encounter Repository
 *
 * Single source of truth for encounter data.
 * Implements offline-first pattern with API integration.
 */
@Singleton
class EncounterRepository @Inject constructor(
    private val encounterDao: EncounterDao,
    private val patientDao: PatientDao,
    private val encounterApi: EncounterApi,
    private val tokenStore: TokenStore
) {

    // ==================== Local Operations (Primary) ====================

    /**
     * Get all encounters as Flow
     */
    fun getAllEncounters(): Flow<List<EncounterEntity>> {
        return encounterDao.getAllEncounters()
    }

    /**
     * Get encounters for a specific patient
     */
    fun getEncountersByPatient(patientId: String): Flow<List<EncounterEntity>> {
        return encounterDao.getEncountersByPatient(patientId)
    }

    /**
     * Get active encounters (in progress)
     */
    fun getActiveEncounters(): Flow<List<EncounterEntity>> {
        return encounterDao.getActiveEncountersFlow()
    }

    /**
     * Get encounter by ID
     */
    suspend fun getEncounterById(id: String): EncounterEntity? {
        return encounterDao.getEncounterById(id)
    }

    /**
     * Get active encounter for a patient
     */
    suspend fun getActiveEncounterForPatient(patientId: String): EncounterEntity? {
        return encounterDao.getActiveEncounterForPatient(patientId)
    }

    /**
     * Create a new encounter (offline-first)
     */
    suspend fun createEncounter(
        patientId: String,
        encounterClass: String,
        chiefComplaint: String,
        providerId: String,
        providerName: String,
        departmentCode: String? = null,
        roomNumber: String? = null,
        bedNumber: String? = null,
        triageLevel: Int? = null
    ): EncounterEntity = withContext(Dispatchers.IO) {
        val encounterId = UUID.randomUUID().toString()
        val now = LocalDateTime.now()

        val encounter = EncounterEntity(
            id = encounterId,
            patientId = patientId,
            encounterClass = encounterClass,
            encounterType = encounterClass, // Default to same as class
            status = "IN_PROGRESS",
            startDateTime = now,
            endDateTime = null,
            chiefComplaint = chiefComplaint,
            triageNotes = null,
            locationId = null,
            providersJson = "[\"$providerName\"]",
            departmentCode = departmentCode,
            roomNumber = roomNumber,
            bedNumber = bedNumber,
            triageLevel = triageLevel,
            localVersion = 1,
            serverVersion = 0,
            syncStatus = "PENDING",
            lastModified = now,
            lastSyncedAt = null,
            isDeleted = false,
            transmissionStatus = "LOCAL",
            transmittedAt = null,
            transmittedBy = null,
            isEditable = true
        )

        encounterDao.insert(encounter)
        encounter
    }

    /**
     * Update encounter status
     */
    suspend fun updateEncounterStatus(encounterId: String, status: String) {
        encounterDao.updateStatus(encounterId, status, LocalDateTime.now())
    }

    /**
     * Update triage level
     */
    suspend fun updateTriageLevel(encounterId: String, level: Int) {
        encounterDao.updateTriageLevel(encounterId, level, LocalDateTime.now())
    }

    /**
     * Close encounter
     */
    suspend fun closeEncounter(
        encounterId: String,
        dischargeDisposition: String,
        closedBy: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val encounter = encounterDao.getEncounterById(encounterId)
                ?: return@withContext Result.failure(Exception("Encounter not found"))

            // Update local record
            val updated = encounter.copy(
                status = "FINISHED",
                endDateTime = LocalDateTime.now(),
                dischargeDisposition = dischargeDisposition,
                lastModified = LocalDateTime.now(),
                localVersion = encounter.localVersion + 1,
                syncStatus = "PENDING"
            )

            encounterDao.update(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Soft delete encounter
     */
    suspend fun deleteEncounter(encounterId: String) {
        encounterDao.softDelete(encounterId, LocalDateTime.now())
    }

    // ==================== API Operations (Sync) ====================

    /**
     * Sync encounter to server
     */
    suspend fun syncEncounterToServer(encounterId: String): Result<EncounterCreateResponse> =
        withContext(Dispatchers.IO) {
            try {
                val encounter = encounterDao.getEncounterById(encounterId)
                    ?: return@withContext Result.failure(Exception("Encounter not found"))

                val patient = patientDao.getPatientById(encounter.patientId)
                    ?: return@withContext Result.failure(Exception("Patient not found"))

                val request = EncounterCreateRequest(
                    encounterId = encounter.id,
                    patientMrn = patient.mrn,
                    encounterType = encounter.encounterClass,
                    chiefComplaint = encounter.chiefComplaint ?: "",
                    admissionDateTime = encounter.startDateTime.toString(),
                    status = encounter.status,
                    attendingPhysician = extractFirstProvider(encounter.providersJson),
                    facility = FacilityDto(
                        facilityId = tokenStore.getFacilityId() ?: "",
                        department = encounter.departmentCode ?: "GENERAL",
                        room = encounter.roomNumber
                    ),
                    createdBy = tokenStore.getUserId() ?: "SYSTEM",
                    deviceId = tokenStore.getDeviceId() ?: "",
                    syncTimestamp = LocalDateTime.now().toString()
                )

                val response = encounterApi.createEncounter(request)

                if (!response.isSuccessful || response.body() == null) {
                    return@withContext Result.failure(
                        Exception("API call failed: ${response.code()}")
                    )
                }

                val apiResponse = response.body()!!

                if (!apiResponse.success || apiResponse.data == null) {
                    return@withContext Result.failure(
                        Exception(apiResponse.error?.message ?: "Unknown error")
                    )
                }

                // Update sync status
                encounterDao.updateSyncStatus(
                    id = encounterId,
                    status = "SYNCED",
                    version = encounter.localVersion.toLong(),
                    syncedAt = LocalDateTime.now()
                )

                Result.success(apiResponse.data)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Close encounter on server
     */
    suspend fun closeEncounterOnServer(
        encounterId: String,
        dischargeDateTime: LocalDateTime,
        dischargeDisposition: String,
        followUpInstructions: String? = null
    ): Result<EncounterCloseResponse> = withContext(Dispatchers.IO) {
        try {
            val request = EncounterCloseRequest(
                dischargeDateTime = dischargeDateTime.toString(),
                dischargeDisposition = dischargeDisposition,
                followUpInstructions = followUpInstructions,
                closedBy = tokenStore.getUserId() ?: "SYSTEM",
                syncTimestamp = LocalDateTime.now().toString()
            )

            val response = encounterApi.closeEncounter(encounterId, request)

            if (!response.isSuccessful || response.body() == null) {
                return@withContext Result.failure(
                    Exception("API call failed: ${response.code()}")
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
     * Fetch encounter details from server
     */
    suspend fun fetchEncounterFromServer(encounterId: String): Result<EncounterCreateResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = encounterApi.getEncounterDetails(encounterId)

                if (!response.isSuccessful || response.body() == null) {
                    return@withContext Result.failure(
                        Exception("API call failed: ${response.code()}")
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

    // ==================== Helper Methods ====================

    private fun extractFirstProvider(providersJson: String): String {
        return try {
            val cleaned = providersJson
                .removePrefix("[")
                .removeSuffix("]")
                .replace("\"", "")
            cleaned.split(",").firstOrNull()?.trim() ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Get pending sync count
     */
    suspend fun getPendingSyncCount(): Int = withContext(Dispatchers.IO) {
        encounterDao.getPendingSyncEncounters().size
    }

    /**
     * Get encounters by status
     */
    suspend fun getEncountersByStatus(status: String): List<EncounterEntity> {
        return encounterDao.getEncountersByStatus(status)
    }
}
