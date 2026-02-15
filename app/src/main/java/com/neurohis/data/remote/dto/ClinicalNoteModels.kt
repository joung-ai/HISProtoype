package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Clinical Note DTOs ====================

data class ClinicalNoteUploadRequest(
    @SerializedName("noteId")
    val noteId: String,

    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("noteType")
    val noteType: String, // SOAP, PROGRESS, DISCHARGE

    @SerializedName("subjective")
    val subjective: String? = null,

    @SerializedName("objective")
    val objective: String? = null,

    @SerializedName("assessment")
    val assessment: String? = null,

    @SerializedName("plan")
    val plan: String? = null,

    @SerializedName("icd10Codes")
    val icd10Codes: List<String> = emptyList(),

    @SerializedName("rvsCodes")
    val rvsCodes: List<String> = emptyList(),

    @SerializedName("hasCanvas")
    val hasCanvas: Boolean = false,

    @SerializedName("canvasData")
    val canvasData: CanvasDataDto? = null,

    @SerializedName("authorId")
    val authorId: String,

    @SerializedName("createdAt")
    val createdAt: String,

    @SerializedName("status")
    val status: String, // DRAFT, SIGNED, FINALIZED

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class CanvasDataDto(
    @SerializedName("strokes")
    val strokes: String, // JSON string of stroke data

    @SerializedName("recognizedText")
    val recognizedText: String? = null,

    @SerializedName("inkRecognitionUsed")
    val inkRecognitionUsed: Boolean = false
)

data class ClinicalNoteUploadResponse(
    @SerializedName("noteId")
    val noteId: String,

    @SerializedName("clientNoteId")
    val clientNoteId: String,

    @SerializedName("canvasUrl")
    val canvasUrl: String? = null,

    @SerializedName("status")
    val status: String,

    @SerializedName("createdAt")
    val createdAt: String,

    @SerializedName("syncId")
    val syncId: String
)

data class NoteSignRequest(
    @SerializedName("signature")
    val signature: String, // Base64 encoded

    @SerializedName("signatureType")
    val signatureType: String, // BIOMETRIC, DIGITAL, HANDWRITTEN

    @SerializedName("signedBy")
    val signedBy: String,

    @SerializedName("signedAt")
    val signedAt: String,

    @SerializedName("finalDiagnosis")
    val finalDiagnosis: String,

    @SerializedName("icd10Codes")
    val icd10Codes: List<String>,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class NoteSignResponse(
    @SerializedName("noteId")
    val noteId: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("signedAt")
    val signedAt: String,

    @SerializedName("version")
    val version: Int
)
