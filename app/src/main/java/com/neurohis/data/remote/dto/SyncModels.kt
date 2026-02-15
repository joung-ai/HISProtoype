package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Sync DTOs ====================

data class PatientRecordPacketRequest(
    @SerializedName("packetId")
    val packetId: String,

    @SerializedName("packetType")
    val packetType: String, // COMPLETE_ENCOUNTER, PATIENT_UPDATE, etc.

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("encounterId")
    val encounterId: String? = null,

    @SerializedName("patient")
    val patient: PatientCreateRequest? = null,

    @SerializedName("encounter")
    val encounter: EncounterCreateRequest? = null,

    @SerializedName("observations")
    val observations: List<ObservationDto> = emptyList(),

    @SerializedName("medications")
    val medications: List<PrescriptionDto> = emptyList(),

    @SerializedName("notes")
    val notes: List<ClinicalNoteUploadRequest> = emptyList(),

    @SerializedName("fpeRecords")
    val fpeRecords: List<FpeRecordDto> = emptyList(),

    @SerializedName("checksum")
    val checksum: String,

    @SerializedName("deviceId")
    val deviceId: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class FpeRecordDto(
    @SerializedName("recordType")
    val recordType: String, // FAMILY_PLANNING, ELDERLY_CARE

    @SerializedName("smokingStatus")
    val smokingStatus: String? = null,

    @SerializedName("alcoholIntake")
    val alcoholIntake: String? = null,

    @SerializedName("familyHistory")
    val familyHistory: List<String> = emptyList(),

    @SerializedName("recordData")
    val recordData: String // JSON string of additional FPE data
)

data class PatientRecordPacketResponse(
    @SerializedName("packetId")
    val packetId: String,

    @SerializedName("clientPacketId")
    val clientPacketId: String,

    @SerializedName("status")
    val status: String, // PROCESSED, FAILED

    @SerializedName("checksumVerified")
    val checksumVerified: Boolean,

    @SerializedName("recordsProcessed")
    val recordsProcessed: RecordsProcessedDto,

    @SerializedName("syncId")
    val syncId: String,

    @SerializedName("processedAt")
    val processedAt: String
)

data class RecordsProcessedDto(
    @SerializedName("patients")
    val patients: Int,

    @SerializedName("encounters")
    val encounters: Int,

    @SerializedName("observations")
    val observations: Int,

    @SerializedName("medications")
    val medications: Int,

    @SerializedName("notes")
    val notes: Int,

    @SerializedName("fpeRecords")
    val fpeRecords: Int
)

data class SyncVerifyRequest(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("checksum")
    val checksum: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class SyncVerifyResponse(
    @SerializedName("verified")
    val verified: Boolean,

    @SerializedName("serverChecksum")
    val serverChecksum: String,

    @SerializedName("lastSyncedAt")
    val lastSyncedAt: String
)

data class SyncStatusResponse(
    @SerializedName("deviceId")
    val deviceId: String,

    @SerializedName("lastSyncAt")
    val lastSyncAt: String,

    @SerializedName("pendingUploads")
    val pendingUploads: Int,

    @SerializedName("syncedToday")
    val syncedToday: Int,

    @SerializedName("failedSyncs")
    val failedSyncs: Int,

    @SerializedName("queueStatus")
    val queueStatus: SyncQueueStatusDto
)

data class SyncQueueStatusDto(
    @SerializedName("patients")
    val patients: Int,

    @SerializedName("encounters")
    val encounters: Int,

    @SerializedName("observations")
    val observations: Int,

    @SerializedName("medications")
    val medications: Int,

    @SerializedName("notes")
    val notes: Int
)
