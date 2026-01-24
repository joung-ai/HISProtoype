package com.neurohis.data.fhir

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * FHIR R4 Patient Resource
 * 
 * https://hl7.org/fhir/R4/patient.html
 * Demographics and administrative information about an individual receiving care.
 */
data class Patient(
    val id: String,
    val identifier: List<Identifier> = emptyList(),
    val active: Boolean = true,
    val name: List<HumanName> = emptyList(),
    val telecom: List<ContactPoint> = emptyList(),
    val gender: AdministrativeGender? = null,
    val birthDate: LocalDate? = null,
    val deceased: Boolean = false,
    val deceasedDateTime: LocalDateTime? = null,
    val address: List<Address> = emptyList(),
    val maritalStatus: CodeableConcept? = null,
    val contact: List<PatientContact> = emptyList(),
    val communication: List<PatientCommunication> = emptyList(),
    val generalPractitioner: List<Reference> = emptyList(),
    val managingOrganization: Reference? = null,
    
    // NeuroHIS Extensions
    val allergies: List<String> = emptyList(),
    val photoUri: String? = null,
    
    // Sync metadata
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val syncStatus: SyncStatus = SyncStatus.Pending
) {
    /**
     * Get the preferred name for display
     */
    fun displayName(): String {
        val officialName = name.find { it.use == NameUse.Official } ?: name.firstOrNull()
        return officialName?.let { 
            "${it.given.joinToString(" ")} ${it.family}".trim()
        } ?: "Unknown"
    }
    
    /**
     * Calculate age from birthDate
     */
    fun age(): Int? {
        return birthDate?.let {
            java.time.Period.between(it, LocalDate.now()).years
        }
    }
}

/**
 * FHIR Identifier
 */
data class Identifier(
    val use: IdentifierUse? = null,
    val type: CodeableConcept? = null,
    val system: String? = null,
    val value: String,
    val period: Period? = null,
    val assigner: Reference? = null
)

enum class IdentifierUse {
    Usual, Official, Temp, Secondary, Old
}

/**
 * FHIR HumanName
 */
data class HumanName(
    val use: NameUse? = null,
    val text: String? = null,
    val family: String? = null,
    val given: List<String> = emptyList(),
    val prefix: List<String> = emptyList(),
    val suffix: List<String> = emptyList(),
    val period: Period? = null
)

enum class NameUse {
    Usual, Official, Temp, Nickname, Anonymous, Old, Maiden
}

/**
 * FHIR ContactPoint (phone, email, etc.)
 */
data class ContactPoint(
    val system: ContactPointSystem? = null,
    val value: String? = null,
    val use: ContactPointUse? = null,
    val rank: Int? = null,
    val period: Period? = null
)

enum class ContactPointSystem {
    Phone, Fax, Email, Pager, Url, Sms, Other
}

enum class ContactPointUse {
    Home, Work, Temp, Old, Mobile
}

/**
 * FHIR Address
 */
data class Address(
    val use: AddressUse? = null,
    val type: AddressType? = null,
    val text: String? = null,
    val line: List<String> = emptyList(),
    val city: String? = null,
    val district: String? = null,
    val state: String? = null,
    val postalCode: String? = null,
    val country: String? = null,
    val period: Period? = null
)

enum class AddressUse {
    Home, Work, Temp, Old, Billing
}

enum class AddressType {
    Postal, Physical, Both
}

/**
 * FHIR AdministrativeGender
 */
enum class AdministrativeGender {
    Male, Female, Other, Unknown
}

/**
 * FHIR Patient Contact (emergency contacts, next of kin)
 */
data class PatientContact(
    val relationship: List<CodeableConcept> = emptyList(),
    val name: HumanName? = null,
    val telecom: List<ContactPoint> = emptyList(),
    val address: Address? = null,
    val gender: AdministrativeGender? = null,
    val organization: Reference? = null,
    val period: Period? = null
)

/**
 * FHIR Patient Communication (language preferences)
 */
data class PatientCommunication(
    val language: CodeableConcept,
    val preferred: Boolean = false
)

/**
 * NeuroHIS Sync Status
 */
enum class SyncStatus {
    Synced,      // Successfully synced with server
    Pending,     // Waiting to be synced
    Conflict,    // Sync conflict detected
    Error        // Sync failed
}
