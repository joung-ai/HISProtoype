package com.neurohis.domain.model

import java.time.LocalDate

/**
 * PatientRecord: Unified domain model for a patient's complete medical history.
 * Aggregates data from local database, sync packets, and FHIR resources.
 */
data class PatientRecord(
    val patientId: String,
    val profile: Profile,
    val encounters: List<EncounterSummary>,
    val activeProblems: List<String>, // List of ICD-10 descriptions
    val activeMedications: List<String>, // List of generic names
    val lastVisit: LocalDate?
)

data class Profile(
    val mrn: String,
    val firstName: String,
    val lastName: String,
    val birthDate: LocalDate,
    val gender: String,
    val philHealthId: String?
)

data class EncounterSummary(
    val encounterId: String,
    val date: LocalDate,
    val type: String, // Inpatient, Outpatient, Konsulta
    val chiefComplaint: String,
    val diagnosis: String?,
    val attendingPhysician: String
)
