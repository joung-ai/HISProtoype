package com.neurohis.sync

import com.google.gson.Gson
import com.neurohis.data.local.dao.*
import com.neurohis.data.remote.api.*
import com.neurohis.data.remote.dto.*
import com.neurohis.security.TokenStore
import com.neurohis.util.HashUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enhanced Sync Engine with Tiered Priority Strategy
 *
 * Implements intelligent synchronization with:
 * - 4-tier priority system (Critical, High, Medium, Low)
 * - Exponential backoff retry logic
 * - Integrity verification with SHA-256 checksums
 * - Network-aware batching
 * - Conflict resolution
 */
@Singleton
class EnhancedSyncEngine @Inject constructor(
    // DAOs
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao,
    private val observationDao: ObservationDao,
    private val medicationRequestDao: MedicationRequestDao,
    private val clinicalNoteDao: ClinicalNoteDao,
    private val auditLogDao: AuditLogDao,

    // APIs
    private val syncApi: SyncApi,
    private val patientApi: PatientApi,
    private val encounterApi: EncounterApi,
    private val observationApi: ObservationApi,
    private val medicationApi: MedicationApi,
    private val clinicalNoteApi: ClinicalNoteApi,
    private val auditApi: AuditApi,

    // Auth
    private val tokenStore: TokenStore,

    // Transmission Lock Service
    private val transmissionLockService: TransmissionLockService,

    // Utils
    private val gson: Gson
) {

    /**
     * Perform tiered sync based on priorities
     */
    suspend fun performTieredSync(): SyncResult = withContext(Dispatchers.IO) {
        val result = SyncResult()
        var totalFailed = 0

        try {
            // Check authentication
            if (!tokenStore.hasTokens()) {
                result.success = false
                result.error = "Not authenticated"
                return@withContext result
            }

            // Tier 1: CRITICAL - Sync immediately
            val criticalResult = syncCriticalItems()
            result.pushed += criticalResult.itemsSynced
            totalFailed += criticalResult.itemsFailed

            // Tier 2: HIGH - Store-and-forward
            val highResult = syncHighPriorityItems()
            result.pushed += highResult.itemsSynced
            totalFailed += highResult.itemsFailed

            // Tier 3: MEDIUM - Background batch
            val mediumResult = syncMediumPriorityItems()
            result.pushed += mediumResult.itemsSynced
            totalFailed += mediumResult.itemsFailed

            // Tier 4: LOW - Periodic sync
            val lowResult = syncLowPriorityItems()
            result.pushed += lowResult.itemsSynced
            totalFailed += lowResult.itemsFailed

            result.success = totalFailed == 0
            result.completedAt = LocalDateTime.now()
            if (totalFailed > 0) {
                result.error = "$totalFailed items failed to sync"
            }

        } catch (e: Exception) {
            result.success = false
            result.error = e.message
            e.printStackTrace()
        }

        result
    }

    // ==================== TIER 1: CRITICAL ====================

    private suspend fun syncCriticalItems(): TierSyncResult {
        val result = TierSyncResult()

        // Critical medications
        val criticalMeds = medicationRequestDao.getPendingSyncMedications()
            .filter { it.status == "ACTIVE" } // Only active meds are critical

        criticalMeds.forEach { med ->
            try {
                val syncResult = syncMedicationWithRetry(med, SyncPriority.CRITICAL)
                if (syncResult) result.itemsSynced++ else result.itemsFailed++
            } catch (e: Exception) {
                result.itemsFailed++
            }
        }

        // Critical vitals
        val criticalVitals = observationDao.getPendingSyncObservations()
            .filter { isCriticalVital(it) }

        criticalVitals.forEach { vital ->
            try {
                val syncResult = syncCriticalVitalWithRetry(vital)
                if (syncResult) result.itemsSynced++ else result.itemsFailed++
            } catch (e: Exception) {
                result.itemsFailed++
            }
        }

        return result
    }

    private suspend fun syncMedicationWithRetry(
        medication: com.neurohis.data.local.entity.MedicationRequestEntity,
        priority: SyncPriority
    ): Boolean {
        val maxRetries = priority.maxRetries

        // Resolve patient MRN via encounter -> patient chain
        val mrn = medication.encounterId?.let { encId ->
            encounterDao.getEncounterById(encId)?.let { enc ->
                patientDao.getPatientById(enc.patientId)?.mrn
            }
        } ?: ""

        repeat(maxRetries) { attempt ->
            try {
                // Build request
                val request = PrescriptionSubmitRequest(
                    encounterId = medication.encounterId ?: "",
                    patientMrn = mrn,
                    prescriptions = listOf(
                        PrescriptionDto(
                            medicationId = medication.id,
                            drugName = medication.medicationDisplay,
                            genericName = medication.medicationDisplay,
                            dosage = medication.dosageText ?: "",
                            route = medication.route ?: "ORAL",
                            frequency = medication.frequency ?: "",
                            duration = "${medication.durationValue ?: ""} ${medication.durationUnit ?: ""}".trim(),
                            quantity = medication.dispenseQuantity?.toInt() ?: 0,
                            isPNDF = false,
                            prescribedBy = medication.requesterId ?: "",
                            prescribedAt = medication.authoredOn.toString(),
                            status = medication.status
                        )
                    ),
                    syncTimestamp = LocalDateTime.now().toString()
                )

                val response = medicationApi.submitPrescriptions(request)

                if (response.isSuccessful && response.body()?.success == true) {
                    // Mark as synced
                    medicationRequestDao.updateSyncStatus(
                        id = medication.id,
                        status = "SYNCED",
                        version = medication.localVersion + 1,
                        syncedAt = LocalDateTime.now()
                    )
                    return true
                }

            } catch (e: Exception) {
                if (attempt < maxRetries - 1) {
                    delay(priority.getRetryDelay(attempt))
                }
            }
        }

        return false
    }

    private suspend fun syncCriticalVitalWithRetry(
        observation: com.neurohis.data.local.entity.ObservationEntity
    ): Boolean {
        val priority = SyncPriority.CRITICAL

        // Resolve patient MRN via encounter -> patient chain
        val mrn = observation.encounterId?.let { encId ->
            encounterDao.getEncounterById(encId)?.let { enc ->
                patientDao.getPatientById(enc.patientId)?.mrn
            }
        } ?: ""

        repeat(priority.maxRetries) { attempt ->
            try {
                val request = CriticalVitalAlertRequest(
                    encounterId = observation.encounterId ?: "",
                    patientMrn = mrn,
                    observation = ObservationDto(
                        observationId = observation.id,
                        type = extractVitalType(observation),
                        value = extractVitalValue(observation),
                        unit = extractVitalUnit(observation),
                        timestamp = observation.effectiveDateTime.toString(),
                        takenBy = observation.performerId ?: "SYSTEM"
                    ),
                    alertType = "CRITICAL_VITAL",
                    severity = "CRITICAL",
                    notifyUsers = emptyList(),
                    syncTimestamp = LocalDateTime.now().toString()
                )

                val response = observationApi.submitCriticalVitalAlert(request)

                if (response.isSuccessful && response.body()?.success == true) {
                    observationDao.updateSyncStatus(
                        id = observation.id,
                        status = "SYNCED",
                        version = observation.localVersion + 1,
                        syncedAt = LocalDateTime.now()
                    )
                    return true
                }

            } catch (e: Exception) {
                if (attempt < priority.maxRetries - 1) {
                    delay(priority.getRetryDelay(attempt))
                }
            }
        }

        return false
    }

    // ==================== TIER 2: HIGH (Complete Encounters) ====================

    private suspend fun syncHighPriorityItems(): TierSyncResult {
        val result = TierSyncResult()

        // Complete encounters with store-and-forward
        val pendingEncounters = encounterDao.getPendingSyncEncounters()

        pendingEncounters.forEach { encounter ->
            try {
                val syncResult = syncEncounterPacketWithRetry(encounter, SyncPriority.HIGH)
                if (syncResult) result.itemsSynced++ else result.itemsFailed++
            } catch (e: Exception) {
                result.itemsFailed++
            }
        }

        return result
    }

    private suspend fun syncEncounterPacketWithRetry(
        encounter: com.neurohis.data.local.entity.EncounterEntity,
        priority: SyncPriority
    ): Boolean {
        repeat(priority.maxRetries) { attempt ->
            try {
                // Assemble complete patient record packet
                val packet = assembleCompletePacket(encounter)

                // Calculate checksum
                val payload = gson.toJson(packet)
                val checksum = HashUtil.sha256(payload)

                // Create request with checksum
                val packetRequest = packet.copy(checksum = checksum)

                val response = syncApi.uploadPatientRecordPacket(packetRequest)

                if (response.isSuccessful && response.body()?.success == true) {
                    val responseData = response.body()?.data

                    if (responseData?.checksumVerified == true) {
                        // Mark encounter and related items as synced
                        markEncounterSynced(encounter)
                        return true
                    } else {
                        // Checksum mismatch - data corruption
                        throw Exception("Checksum verification failed")
                    }
                }

            } catch (e: Exception) {
                if (attempt < priority.maxRetries - 1) {
                    delay(priority.getRetryDelay(attempt))
                }
            }
        }

        return false
    }

    private suspend fun assembleCompletePacket(
        encounter: com.neurohis.data.local.entity.EncounterEntity
    ): PatientRecordPacketRequest {
        val patient = patientDao.getPatientById(encounter.patientId)
            ?: throw IllegalStateException("Patient not found")

        val vitals = observationDao.getObservationsForEncounterList(encounter.id)
        val meds = medicationRequestDao.getMedicationsForEncounterList(encounter.id)
        val notes = try {
            clinicalNoteDao.getNotesForEncounter(encounter.id)
        } catch (e: Exception) {
            emptyList()
        }

        // Build patient create request
        val patientRequest = PatientCreateRequest(
            mrn = patient.mrn,
            firstName = patient.givenName,
            middleName = "", // Not stored in entity
            lastName = patient.familyName,
            dateOfBirth = patient.birthDate.toString(),
            gender = patient.gender ?: "UNKNOWN",
            bloodType = patient.bloodType,
            contactNumber = patient.phone ?: "",
            address = AddressDto(
                street = patient.addressLine ?: "",
                barangay = "",
                city = patient.city ?: "",
                province = patient.state ?: "",
                zipCode = patient.postalCode ?: ""
            ),
            createdBy = "SYSTEM",
            facilityId = tokenStore.getFacilityId() ?: "",
            deviceId = tokenStore.getDeviceId() ?: "",
            syncTimestamp = LocalDateTime.now().toString()
        )

        // Build encounter request
        val encounterRequest = EncounterCreateRequest(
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
                room = encounter.bedNumber ?: ""
            ),
            vitalSigns = vitals.map { obs ->
                VitalSignDto(
                    type = extractVitalType(obs),
                    value = extractVitalValue(obs),
                    unit = extractVitalUnit(obs),
                    timestamp = obs.effectiveDateTime.toString(),
                    takenBy = obs.performerId ?: "SYSTEM"
                )
            },
            createdBy = "SYSTEM",
            deviceId = tokenStore.getDeviceId() ?: "",
            syncTimestamp = LocalDateTime.now().toString()
        )

        // Build observation list
        val observations = vitals.map { obs ->
            ObservationDto(
                observationId = obs.id,
                type = extractVitalType(obs),
                value = extractVitalValue(obs),
                unit = extractVitalUnit(obs),
                timestamp = obs.effectiveDateTime.toString(),
                takenBy = obs.performerId ?: "SYSTEM"
            )
        }

        // Build medication list
        val medications = meds.map { med ->
            PrescriptionDto(
                medicationId = med.id,
                drugName = med.medicationDisplay,
                genericName = med.medicationDisplay,
                dosage = med.dosageText ?: "",
                route = med.route ?: "ORAL",
                frequency = med.frequency ?: "",
                duration = "${med.durationValue ?: ""} ${med.durationUnit ?: ""}".trim(),
                quantity = med.dispenseQuantity?.toInt() ?: 0,
                isPNDF = false,
                prescribedBy = med.requesterId ?: "",
                prescribedAt = med.authoredOn.toString(),
                status = med.status
            )
        }

        // Build notes list
        val clinicalNotes = notes.map { note ->
            ClinicalNoteUploadRequest(
                noteId = note.id,
                encounterId = encounter.id,
                patientMrn = patient.mrn,
                noteType = note.noteType,
                subjective = extractNoteSection(note, "subjective"),
                objective = extractNoteSection(note, "objective"),
                assessment = extractNoteSection(note, "assessment"),
                plan = extractNoteSection(note, "plan"),
                authorId = note.authorId,
                createdAt = note.createdAt.toString(),
                status = if (note.isSigned) "SIGNED" else "DRAFT",
                syncTimestamp = LocalDateTime.now().toString()
            )
        }

        return PatientRecordPacketRequest(
            packetId = UUID.randomUUID().toString(),
            packetType = "COMPLETE_ENCOUNTER",
            patientMrn = patient.mrn,
            encounterId = encounter.id,
            patient = patientRequest,
            encounter = encounterRequest,
            observations = observations,
            medications = medications,
            notes = clinicalNotes,
            checksum = "", // Will be calculated before sending
            deviceId = tokenStore.getDeviceId() ?: "",
            syncTimestamp = LocalDateTime.now().toString()
        )
    }

    // ==================== TIER 3: MEDIUM ====================

    private suspend fun syncMediumPriorityItems(): TierSyncResult {
        val result = TierSyncResult()
        val priority = SyncPriority.MEDIUM

        // Patient updates
        val pendingPatients = patientDao.getPendingSyncPatients()

        pendingPatients.forEach { patient ->
            try {
                val synced = syncPatientUpdateWithRetry(patient, priority)
                if (synced) result.itemsSynced++ else result.itemsFailed++
            } catch (e: Exception) {
                result.itemsFailed++
            }
        }

        return result
    }

    private suspend fun syncPatientUpdateWithRetry(
        patient: com.neurohis.data.local.entity.PatientEntity,
        priority: SyncPriority
    ): Boolean {
        // Parse allergies from JSON
        val allergies = try {
            gson.fromJson(patient.allergiesJson, Array<String>::class.java)?.toList() ?: emptyList()
        } catch (_: Exception) { emptyList() }

        repeat(priority.maxRetries) { attempt ->
            try {
                val request = PatientUpdateRequest(
                    contactNumber = patient.phone,
                    email = patient.email,
                    address = AddressDto(
                        street = patient.addressLine ?: "",
                        barangay = "",
                        city = patient.city ?: "",
                        province = patient.state ?: "",
                        zipCode = patient.postalCode ?: ""
                    ),
                    allergies = allergies,
                    updatedBy = tokenStore.getUserId() ?: "SYNC_ENGINE",
                    syncTimestamp = LocalDateTime.now().toString()
                )

                val response = patientApi.updatePatient(patient.mrn, request)

                if (response.isSuccessful && response.body()?.success == true) {
                    patientDao.updateSyncStatus(
                        patientId = patient.id,
                        status = "SYNCED",
                        serverVersion = patient.localVersion,
                        syncedAt = LocalDateTime.now()
                    )
                    return true
                }

            } catch (e: Exception) {
                if (attempt < priority.maxRetries - 1) {
                    delay(priority.getRetryDelay(attempt))
                }
            }
        }

        // Mark as failed after all retries exhausted
        patientDao.updateSyncStatus(
            patientId = patient.id,
            status = "FAILED",
            serverVersion = patient.serverVersion,
            syncedAt = LocalDateTime.now()
        )
        return false
    }

    // ==================== TIER 4: LOW ====================

    private suspend fun syncLowPriorityItems(): TierSyncResult {
        val result = TierSyncResult()

        // Audit logs
        val pendingLogs = auditLogDao.getPendingSyncLogs(limit = 500)

        if (pendingLogs.isNotEmpty()) {
            try {
                val request = AuditLogBatchRequest(
                    logs = pendingLogs.map { log ->
                        AuditLogDto(
                            auditId = log.id.toString(),
                            userId = log.userId,
                            userName = log.userName,
                            role = log.userRole,
                            action = log.action,
                            entityType = log.entityType,
                            entityId = log.entityId ?: "",
                            previousValue = log.previousValue ?: "",
                            newValue = log.newValue ?: "",
                            ipAddress = log.ipAddress ?: "",
                            deviceId = log.deviceId ?: "",
                            sessionId = log.sessionId ?: "",
                            timestamp = log.timestamp.toString()
                        )
                    },
                    syncTimestamp = LocalDateTime.now().toString()
                )

                val response = auditApi.uploadAuditLogs(request)

                if (response.isSuccessful && response.body()?.success == true) {
                    auditLogDao.markSynced(
                        pendingLogs.map { it.id },
                        LocalDateTime.now()
                    )
                    result.itemsSynced += pendingLogs.size
                }

            } catch (e: Exception) {
                result.itemsFailed += pendingLogs.size
            }
        }

        return result
    }

    // ==================== Helper Methods ====================

    /**
     * Critical Vital Detection with Philippine Clinical Thresholds
     *
     * Based on Philippine Heart Association and DOH guidelines for critical values:
     * - Blood Pressure: Hypertensive Crisis (>180/120) or Hypotensive Shock (<90/60)
     * - Heart Rate: Severe Bradycardia (<40) or Severe Tachycardia (>150)
     * - Oxygen Saturation: Severe Hypoxemia (<88%)
     * - Temperature: Severe Hypothermia (<35°C) or Hyperpyrexia (>40°C)
     * - Respiratory Rate: Severe Bradypnea (<8) or Severe Tachypnea (>30)
     * - Blood Glucose: Severe Hypoglycemia (<50) or Severe Hyperglycemia (>500)
     */
    private fun isCriticalVital(observation: com.neurohis.data.local.entity.ObservationEntity): Boolean {
        val code = observation.code.uppercase() + " " + observation.codeDisplay.uppercase()
        val value = observation.valueNumber ?: return false

        return when {
            // Blood Pressure - LOINC codes or display names
            code.contains("8480-6") || code.contains("SYSTOLIC") || code.contains("SBP") -> {
                // Systolic BP: Critical if <90 (hypotensive shock) or >180 (hypertensive crisis)
                value < 90 || value > 180
            }
            code.contains("8462-4") || code.contains("DIASTOLIC") || code.contains("DBP") -> {
                // Diastolic BP: Critical if <60 (shock) or >120 (hypertensive emergency)
                value < 60 || value > 120
            }
            code.contains("BLOOD_PRESSURE") || code.contains("BP") -> {
                // Parse combined BP format "120/80"
                parseBPAndCheckCritical(observation.valueString)
            }

            // Heart Rate - LOINC 8867-4
            code.contains("8867-4") || code.contains("HEART_RATE") || code.contains("HR") || code.contains("PULSE") -> {
                // Critical: Severe bradycardia <40 or severe tachycardia >150
                value < 40 || value > 150
            }

            // Oxygen Saturation - LOINC 59408-5
            code.contains("59408-5") || code.contains("OXYGEN_SATURATION") || code.contains("SPO2") || code.contains("O2SAT") -> {
                // Critical: Severe hypoxemia <88%
                value < 88
            }

            // Temperature - LOINC 8310-5
            code.contains("8310-5") || code.contains("TEMPERATURE") || code.contains("TEMP") -> {
                // Critical: Severe hypothermia <35°C or hyperpyrexia >40°C
                value < 35.0 || value > 40.0
            }

            // Respiratory Rate - LOINC 9279-1
            code.contains("9279-1") || code.contains("RESPIRATORY_RATE") || code.contains("RR") -> {
                // Critical: Severe bradypnea <8 or severe tachypnea >30
                value < 8 || value > 30
            }

            // Blood Glucose - LOINC 2345-7
            code.contains("2345-7") || code.contains("BLOOD_GLUCOSE") || code.contains("FBS") || code.contains("RBS") -> {
                // Critical: Severe hypoglycemia <50 mg/dL or severe hyperglycemia >500 mg/dL
                value < 50 || value > 500
            }

            // Glasgow Coma Scale
            code.contains("GCS") || code.contains("9269-2") -> {
                // Critical: GCS <= 8 (severe brain injury)
                value <= 8
            }

            else -> false
        }
    }

    /**
     * Parse combined BP format (e.g., "180/120") and check for critical values
     */
    private fun parseBPAndCheckCritical(bpString: String?): Boolean {
        if (bpString.isNullOrBlank()) return false

        return try {
            val parts = bpString.split("/")
            if (parts.size == 2) {
                val systolic = parts[0].trim().toDoubleOrNull() ?: return false
                val diastolic = parts[1].trim().toDoubleOrNull() ?: return false

                // Hypertensive crisis or hypotensive shock
                systolic < 90 || systolic > 180 || diastolic < 60 || diastolic > 120
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun extractVitalType(observation: com.neurohis.data.local.entity.ObservationEntity): String {
        return observation.codeDisplay
    }

    private fun extractVitalValue(observation: com.neurohis.data.local.entity.ObservationEntity): String {
        return when (observation.valueType) {
            "QUANTITY" -> observation.valueNumber?.toString() ?: ""
            "TEXT" -> observation.valueString ?: ""
            "BOOLEAN" -> observation.valueBoolean?.toString() ?: ""
            "INTEGER" -> observation.valueNumber?.toInt()?.toString() ?: ""
            else -> ""
        }
    }

    private fun extractVitalUnit(observation: com.neurohis.data.local.entity.ObservationEntity): String {
        return observation.valueUnit ?: ""
    }

    private fun extractNoteSection(note: com.neurohis.data.local.entity.ClinicalNoteEntity, section: String): String {
        // Parse note sections from structuredDataJson
        return try {
            val structuredData = gson.fromJson(note.structuredDataJson, Map::class.java)
            structuredData[section]?.toString() ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    private fun extractFirstProvider(providersJson: String): String {
        return try {
            val providers = gson.fromJson(providersJson, List::class.java) as? List<String>
            providers?.firstOrNull() ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    private suspend fun markEncounterSynced(encounter: com.neurohis.data.local.entity.EncounterEntity) {
        val now = LocalDateTime.now()
        encounterDao.updateSyncStatus(encounter.id, "SYNCED", encounter.localVersion, now)

        // Lock the encounter and related records after successful transmission
        val userId = tokenStore.getUserId() ?: "SYSTEM"
        transmissionLockService.markAsTransmitted(encounter.id, userId)
    }
}

data class TierSyncResult(
    var itemsSynced: Int = 0,
    var itemsFailed: Int = 0
)
