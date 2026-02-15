package com.neurohis.sync

import com.google.gson.annotations.SerializedName

data class PatientRecordPacket(
    val packetId: String,
    val timestamp: Long,
    val patientProfile: PatientProfile,
    val encounter: EncounterData
)

data class PatientProfile(
    val philhealthId: String?,
    val hospitalNo: String,
    val lastName: String,
    val firstName: String,
    val birthDate: String, // ISO8601
    val sex: String
)

data class EncounterData(
    val encounterId: String,
    val admissionDate: String, // ISO8601
    val dischargeDate: String?,
    val caseRateCode: String?,
    val diagnosis: List<DiagnosisEntry>,
    val vitals: List<VitalSign>,
    val meds: List<MedicationOrder>,
    val clinicalNotes: ClinicalNotesData?,
    val fpeData: FpeData?
)

data class ClinicalNotesData(
    val subjective: String,
    val objective: String,
    val assessment: String,
    val plan: String
)

data class DiagnosisEntry(
    val icdCode: String,
    val description: String,
    val type: String // "Admission", "Discharge", "Final"
)

data class VitalSign(
    val dateTime: String,
    val bpSystolic: Int,
    val bpDiastolic: Int,
    val hr: Int,
    val rr: Int,
    val temp: Double
)

data class MedicationOrder(
    val drugCode: String?,
    val genericName: String,
    val dosage: String,
    val frequency: String,
    val route: String
)

data class FpeData(
    val smokingStatus: String,
    val alcoholIntake: String,
    val familyHistory: List<String>
)
