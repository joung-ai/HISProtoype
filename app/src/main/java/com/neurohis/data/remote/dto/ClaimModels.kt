package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Claim DTOs ====================

data class PhilHealthClaimSubmitRequest(
    @SerializedName("claimId")
    val claimId: String,

    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("philHealthNumber")
    val philHealthNumber: String,

    @SerializedName("claimType")
    val claimType: String, // CF4

    @SerializedName("icd10Codes")
    val icd10Codes: List<Icd10CodeDto>,

    @SerializedName("rvsCodes")
    val rvsCodes: List<RvsCodeDto>,

    @SerializedName("totalAmount")
    val totalAmount: Double,

    @SerializedName("cf4XmlData")
    val cf4XmlData: String,

    @SerializedName("encryptedPayload")
    val encryptedPayload: String,

    @SerializedName("submittedBy")
    val submittedBy: String,

    @SerializedName("submittedAt")
    val submittedAt: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class Icd10CodeDto(
    @SerializedName("code")
    val code: String,

    @SerializedName("description")
    val description: String,

    @SerializedName("type")
    val type: String // PRIMARY, SECONDARY
)

data class RvsCodeDto(
    @SerializedName("code")
    val code: String,

    @SerializedName("description")
    val description: String,

    @SerializedName("amount")
    val amount: Double
)

data class PhilHealthClaimSubmitResponse(
    @SerializedName("claimId")
    val claimId: String,

    @SerializedName("clientClaimId")
    val clientClaimId: String,

    @SerializedName("philHealthTrackingNumber")
    val philHealthTrackingNumber: String,

    @SerializedName("status")
    val status: String, // QUEUED, SUBMITTED, APPROVED, DENIED

    @SerializedName("submittedAt")
    val submittedAt: String,

    @SerializedName("estimatedProcessingTime")
    val estimatedProcessingTime: String,

    @SerializedName("syncId")
    val syncId: String
)

data class ClaimStatusResponse(
    @SerializedName("claimId")
    val claimId: String,

    @SerializedName("philHealthTrackingNumber")
    val philHealthTrackingNumber: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("statusHistory")
    val statusHistory: List<ClaimStatusHistoryDto>,

    @SerializedName("remarks")
    val remarks: String?
)

data class ClaimStatusHistoryDto(
    @SerializedName("status")
    val status: String,

    @SerializedName("timestamp")
    val timestamp: String,

    @SerializedName("approvedAmount")
    val approvedAmount: Double? = null
)

data class ChargeSubmitRequest(
    @SerializedName("encounterId")
    val encounterId: String,

    @SerializedName("patientMrn")
    val patientMrn: String,

    @SerializedName("charges")
    val charges: List<ChargeDto>,

    @SerializedName("totalCharges")
    val totalCharges: Double,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class ChargeDto(
    @SerializedName("chargeId")
    val chargeId: String,

    @SerializedName("chargeType")
    val chargeType: String, // CONSULTATION, MEDICATION, LAB, IMAGING

    @SerializedName("description")
    val description: String,

    @SerializedName("rvsCode")
    val rvsCode: String? = null,

    @SerializedName("quantity")
    val quantity: Int,

    @SerializedName("unitPrice")
    val unitPrice: Double,

    @SerializedName("totalAmount")
    val totalAmount: Double,

    @SerializedName("chargedBy")
    val chargedBy: String,

    @SerializedName("chargedAt")
    val chargedAt: String
)

data class ChargeSubmitResponse(
    @SerializedName("chargesCreated")
    val chargesCreated: Int,

    @SerializedName("chargeIds")
    val chargeIds: List<String>,

    @SerializedName("billingNumber")
    val billingNumber: String,

    @SerializedName("totalAmount")
    val totalAmount: Double,

    @SerializedName("syncId")
    val syncId: String
)
