package com.neurohis.data.fhir

import java.time.LocalDateTime

/**
 * FHIR R4 MedicationRequest Resource
 * 
 * https://hl7.org/fhir/R4/medicationrequest.html
 * An order or request for a medication (prescription).
 */
data class MedicationRequest(
    val id: String,
    val identifier: List<Identifier> = emptyList(),
    val status: MedicationRequestStatus,
    val statusReason: CodeableConcept? = null,
    val intent: MedicationRequestIntent,
    val category: List<CodeableConcept> = emptyList(),
    val priority: MedicationRequestPriority? = null,
    val doNotPerform: Boolean = false,
    val medication: MedicationReference,
    val subject: Reference,
    val encounter: Reference? = null,
    val authoredOn: LocalDateTime? = null,
    val requester: Reference? = null,
    val performer: Reference? = null,
    val performerType: CodeableConcept? = null,
    val reasonCode: List<CodeableConcept> = emptyList(),
    val reasonReference: List<Reference> = emptyList(),
    val note: List<Annotation> = emptyList(),
    val dosageInstruction: List<Dosage> = emptyList(),
    val dispenseRequest: DispenseRequest? = null,
    val substitution: MedicationSubstitution? = null,
    
    // Sync metadata
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val syncStatus: SyncStatus = SyncStatus.Pending
)

enum class MedicationRequestStatus {
    Active,
    OnHold,
    Cancelled,
    Completed,
    EnteredInError,
    Stopped,
    Draft,
    Unknown
}

enum class MedicationRequestIntent {
    Proposal,
    Plan,
    Order,
    OriginalOrder,
    ReflexOrder,
    FillerOrder,
    InstanceOrder,
    Option
}

enum class MedicationRequestPriority {
    Routine,
    Urgent,
    Asap,
    Stat
}

/**
 * Medication Reference - can be codeable concept or reference
 */
sealed class MedicationReference {
    data class CodeConcept(val medication: CodeableConcept) : MedicationReference()
    data class Ref(val reference: Reference) : MedicationReference()
}

/**
 * FHIR Dosage Instructions
 */
data class Dosage(
    val sequence: Int? = null,
    val text: String? = null,
    val additionalInstruction: List<CodeableConcept> = emptyList(),
    val patientInstruction: String? = null,
    val timing: Timing? = null,
    val asNeeded: Boolean = false,
    val asNeededFor: CodeableConcept? = null,
    val site: CodeableConcept? = null,
    val route: CodeableConcept? = null,
    val method: CodeableConcept? = null,
    val doseAndRate: List<DoseAndRate> = emptyList(),
    val maxDosePerPeriod: Ratio? = null,
    val maxDosePerAdministration: SimpleQuantity? = null,
    val maxDosePerLifetime: SimpleQuantity? = null
)

data class DoseAndRate(
    val type: CodeableConcept? = null,
    val doseQuantity: SimpleQuantity? = null,
    val doseRange: DoseRange? = null,
    val rateRatio: Ratio? = null,
    val rateQuantity: SimpleQuantity? = null,
    val rateRange: DoseRange? = null
)

data class DoseRange(
    val low: SimpleQuantity? = null,
    val high: SimpleQuantity? = null
)

data class SimpleQuantity(
    val value: Double,
    val unit: String,
    val system: String = "http://unitsofmeasure.org",
    val code: String? = null
)

data class Ratio(
    val numerator: SimpleQuantity? = null,
    val denominator: SimpleQuantity? = null
)

data class Timing(
    val event: List<LocalDateTime> = emptyList(),
    val repeat: TimingRepeat? = null,
    val code: CodeableConcept? = null
)

data class TimingRepeat(
    val boundsDuration: Duration? = null,
    val boundsPeriod: Period? = null,
    val count: Int? = null,
    val countMax: Int? = null,
    val duration: Double? = null,
    val durationMax: Double? = null,
    val durationUnit: UnitsOfTime? = null,
    val frequency: Int? = null,
    val frequencyMax: Int? = null,
    val period: Double? = null,
    val periodMax: Double? = null,
    val periodUnit: UnitsOfTime? = null,
    val dayOfWeek: List<DayOfWeek> = emptyList(),
    val timeOfDay: List<String> = emptyList(),
    val when_: List<EventTiming> = emptyList(),
    val offset: Int? = null
)

data class Duration(
    val value: Double,
    val unit: UnitsOfTime
)

enum class UnitsOfTime {
    Second, Minute, Hour, Day, Week, Month, Year
}

enum class DayOfWeek {
    Mon, Tue, Wed, Thu, Fri, Sat, Sun
}

enum class EventTiming {
    MORN, MORN_early, MORN_late,
    NOON,
    AFT, AFT_early, AFT_late,
    EVE, EVE_early, EVE_late,
    NIGHT,
    PHS,  // after sleep
    HS,   // before sleep
    WAKE,
    C, CM, CD, CV,  // meal-related
    AC, ACM, ACD, ACV,  // before meals
    PC, PCM, PCD, PCV   // after meals
}

data class DispenseRequest(
    val initialFill: InitialFill? = null,
    val dispenseInterval: Duration? = null,
    val validityPeriod: Period? = null,
    val numberOfRepeatsAllowed: Int? = null,
    val quantity: SimpleQuantity? = null,
    val expectedSupplyDuration: Duration? = null,
    val performer: Reference? = null
)

data class InitialFill(
    val quantity: SimpleQuantity? = null,
    val duration: Duration? = null
)

data class MedicationSubstitution(
    val allowed: Boolean = true,
    val allowedCodeableConcept: CodeableConcept? = null,
    val reason: CodeableConcept? = null
)
