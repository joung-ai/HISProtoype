package com.neurohis.data.fhir

import java.time.LocalDateTime

/**
 * FHIR R4 Observation Resource
 * 
 * https://hl7.org/fhir/R4/observation.html
 * Measurements and simple assertions (vitals, lab results).
 */
data class Observation(
    val id: String,
    val identifier: List<Identifier> = emptyList(),
    val status: ObservationStatus,
    val category: List<CodeableConcept> = emptyList(),
    val code: CodeableConcept,
    val subject: Reference? = null,
    val encounter: Reference? = null,
    val effectiveDateTime: LocalDateTime? = null,
    val effectivePeriod: Period? = null,
    val issued: LocalDateTime? = null,
    val performer: List<Reference> = emptyList(),
    val value: ObservationValue? = null,
    val dataAbsentReason: CodeableConcept? = null,
    val interpretation: List<CodeableConcept> = emptyList(),
    val note: List<Annotation> = emptyList(),
    val bodySite: CodeableConcept? = null,
    val method: CodeableConcept? = null,
    val referenceRange: List<ObservationReferenceRange> = emptyList(),
    val component: List<ObservationComponent> = emptyList(),
    
    // Sync metadata
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val syncStatus: SyncStatus = SyncStatus.Pending
)

enum class ObservationStatus {
    Registered,
    Preliminary,
    Final,
    Amended,
    Corrected,
    Cancelled,
    EnteredInError,
    Unknown
}

/**
 * Observation Value - supports multiple types
 */
sealed class ObservationValue {
    data class Quantity(
        val value: Double,
        val unit: String,
        val system: String? = "http://unitsofmeasure.org",
        val code: String? = null,
        val comparator: QuantityComparator? = null
    ) : ObservationValue()
    
    data class Text(val value: String) : ObservationValue()
    data class Boolean(val value: kotlin.Boolean) : ObservationValue()
    data class Integer(val value: Int) : ObservationValue()
    data class Range(val low: Quantity?, val high: Quantity?) : ObservationValue()
    data class Ratio(val numerator: Quantity?, val denominator: Quantity?) : ObservationValue()
    data class CodeConcept(val value: CodeableConcept) : ObservationValue()
}

enum class QuantityComparator {
    LessThan,         // <
    LessOrEqual,      // <=
    GreaterOrEqual,   // >=
    GreaterThan       // >
}

data class ObservationReferenceRange(
    val low: ObservationValue.Quantity? = null,
    val high: ObservationValue.Quantity? = null,
    val type: CodeableConcept? = null,
    val appliesTo: List<CodeableConcept> = emptyList(),
    val age: Range? = null,
    val text: String? = null
)

data class Range(
    val low: ObservationValue.Quantity? = null,
    val high: ObservationValue.Quantity? = null
)

data class ObservationComponent(
    val code: CodeableConcept,
    val value: ObservationValue? = null,
    val dataAbsentReason: CodeableConcept? = null,
    val interpretation: List<CodeableConcept> = emptyList(),
    val referenceRange: List<ObservationReferenceRange> = emptyList()
)

/**
 * Common Vital Signs LOINC Codes
 */
object VitalSignsCodes {
    val HeartRate = CodeableConcept(
        coding = listOf(Coding("http://loinc.org", "8867-4", "Heart rate")),
        text = "Heart Rate"
    )
    val BloodPressureSystolic = CodeableConcept(
        coding = listOf(Coding("http://loinc.org", "8480-6", "Systolic blood pressure")),
        text = "Systolic BP"
    )
    val BloodPressureDiastolic = CodeableConcept(
        coding = listOf(Coding("http://loinc.org", "8462-4", "Diastolic blood pressure")),
        text = "Diastolic BP"
    )
    val Temperature = CodeableConcept(
        coding = listOf(Coding("http://loinc.org", "8310-5", "Body temperature")),
        text = "Temperature"
    )
    val OxygenSaturation = CodeableConcept(
        coding = listOf(Coding("http://loinc.org", "2708-6", "Oxygen saturation")),
        text = "SpO2"
    )
    val RespiratoryRate = CodeableConcept(
        coding = listOf(Coding("http://loinc.org", "9279-1", "Respiratory rate")),
        text = "Respiratory Rate"
    )
}
