package com.neurohis.data.repository

import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.ObservationDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.ObservationEntity
import com.neurohis.data.remote.api.ObservationApi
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
 * Vitals Repository
 *
 * Handles vital signs observations with offline-first pattern.
 * Includes critical vital detection based on Philippine clinical guidelines.
 */
@Singleton
class VitalsRepository @Inject constructor(
    private val observationDao: ObservationDao,
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao,
    private val observationApi: ObservationApi,
    private val tokenStore: TokenStore
) {

    // ==================== Local Operations ====================

    /**
     * Get vitals for a patient
     */
    fun getVitalsByPatient(patientId: String): Flow<List<ObservationEntity>> {
        return observationDao.getObservationsByPatient(patientId)
    }

    /**
     * Get vitals for an encounter
     */
    fun getVitalsByEncounter(encounterId: String): Flow<List<ObservationEntity>> {
        return observationDao.getObservationsByEncounter(encounterId)
    }

    /**
     * Get latest vitals for a patient
     */
    fun getLatestVitals(patientId: String, limit: Int = 10): Flow<List<ObservationEntity>> {
        return observationDao.getLatestVitals(patientId, limit)
    }

    /**
     * Get observation by ID
     */
    suspend fun getObservationById(id: String): ObservationEntity? {
        return observationDao.getObservationById(id)
    }

    /**
     * Get vitals for encounter as list
     */
    suspend fun getVitalsForEncounter(encounterId: String): List<ObservationEntity> {
        return observationDao.getVitalsForEncounter(encounterId)
    }

    /**
     * Get critical observations
     */
    suspend fun getCriticalObservations(): List<ObservationEntity> {
        return observationDao.getCriticalObservations()
    }

    /**
     * Count critical observations
     */
    suspend fun countCriticalObservations(): Int {
        return observationDao.countCriticalObservations()
    }

    /**
     * Record a vital sign (offline-first)
     */
    suspend fun recordVital(
        patientId: String,
        encounterId: String?,
        code: String,
        codeDisplay: String,
        valueNumber: Double?,
        valueString: String? = null,
        unit: String,
        performerId: String? = null,
        performerName: String? = null
    ): ObservationEntity = withContext(Dispatchers.IO) {
        val observationId = UUID.randomUUID().toString()
        val now = LocalDateTime.now()

        // Determine interpretation based on Philippine clinical thresholds
        val interpretation = determineInterpretation(code, codeDisplay, valueNumber)

        val observation = ObservationEntity(
            id = observationId,
            patientId = patientId,
            encounterId = encounterId,
            status = "FINAL",
            category = "VITAL_SIGNS",
            code = code,
            codeSystem = "LOINC",
            codeDisplay = codeDisplay,
            effectiveDateTime = now,
            issuedDateTime = now,
            valueType = if (valueNumber != null) "QUANTITY" else "TEXT",
            valueNumber = valueNumber,
            valueString = valueString,
            valueUnit = unit,
            valueBoolean = null,
            referenceRangeLow = null,
            referenceRangeHigh = null,
            interpretation = interpretation,
            performerId = performerId,
            performerName = performerName,
            deviceId = tokenStore.getDeviceId(),
            note = null,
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

        observationDao.insert(observation)
        observation
    }

    /**
     * Record multiple vitals at once
     */
    suspend fun recordVitalsBatch(
        patientId: String,
        encounterId: String?,
        vitals: List<VitalInput>,
        performerId: String? = null,
        performerName: String? = null
    ): List<ObservationEntity> = withContext(Dispatchers.IO) {
        val now = LocalDateTime.now()
        val observations = vitals.map { vital ->
            val interpretation = determineInterpretation(vital.code, vital.codeDisplay, vital.value)

            ObservationEntity(
                id = UUID.randomUUID().toString(),
                patientId = patientId,
                encounterId = encounterId,
                status = "FINAL",
                category = "VITAL_SIGNS",
                code = vital.code,
                codeSystem = "LOINC",
                codeDisplay = vital.codeDisplay,
                effectiveDateTime = now,
                issuedDateTime = now,
                valueType = "QUANTITY",
                valueNumber = vital.value,
                valueString = null,
                valueUnit = vital.unit,
                valueBoolean = null,
                referenceRangeLow = null,
                referenceRangeHigh = null,
                interpretation = interpretation,
                performerId = performerId,
                performerName = performerName,
                deviceId = tokenStore.getDeviceId(),
                note = null,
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
        }

        observationDao.insertAll(observations)
        observations
    }

    /**
     * Delete observation
     */
    suspend fun deleteObservation(observationId: String) {
        observationDao.softDelete(observationId, LocalDateTime.now())
    }

    // ==================== API Operations (Sync) ====================

    /**
     * Sync vitals to server
     */
    suspend fun syncVitalsToServer(encounterId: String): Result<ObservationBatchResponse> =
        withContext(Dispatchers.IO) {
            try {
                val encounter = encounterDao.getEncounterById(encounterId)
                    ?: return@withContext Result.failure(Exception("Encounter not found"))

                val patient = patientDao.getPatientById(encounter.patientId)
                    ?: return@withContext Result.failure(Exception("Patient not found"))

                val pendingVitals = observationDao.getVitalsForEncounter(encounterId)
                    .filter { it.syncStatus == "PENDING" }

                if (pendingVitals.isEmpty()) {
                    return@withContext Result.success(
                        ObservationBatchResponse(0, emptyList(), "")
                    )
                }

                val request = ObservationBatchRequest(
                    encounterId = encounterId,
                    patientMrn = patient.mrn,
                    observations = pendingVitals.map { obs ->
                        ObservationDto(
                            observationId = obs.id,
                            type = obs.codeDisplay,
                            value = obs.valueNumber?.toString() ?: obs.valueString ?: "",
                            unit = obs.valueUnit ?: "",
                            timestamp = obs.effectiveDateTime.toString(),
                            takenBy = obs.performerName ?: obs.performerId ?: "SYSTEM",
                            deviceId = obs.deviceId
                        )
                    },
                    syncTimestamp = LocalDateTime.now().toString()
                )

                val response = observationApi.submitObservations(request)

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

                // Update sync status for all synced observations
                pendingVitals.forEach { obs ->
                    observationDao.updateSyncStatus(
                        id = obs.id,
                        status = "SYNCED",
                        version = obs.localVersion.toLong(),
                        syncedAt = LocalDateTime.now()
                    )
                }

                Result.success(apiResponse.data)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Submit critical vital alert
     */
    suspend fun submitCriticalAlert(
        observationId: String,
        alertType: String,
        notifyUsers: List<String> = emptyList()
    ): Result<CriticalVitalAlertResponse> = withContext(Dispatchers.IO) {
        try {
            val observation = observationDao.getObservationById(observationId)
                ?: return@withContext Result.failure(Exception("Observation not found"))

            val patient = patientDao.getPatientById(observation.patientId)
                ?: return@withContext Result.failure(Exception("Patient not found"))

            val request = CriticalVitalAlertRequest(
                encounterId = observation.encounterId ?: "",
                patientMrn = patient.mrn,
                observation = ObservationDto(
                    observationId = observation.id,
                    type = observation.codeDisplay,
                    value = observation.valueNumber?.toString() ?: observation.valueString ?: "",
                    unit = observation.valueUnit ?: "",
                    timestamp = observation.effectiveDateTime.toString(),
                    takenBy = observation.performerName ?: observation.performerId ?: "SYSTEM"
                ),
                alertType = alertType,
                severity = "CRITICAL",
                notifyUsers = notifyUsers,
                syncTimestamp = LocalDateTime.now().toString()
            )

            val response = observationApi.submitCriticalVitalAlert(request)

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

    // ==================== Critical Vital Detection ====================

    /**
     * Determine interpretation based on Philippine clinical thresholds
     */
    private fun determineInterpretation(code: String, display: String, value: Double?): String {
        if (value == null) return "NORMAL"

        val codeUpper = (code + " " + display).uppercase()

        return when {
            // Systolic BP
            codeUpper.contains("8480-6") || codeUpper.contains("SYSTOLIC") || codeUpper.contains("SBP") -> {
                when {
                    value < 90 || value > 180 -> "CRITICAL"
                    value < 100 || value > 160 -> "HIGH"
                    value > 140 -> "MODERATE"
                    else -> "NORMAL"
                }
            }

            // Diastolic BP
            codeUpper.contains("8462-4") || codeUpper.contains("DIASTOLIC") || codeUpper.contains("DBP") -> {
                when {
                    value < 60 || value > 120 -> "CRITICAL"
                    value < 70 || value > 100 -> "HIGH"
                    value > 90 -> "MODERATE"
                    else -> "NORMAL"
                }
            }

            // Heart Rate
            codeUpper.contains("8867-4") || codeUpper.contains("HEART") || codeUpper.contains("PULSE") || codeUpper.contains("HR") -> {
                when {
                    value < 40 || value > 150 -> "CRITICAL"
                    value < 50 || value > 120 -> "HIGH"
                    value < 60 || value > 100 -> "MODERATE"
                    else -> "NORMAL"
                }
            }

            // Oxygen Saturation
            codeUpper.contains("59408-5") || codeUpper.contains("SPO2") || codeUpper.contains("O2SAT") || codeUpper.contains("OXYGEN") -> {
                when {
                    value < 88 -> "CRITICAL"
                    value < 92 -> "HIGH"
                    value < 95 -> "MODERATE"
                    else -> "NORMAL"
                }
            }

            // Temperature
            codeUpper.contains("8310-5") || codeUpper.contains("TEMP") -> {
                when {
                    value < 35.0 || value > 40.0 -> "CRITICAL"
                    value < 36.0 || value > 39.0 -> "HIGH"
                    value > 37.5 -> "MODERATE"
                    else -> "NORMAL"
                }
            }

            // Respiratory Rate
            codeUpper.contains("9279-1") || codeUpper.contains("RESPIRATORY") || codeUpper.contains("RR") -> {
                when {
                    value < 8 || value > 30 -> "CRITICAL"
                    value < 10 || value > 25 -> "HIGH"
                    value > 20 -> "MODERATE"
                    else -> "NORMAL"
                }
            }

            // Blood Glucose
            codeUpper.contains("2345-7") || codeUpper.contains("GLUCOSE") || codeUpper.contains("FBS") || codeUpper.contains("RBS") -> {
                when {
                    value < 50 || value > 500 -> "CRITICAL"
                    value < 70 || value > 300 -> "HIGH"
                    value > 180 -> "MODERATE"
                    else -> "NORMAL"
                }
            }

            else -> "NORMAL"
        }
    }

    /**
     * Check if observation is critical
     */
    fun isCritical(observation: ObservationEntity): Boolean {
        return observation.interpretation == "CRITICAL"
    }

    /**
     * Get pending sync count
     */
    suspend fun getPendingSyncCount(): Int = withContext(Dispatchers.IO) {
        observationDao.getPendingSyncObservations().size
    }
}

/**
 * Input data class for recording vitals
 */
data class VitalInput(
    val code: String,
    val codeDisplay: String,
    val value: Double,
    val unit: String
)
