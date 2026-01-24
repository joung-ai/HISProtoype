package com.neurohis.philhealth.cf4

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * ClaimData: Core data class for PhilHealth CF4 claim generation.
 * Maps SOAP note fields to eClaims XML schema requirements.
 */
data class ClaimData(
    // Patient Demographics
    val patientId: String,
    val philHealthPin: String,           // Format: XX-XXXXXXXXX-X
    val lastName: String,
    val firstName: String,
    val middleName: String?,
    val birthDate: LocalDate,
    val sex: Sex,
    
    // Admission Details
    val admissionDate: LocalDateTime,
    val dischargeDate: LocalDateTime?,
    val patientType: PatientType,
    
    // Clinical Content (from SOAP)
    val subjective: String,               // Chief complaint + HPI
    val objective: String,                // Physical exam findings
    val vitals: VitalSigns?,
    val assessment: String,               // Clinical impression
    val plan: String,                     // Treatment plan
    
    // Coded Data
    val icdCodes: List<ICDCode>,          // Primary + Secondary diagnoses
    val medications: List<Medication>,
    val procedures: List<Procedure>,
    
    // Facility Info
    val hciCode: String,                  // HCI Accreditation Code
    val attendingPhysician: Physician
)

data class VitalSigns(
    val systolic: Int,
    val diastolic: Int,
    val heartRate: Int,
    val respiratoryRate: Int,
    val temperature: Float,
    val oxygenSaturation: Int?,
    val weight: Float?,
    val height: Float?
) {
    val bmi: Float?
        get() = if (weight != null && height != null && height > 0) {
            weight / (height / 100f) / (height / 100f)
        } else null
}

data class ICDCode(
    val code: String,                     // e.g., "I10"
    val description: String,              // e.g., "Essential hypertension"
    val isPrimary: Boolean
)

data class Medication(
    val genericName: String,
    val brandName: String?,
    val pndfCode: String?,                // null = Non-PNDF
    val dosage: String,
    val frequency: String,
    val quantity: Int,
    val unitPrice: Double?
)

data class Procedure(
    val rvCode: String,                   // RVS Code
    val description: String,
    val datePerformed: LocalDate,
    val laterality: Laterality?
)

data class Physician(
    val prcLicense: String,
    val tin: String,
    val lastName: String,
    val firstName: String,
    val specialization: String
)

enum class Sex { MALE, FEMALE }

enum class PatientType {
    INPATIENT,
    OUTPATIENT,
    EMERGENCY
}

enum class Laterality {
    LEFT, RIGHT, BILATERAL, NOT_APPLICABLE
}

/**
 * Extension to check if claim has specific ICD codes.
 */
fun ClaimData.hasICD(vararg codes: String): Boolean {
    return icdCodes.any { icd -> 
        codes.any { code -> icd.code.startsWith(code) }
    }
}
