package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Medication DTOs ====================

data class PrescriptionSubmitRequest(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("prescriptions")
    val prescriptions: List<PrescriptionDto>,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class PrescriptionDto(
    @SerializedName("medicationId")
    val medicationId: String,

    @SerializedName("drugName")
    val drugName: String,

    @SerializedName("genericName")
    val genericName: String,

    @SerializedName("brandName")
    val brandName: String? = null,

    @SerializedName("dosage")
    val dosage: String,

    @SerializedName("route")
    val route: String, // ORAL, IV, IM, etc.

    @SerializedName("frequency")
    val frequency: String,

    @SerializedName("duration")
    val duration: String,

    @SerializedName("quantity")
    val quantity: Int,

    @SerializedName("instructions")
    val instructions: String? = null,

    @SerializedName("isPNDF")
    val isPNDF: Boolean = false,

    @SerializedName("pndfCode")
    val pndfCode: String? = null,

    @SerializedName("prescribedBy")
    val prescribedBy: String,

    @SerializedName("prescribedAt")
    val prescribedAt: String,

    @SerializedName("status")
    val status: String // ACTIVE, CANCELLED, COMPLETED
)

data class PrescriptionSubmitResponse(
    @SerializedName("prescriptionsCreated")
    val prescriptionsCreated: Int,

    @SerializedName("medicationIds")
    val medicationIds: List<String>,

    @SerializedName("clientMedicationIds")
    val clientMedicationIds: List<String>,

    @SerializedName("prescriptionNumber")
    val prescriptionNumber: String,

    @SerializedName("syncId")
    val syncId: String
)

data class MedicationUpdateRequest(
    @SerializedName("status")
    val status: String,

    @SerializedName("cancellationReason")
    val cancellationReason: String? = null,

    @SerializedName("cancelledBy")
    val cancelledBy: String? = null,

    @SerializedName("cancelledAt")
    val cancelledAt: String? = null,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class MedicationUpdateResponse(
    @SerializedName("medicationId")
    val medicationId: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("updatedAt")
    val updatedAt: String
)
