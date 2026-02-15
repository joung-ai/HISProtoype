package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Observation DTOs ====================

data class ObservationBatchRequest(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("observations")
    val observations: List<ObservationDto>,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class ObservationDto(
    @SerializedName("observationId")
    val observationId: String,

    @SerializedName("type")
    val type: String,

    @SerializedName("value")
    val value: String,

    @SerializedName("unit")
    val unit: String,

    @SerializedName("timestamp")
    val timestamp: String,

    @SerializedName("takenBy")
    val takenBy: String,

    @SerializedName("deviceId")
    val deviceId: String? = null
)

data class ObservationBatchResponse(
    @SerializedName("observationsCreated")
    val observationsCreated: Int,

    @SerializedName("observationIds")
    val observationIds: List<String>,

    @SerializedName("syncId")
    val syncId: String
)

data class CriticalVitalAlertRequest(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("observation")
    val observation: ObservationDto,

    @SerializedName("alertType")
    val alertType: String, // HYPERTENSIVE_CRISIS, LOW_O2_SAT, etc.

    @SerializedName("severity")
    val severity: String, // CRITICAL, WARNING

    @SerializedName("notifyUsers")
    val notifyUsers: List<String>,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class CriticalVitalAlertResponse(
    @SerializedName("alertId")
    val alertId: String,

    @SerializedName("notificationsSent")
    val notificationsSent: Int,

    @SerializedName("status")
    val status: String
)
