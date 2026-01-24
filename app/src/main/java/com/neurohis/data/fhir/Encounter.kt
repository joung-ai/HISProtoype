package com.neurohis.data.fhir

import java.time.LocalDateTime

/**
 * FHIR R4 Encounter Resource
 * 
 * https://hl7.org/fhir/R4/encounter.html
 * An interaction between a patient and healthcare provider.
 */
data class Encounter(
    val id: String,
    val identifier: List<Identifier> = emptyList(),
    val status: EncounterStatus,
    val statusHistory: List<EncounterStatusHistory> = emptyList(),
    val encounterClass: Coding,
    val classHistory: List<EncounterClassHistory> = emptyList(),
    val type: List<CodeableConcept> = emptyList(),
    val serviceType: CodeableConcept? = null,
    val priority: CodeableConcept? = null,
    val subject: Reference,  // Patient reference
    val participant: List<EncounterParticipant> = emptyList(),
    val period: Period? = null,
    val reasonCode: List<CodeableConcept> = emptyList(),
    val reasonReference: List<Reference> = emptyList(),
    val diagnosis: List<EncounterDiagnosis> = emptyList(),
    val hospitalization: EncounterHospitalization? = null,
    val location: List<EncounterLocation> = emptyList(),
    val serviceProvider: Reference? = null,
    
    // NeuroHIS Extensions
    val chiefComplaint: String? = null,
    val triageLevel: TriageLevel? = null,
    val bedNumber: String? = null,
    
    // Sync metadata
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val syncStatus: SyncStatus = SyncStatus.Pending
)

/**
 * FHIR Encounter Status
 */
enum class EncounterStatus {
    Planned,
    Arrived,
    Triaged,
    InProgress,
    OnLeave,
    Finished,
    Cancelled,
    EnteredInError,
    Unknown
}

/**
 * NeuroHIS Triage Level (ESI)
 */
enum class TriageLevel(val description: String, val targetTime: String) {
    One("Resuscitation", "Immediate"),
    Two("Emergent", "< 10 min"),
    Three("Urgent", "< 30 min"),
    Four("Less Urgent", "< 60 min"),
    Five("Non-Urgent", "< 120 min")
}

data class EncounterStatusHistory(
    val status: EncounterStatus,
    val period: Period
)

data class EncounterClassHistory(
    val encounterClass: Coding,
    val period: Period
)

data class EncounterParticipant(
    val type: List<CodeableConcept> = emptyList(),
    val period: Period? = null,
    val individual: Reference? = null
)

data class EncounterDiagnosis(
    val condition: Reference,
    val use: CodeableConcept? = null,
    val rank: Int? = null
)

data class EncounterHospitalization(
    val preAdmissionIdentifier: Identifier? = null,
    val origin: Reference? = null,
    val admitSource: CodeableConcept? = null,
    val reAdmission: CodeableConcept? = null,
    val dietPreference: List<CodeableConcept> = emptyList(),
    val specialCourtesy: List<CodeableConcept> = emptyList(),
    val specialArrangement: List<CodeableConcept> = emptyList(),
    val destination: Reference? = null,
    val dischargeDisposition: CodeableConcept? = null
)

data class EncounterLocation(
    val location: Reference,
    val status: EncounterLocationStatus? = null,
    val physicalType: CodeableConcept? = null,
    val period: Period? = null
)

enum class EncounterLocationStatus {
    Planned, Active, Reserved, Completed
}

/**
 * FHIR Encounter Class Codes
 */
object EncounterClass {
    val Ambulatory = Coding(
        system = "http://terminology.hl7.org/CodeSystem/v3-ActCode",
        code = "AMB",
        display = "ambulatory"
    )
    val Emergency = Coding(
        system = "http://terminology.hl7.org/CodeSystem/v3-ActCode",
        code = "EMER",
        display = "emergency"
    )
    val Inpatient = Coding(
        system = "http://terminology.hl7.org/CodeSystem/v3-ActCode",
        code = "IMP",
        display = "inpatient encounter"
    )
    val ShortStay = Coding(
        system = "http://terminology.hl7.org/CodeSystem/v3-ActCode",
        code = "SS",
        display = "short stay"
    )
}
