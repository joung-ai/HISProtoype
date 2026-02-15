package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Encounter DTOs ====================

data class EncounterCreateRequest(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("encounterType")
    val encounterType: String, // OUTPATIENT, INPATIENT, EMERGENCY

    @SerializedName("chiefComplaint")
    val chiefComplaint: String,

    @SerializedName("admissionDateTime")
    val admissionDateTime: String,

    @SerializedName("status")
    val status: String, // IN_PROGRESS, CLOSED

    @SerializedName("attendingPhysician")
    val attendingPhysician: String,

    @SerializedName("facility")
    val facility: FacilityDto,

    @SerializedName("vitalSigns")
    val vitalSigns: List<VitalSignDto> = emptyList(),

    @SerializedName("createdBy")
    val createdBy: String,

    @SerializedName("deviceId")
    val deviceId: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class FacilityDto(
    @SerializedName("facilityId")
    val facilityId: String,

    @SerializedName("department")
    val department: String,

    @SerializedName("room")
    val room: String? = null
)

data class VitalSignDto(
    @SerializedName("type")
    val type: String, // BLOOD_PRESSURE, TEMPERATURE, HEART_RATE, etc.

    @SerializedName("value")
    val value: String,

    @SerializedName("unit")
    val unit: String,

    @SerializedName("timestamp")
    val timestamp: String,

    @SerializedName("takenBy")
    val takenBy: String
)

data class EncounterCreateResponse(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("clientEncounterId")
    val clientEncounterId: String,

    @SerializedName("patientId")
    val patientId: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("createdAt")
    val createdAt: String,

    @SerializedName("syncId")
    val syncId: String
)

data class EncounterUpdateRequest(
    @SerializedName("status")
    val status: String? = null,

    @SerializedName("vitalSigns")
    val vitalSigns: List<VitalSignDto>? = null,

    @SerializedName("updatedBy")
    val updatedBy: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class EncounterUpdateResponse(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("updatedAt")
    val updatedAt: String,

    @SerializedName("version")
    val version: Int
)

data class EncounterCloseRequest(
    @SerializedName("dischargeDateTime")
    val dischargeDateTime: String,

    @SerializedName("dischargeDisposition")
    val dischargeDisposition: String, // DISCHARGED_HOME, TRANSFERRED, DECEASED

    @SerializedName("followUpInstructions")
    val followUpInstructions: String? = null,

    @SerializedName("closedBy")
    val closedBy: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class EncounterCloseResponse(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("dischargeDateTime")
    val dischargeDateTime: String,

    @SerializedName("closedAt")
    val closedAt: String
)
