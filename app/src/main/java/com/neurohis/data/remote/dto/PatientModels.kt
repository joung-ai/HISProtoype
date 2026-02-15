package com.neurohis.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== Patient DTOs ====================

data class PatientCreateRequest(
    @SerializedName("mrn")
    val mrn: String,

    @SerializedName("firstName")
    val firstName: String,

    @SerializedName("middleName")
    val middleName: String? = null,

    @SerializedName("lastName")
    val lastName: String,

    @SerializedName("suffix")
    val suffix: String? = null,

    @SerializedName("dateOfBirth")
    val dateOfBirth: String, // ISO 8601

    @SerializedName("gender")
    val gender: String,

    @SerializedName("bloodType")
    val bloodType: String? = null,

    @SerializedName("civilStatus")
    val civilStatus: String? = null,

    @SerializedName("nationality")
    val nationality: String = "Filipino",

    @SerializedName("religion")
    val religion: String? = null,

    @SerializedName("contactNumber")
    val contactNumber: String,

    @SerializedName("email")
    val email: String? = null,

    @SerializedName("address")
    val address: AddressDto,

    @SerializedName("emergencyContact")
    val emergencyContact: EmergencyContactDto? = null,

    @SerializedName("philHealthNumber")
    val philHealthNumber: String? = null,

    @SerializedName("allergies")
    val allergies: List<String> = emptyList(),

    @SerializedName("medicalHistory")
    val medicalHistory: List<String> = emptyList(),

    @SerializedName("createdBy")
    val createdBy: String,

    @SerializedName("facilityId")
    val facilityId: String,

    @SerializedName("deviceId")
    val deviceId: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class AddressDto(
    @SerializedName("street")
    val street: String,

    @SerializedName("barangay")
    val barangay: String,

    @SerializedName("city")
    val city: String,

    @SerializedName("province")
    val province: String,

    @SerializedName("zipCode")
    val zipCode: String,

    @SerializedName("country")
    val country: String = "Philippines"
)

data class EmergencyContactDto(
    @SerializedName("name")
    val name: String,

    @SerializedName("relationship")
    val relationship: String,

    @SerializedName("contactNumber")
    val contactNumber: String
)

data class PatientCreateResponse(
    @SerializedName("patientId")
    val patientId: String,

    @SerializedName("mrn")
    val mrn: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("createdAt")
    val createdAt: String,

    @SerializedName("syncId")
    val syncId: String
)

data class PatientUpdateRequest(
    @SerializedName("contactNumber")
    val contactNumber: String? = null,

    @SerializedName("email")
    val email: String? = null,

    @SerializedName("address")
    val address: AddressDto? = null,

    @SerializedName("allergies")
    val allergies: List<String>? = null,

    @SerializedName("updatedBy")
    val updatedBy: String,

    @SerializedName("syncTimestamp")
    val syncTimestamp: String
)

data class PatientUpdateResponse(
    @SerializedName("patientId")
    val patientId: String,

    @SerializedName("mrn")
    val mrn: String,

    @SerializedName("updatedAt")
    val updatedAt: String,

    @SerializedName("version")
    val version: Int
)

data class PatientDetailsResponse(
    @SerializedName("patientId")
    val patientId: String,

    @SerializedName("mrn")
    val mrn: String,

    @SerializedName("firstName")
    val firstName: String,

    @SerializedName("lastName")
    val lastName: String,

    @SerializedName("dateOfBirth")
    val dateOfBirth: String,

    @SerializedName("gender")
    val gender: String,

    @SerializedName("bloodType")
    val bloodType: String?,

    @SerializedName("contactNumber")
    val contactNumber: String,

    @SerializedName("allergies")
    val allergies: List<String>,

    @SerializedName("philHealthNumber")
    val philHealthNumber: String?,

    @SerializedName("lastEncounter")
    val lastEncounter: String?,

    @SerializedName("status")
    val status: String
)

data class PatientSearchRequest(
    @SerializedName("query")
    val query: String,

    @SerializedName("filters")
    val filters: PatientSearchFilters? = null,

    @SerializedName("limit")
    val limit: Int = 20,

    @SerializedName("offset")
    val offset: Int = 0
)

data class PatientSearchFilters(
    @SerializedName("gender")
    val gender: String? = null,

    @SerializedName("ageRange")
    val ageRange: AgeRange? = null,

    @SerializedName("facilityId")
    val facilityId: String? = null
)

data class AgeRange(
    @SerializedName("min")
    val min: Int,

    @SerializedName("max")
    val max: Int
)

data class PatientSearchResponse(
    @SerializedName("results")
    val results: List<PatientSearchResult>,

    @SerializedName("total")
    val total: Int,

    @SerializedName("limit")
    val limit: Int,

    @SerializedName("offset")
    val offset: Int
)

data class PatientSearchResult(
    @SerializedName("patientId")
    val patientId: String,

    @SerializedName("mrn")
    val mrn: String,

    @SerializedName("fullName")
    val fullName: String,

    @SerializedName("dateOfBirth")
    val dateOfBirth: String,

    @SerializedName("gender")
    val gender: String,

    @SerializedName("contactNumber")
    val contactNumber: String
)
