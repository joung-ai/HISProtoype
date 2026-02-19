package com.neurohis.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.neurohis.data.local.dao.*
import com.neurohis.data.remote.api.SyncApi
import com.neurohis.data.remote.dto.*
import com.neurohis.security.SessionManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.UUID

@HiltWorker
class UnidirectionalSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val encounterDao: EncounterDao,
    private val patientDao: PatientDao,
    private val observationDao: ObservationDao,
    private val medicationRequestDao: MedicationRequestDao,
    private val clinicalNoteDao: ClinicalNoteDao,
    private val transmissionLockService: TransmissionLockService,
    private val syncApi: SyncApi,
    private val sessionManager: SessionManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // 1. periodic sync check or manual trigger
            // 2. Query encounters pending transmission
            val pendingEncounters = transmissionLockService.getPendingTransmissions()
            
            if (pendingEncounters.isEmpty()) {
                return@withContext Result.success()
            }

            var successCount = 0
            val deviceId = sessionManager.getDeviceId()
            val userId = sessionManager.getCurrentUserName() ?: "SYNC_WORKER"

            for (encounterId in pendingEncounters) {
                try {
                    // Fetch full data
                    val encounter = encounterDao.getEncounterById(encounterId) ?: continue
                    val patient = patientDao.getPatientById(encounter.patientId) ?: continue
                    val observations = observationDao.getObservationsForEncounterList(encounterId)
                    val medications = medicationRequestDao.getMedicationsForEncounterList(encounterId)
                    val notes = clinicalNoteDao.getNotesForEncounter(encounterId)

                    // Map to DTOs
                    val preChecksumPacket = PatientRecordPacketRequest(
                        packetId = UUID.randomUUID().toString(),
                        packetType = "COMPLETE_ENCOUNTER",
                        patientMrn = patient.mrn,
                        encounterId = encounterId,
                        patient = PatientCreateRequest(
                            mrn = patient.mrn,
                            firstName = patient.givenName,
                            lastName = patient.familyName,
                            dateOfBirth = patient.birthDate.toString(),
                            gender = patient.gender ?: "UNKNOWN",
                            contactNumber = patient.phone ?: "",
                            address = AddressDto(
                                street = patient.addressLine ?: "",
                                barangay = "", // Not in Entity
                                city = patient.city ?: "",
                                province = patient.state ?: "",
                                zipCode = patient.postalCode ?: ""
                            ),
                            createdBy = userId,
                            facilityId = encounter.locationId ?: "DEFAULT",
                            deviceId = deviceId,
                            syncTimestamp = java.time.LocalDateTime.now().toString()
                        ),
                        encounter = EncounterCreateRequest(
                            encounterId = encounterId,
                            patientMrn = patient.mrn,
                            encounterType = encounter.encounterType ?: "Consultation",
                            chiefComplaint = encounter.chiefComplaint ?: "",
                            admissionDateTime = encounter.startDateTime.toString(),
                            status = encounter.status,
                            attendingPhysician = userId, // default to verifying user as provider list is JSON
                            facility = FacilityDto(
                                facilityId = encounter.locationId ?: "DEFAULT",
                                department = encounter.departmentCode ?: "General",
                                room = encounter.bedNumber
                            ),
                            createdBy = userId,
                            deviceId = deviceId,
                            syncTimestamp = java.time.LocalDateTime.now().toString()
                        ),
                        observations = observations.map { obs ->
                            ObservationDto(
                                observationId = obs.id,
                                type = obs.category,
                                value = obs.valueString ?: obs.valueNumber?.toString() ?: obs.valueBoolean?.toString() ?: "",
                                unit = obs.valueUnit ?: "",
                                timestamp = obs.effectiveDateTime.toString(),
                                takenBy = obs.performerId ?: "UNKNOWN",
                                deviceId = deviceId
                            )
                        },
                        medications = medications.map { med ->
                            PrescriptionDto(
                                medicationId = med.id,
                                drugName = med.medicationDisplay,
                                genericName = med.medicationDisplay, // Fallback as entity doesn't split it
                                brandName = null,
                                dosage = "${med.doseValue ?: ""} ${med.doseUnit ?: ""}".trim(),
                                route = med.route ?: "ORAL",
                                frequency = med.frequency ?: "QD",
                                duration = "${med.durationValue ?: ""} ${med.durationUnit ?: ""}".trim(),
                                quantity = med.dispenseQuantity?.toInt() ?: 0,
                                instructions = med.patientInstructions ?: "",
                                isPNDF = false, // Todo: check code system
                                pndfCode = null,
                                prescribedBy = med.requesterId ?: "UNKNOWN",
                                prescribedAt = med.authoredOn.toString(),
                                status = med.status
                            )
                        },
                        notes = notes.map { note ->
                            ClinicalNoteUploadRequest(
                                noteId = note.id,
                                encounterId = encounterId,
                                patientMrn = patient.mrn,
                                noteType = note.noteType,
                                subjective = note.textContent, // Fallback to content
                                objective = "", // Structured data not expanded
                                assessment = "",
                                plan = "",
                                authorId = note.authorId,
                                createdAt = note.createdAt.toString(),
                                status = note.status,
                                syncTimestamp = java.time.LocalDateTime.now().toString(),
                                hasCanvas = note.inkDataJson != "[]", // Fixed check
                                canvasData = if (note.inkDataJson != "[]") {
                                    CanvasDataDto(strokes = note.inkDataJson) // Fixed field
                                } else null
                            )
                        },
                        checksum = "",
                        deviceId = deviceId,
                        syncTimestamp = java.time.LocalDateTime.now().toString()
                    )

                    // Calculate SHA-256 checksum from packet payload
                    val packetJson = com.google.gson.Gson().toJson(preChecksumPacket)
                    val checksum = com.neurohis.util.HashUtil.sha256(packetJson)
                    val packet = preChecksumPacket.copy(checksum = checksum)

                    // Upload
                    val response = syncApi.uploadPatientRecordPacket(packet)

                    if (response.isSuccessful && response.body()?.success == true) {
                        // Lock record
                        transmissionLockService.markAsTransmitted(encounterId, userId)
                        successCount++
                    } else {
                        // Log failure
                        android.util.Log.e("SyncWorker", "Failed to sync encounter $encounterId: ${response.code()} ${response.message()}")
                    }

                } catch (e: Exception) {
                    android.util.Log.e("SyncWorker", "Error syncing encounter $encounterId", e)
                }
            }

            if (successCount > 0) Result.success() else Result.retry()

        } catch (e: Exception) {
            Result.failure()
        }
    }
}
