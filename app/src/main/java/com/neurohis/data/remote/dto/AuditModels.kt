package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Audit DTOs ====================

data class AuditLogBatchRequest(
    @SerializedName("logs")
    val logs: List<AuditLogDto>,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class AuditLogDto(
    @SerializedName("auditId")
    val auditId: String,

    @SerializedName("userId")
    val userId: String,

    @SerializedName("userName")
    val userName: String,

    @SerializedName("role")
    val role: String,

    @SerializedName("action")
    val action: String, // CREATE, EDIT, SIGN, DELETE, VIEW

    @SerializedName("entityType")
    val entityType: String, // ENCOUNTER, PATIENT, CLINICAL_NOTE, etc.

    @SerializedName("entityId")
    val entityId: String,

    @SerializedName("previousValue")
    val previousValue: String? = null,

    @SerializedName("newValue")
    val newValue: String? = null,

    @SerializedName("ipAddress")
    val ipAddress: String,

    @SerializedName("deviceId")
    val deviceId: String,

    @SerializedName("sessionId")
    val sessionId: String,

    @SerializedName("timestamp")
    val timestamp: String
)

data class AuditLogBatchResponse(
    @SerializedName("logsReceived")
    val logsReceived: Int,

    @SerializedName("status")
    val status: String, // ARCHIVED

    @SerializedName("syncId")
    val syncId: String
)
