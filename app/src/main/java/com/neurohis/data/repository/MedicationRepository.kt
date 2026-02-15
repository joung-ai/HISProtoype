package com.neurohis.data.repository

import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.MedicationRequestDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.MedicationRequestEntity
import com.neurohis.data.remote.api.MedicationApi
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
 * Medication Repository
 *
 * Handles medication/prescription data with offline-first pattern.
 * Integrates with PNDF (Philippine National Drug Formulary) for reimbursable drugs.
 */
@Singleton
class MedicationRepository @Inject constructor(
    private val medicationDao: MedicationRequestDao,
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao,
    private val medicationApi: MedicationApi,
    private val tokenStore: TokenStore
) {

    // ==================== Local Operations ====================

    /**
     * Get medications for a patient
     */
    fun getMedicationsByPatient(patientId: String): Flow<List<MedicationRequestEntity>> {
        return medicationDao.getMedicationsByPatient(patientId)
    }

    /**
     * Get active medications for a patient
     */
    fun getActiveMedications(patientId: String): Flow<List<MedicationRequestEntity>> {
        return medicationDao.getActiveMedications(patientId)
    }

    /**
     * Get medications for an encounter
     */
    fun getMedicationsByEncounter(encounterId: String): Flow<List<MedicationRequestEntity>> {
        return medicationDao.getMedicationsByEncounter(encounterId)
    }

    /**
     * Get medication by ID
     */
    suspend fun getMedicationById(id: String): MedicationRequestEntity? {
        return medicationDao.getMedicationById(id)
    }

    /**
     * Get medications with interactions
     */
    fun getMedicationsWithInteractions(patientId: String): Flow<List<MedicationRequestEntity>> {
        return medicationDao.getMedicationsWithInteractions(patientId)
    }

    /**
     * Get draft medications
     */
    fun getDraftMedications(): Flow<List<MedicationRequestEntity>> {
        return medicationDao.getDraftMedications()
    }

    /**
     * Get pending medications count
     */
    suspend fun countPendingMedications(): Int {
        return medicationDao.countPendingMedications()
    }

    /**
     * Create a new prescription (offline-first)
     */
    suspend fun createPrescription(
        patientId: String,
        encounterId: String?,
        medicationCode: String,
        medicationDisplay: String,
        genericName: String? = null,
        brandName: String? = null,
        dosageText: String,
        route: String,
        frequency: String,
        durationValue: Int? = null,
        durationUnit: String? = null,
        dispenseQuantity: Double? = null,
        instructions: String? = null,
        isPNDF: Boolean = false,
        pndfCode: String? = null,
        requesterId: String? = null,
        requesterName: String? = null
    ): MedicationRequestEntity = withContext(Dispatchers.IO) {
        val medicationId = UUID.randomUUID().toString()
        val now = LocalDateTime.now()

        val medication = MedicationRequestEntity(
            id = medicationId,
            patientId = patientId,
            encounterId = encounterId,
            status = "DRAFT",
            intent = "ORDER",
            priority = null,
            medicationCode = medicationCode,
            medicationDisplay = medicationDisplay,
            medicationSystem = null,
            genericName = genericName,
            brandName = brandName,
            dosageText = dosageText,
            doseValue = null,
            doseUnit = null,
            route = route,
            frequency = frequency,
            durationValue = durationValue,
            durationUnit = durationUnit,
            patientInstructions = null,
            instructions = instructions,
            asNeededReason = null,
            dispenseQuantity = dispenseQuantity,
            dispenseUnit = null,
            numberOfRefills = null,
            isPNDF = isPNDF,
            pndfCode = pndfCode,
            requesterId = requesterId,
            requesterName = requesterName,
            authoredOn = now,
            validityStart = null,
            validityEnd = null,
            reasonCode = null,
            reasonDisplay = null,
            isSigned = false,
            signedAt = null,
            signedBy = null,
            hasInteractions = false,
            interactionsJson = "[]",
            localVersion = 1,
            serverVersion = 0,
            syncStatus = "PENDING",
            lastModified = now,
            lastSyncedAt = null,
            isDeleted = false,
            transmissionStatus = "LOCAL",
            transmittedAt = null,
            isEditable = true
        )

        medicationDao.insert(medication)
        medication
    }

    /**
     * Sign a prescription
     */
    suspend fun signPrescription(
        medicationId: String,
        signedBy: String
    ): Result<MedicationRequestEntity> = withContext(Dispatchers.IO) {
        try {
            val medication = medicationDao.getMedicationById(medicationId)
                ?: return@withContext Result.failure(Exception("Medication not found"))

            if (!medication.isEditable) {
                return@withContext Result.failure(Exception("Medication is locked and cannot be modified"))
            }

            val updated = medication.copy(
                status = "ACTIVE",
                isSigned = true,
                signedAt = LocalDateTime.now(),
                signedBy = signedBy,
                lastModified = LocalDateTime.now(),
                localVersion = medication.localVersion + 1,
                syncStatus = "PENDING"
            )

            medicationDao.update(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Cancel a prescription
     */
    suspend fun cancelPrescription(
        medicationId: String,
        cancelledBy: String,
        reason: String? = null
    ): Result<MedicationRequestEntity> = withContext(Dispatchers.IO) {
        try {
            val medication = medicationDao.getMedicationById(medicationId)
                ?: return@withContext Result.failure(Exception("Medication not found"))

            if (!medication.isEditable) {
                return@withContext Result.failure(Exception("Medication is locked and cannot be modified"))
            }

            val updated = medication.copy(
                status = "CANCELLED",
                cancellationReason = reason,
                cancelledBy = cancelledBy,
                cancelledAt = LocalDateTime.now(),
                lastModified = LocalDateTime.now(),
                localVersion = medication.localVersion + 1,
                syncStatus = "PENDING"
            )

            medicationDao.update(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Update medication
     */
    suspend fun updateMedication(medication: MedicationRequestEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!medication.isEditable) {
                    return@withContext Result.failure(Exception("Medication is locked and cannot be modified"))
                }

                val updated = medication.copy(
                    lastModified = LocalDateTime.now(),
                    localVersion = medication.localVersion + 1,
                    syncStatus = "PENDING"
                )

                medicationDao.update(updated)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Delete medication
     */
    suspend fun deleteMedication(medicationId: String) {
        medicationDao.softDelete(medicationId, LocalDateTime.now())
    }

    // ==================== Drug Interaction Check ====================

    /**
     * Mark medication as having interactions
     */
    suspend fun markInteractions(
        medicationId: String,
        interactionsJson: String
    ) = withContext(Dispatchers.IO) {
        val medication = medicationDao.getMedicationById(medicationId)
            ?: return@withContext

        val updated = medication.copy(
            hasInteractions = true,
            interactionsJson = interactionsJson,
            lastModified = LocalDateTime.now()
        )

        medicationDao.update(updated)
    }

    // ==================== API Operations (Sync) ====================

    /**
     * Sync medications to server
     */
    suspend fun syncMedicationsToServer(encounterId: String): Result<PrescriptionSubmitResponse> =
        withContext(Dispatchers.IO) {
            try {
                val encounter = encounterDao.getEncounterById(encounterId)
                    ?: return@withContext Result.failure(Exception("Encounter not found"))

                val patient = patientDao.getPatientById(encounter.patientId)
                    ?: return@withContext Result.failure(Exception("Patient not found"))

                val pendingMeds = medicationDao.getMedicationsForEncounterList(encounterId)
                    .filter { it.syncStatus == "PENDING" && it.isSigned }

                if (pendingMeds.isEmpty()) {
                    return@withContext Result.success(
                        PrescriptionSubmitResponse(0, emptyList(), emptyList(), "", "")
                    )
                }

                val request = PrescriptionSubmitRequest(
                    encounterId = encounterId,
                    patientMrn = patient.mrn,
                    prescriptions = pendingMeds.map { med ->
                        PrescriptionDto(
                            medicationId = med.id,
                            drugName = med.medicationDisplay,
                            genericName = med.genericName ?: med.medicationDisplay,
                            brandName = med.brandName,
                            dosage = med.dosageText ?: "",
                            route = med.route ?: "ORAL",
                            frequency = med.frequency ?: "",
                            duration = buildDuration(med.durationValue, med.durationUnit),
                            quantity = med.dispenseQuantity?.toInt() ?: 0,
                            instructions = med.instructions,
                            isPNDF = med.isPNDF,
                            pndfCode = med.pndfCode,
                            prescribedBy = med.requesterName ?: med.requesterId ?: "SYSTEM",
                            prescribedAt = med.authoredOn.toString(),
                            status = med.status
                        )
                    },
                    syncTimestamp = LocalDateTime.now().toString()
                )

                val response = medicationApi.submitPrescriptions(request)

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

                // Update sync status for all synced medications
                pendingMeds.forEach { med ->
                    medicationDao.updateSyncStatus(
                        id = med.id,
                        status = "SYNCED",
                        version = med.localVersion.toLong(),
                        syncedAt = LocalDateTime.now()
                    )
                }

                Result.success(apiResponse.data)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Cancel medication on server
     */
    suspend fun cancelMedicationOnServer(
        medicationId: String,
        reason: String?,
        cancelledBy: String
    ): Result<MedicationUpdateResponse> = withContext(Dispatchers.IO) {
        try {
            val request = MedicationUpdateRequest(
                status = "CANCELLED",
                cancellationReason = reason,
                cancelledBy = cancelledBy,
                cancelledAt = LocalDateTime.now().toString(),
                syncTimestamp = LocalDateTime.now().toString()
            )

            val response = medicationApi.updateMedication(medicationId, request)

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

    private fun buildDuration(value: Int?, unit: String?): String {
        return if (value != null && unit != null) {
            "$value $unit"
        } else {
            ""
        }
    }

    /**
     * Get pending sync count
     */
    suspend fun getPendingSyncCount(): Int = withContext(Dispatchers.IO) {
        medicationDao.getPendingSyncMedications().size
    }
}
