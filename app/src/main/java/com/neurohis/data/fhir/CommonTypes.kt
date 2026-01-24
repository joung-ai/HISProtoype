package com.neurohis.data.fhir

import java.time.LocalDateTime

/**
 * FHIR R4 Common Data Types
 * 
 * Shared data types used across all FHIR resources.
 */

/**
 * Reference to another resource
 */
data class Reference(
    val reference: String? = null,       // Relative, absolute, or contained reference
    val type: String? = null,            // Resource type
    val identifier: Identifier? = null,  // Logical reference
    val display: String? = null          // Text alternative for display
)

/**
 * CodeableConcept - represents a value defined by a terminology system
 */
data class CodeableConcept(
    val coding: List<Coding> = emptyList(),
    val text: String? = null
)

/**
 * Coding - represents a code from a terminology system
 */
data class Coding(
    val system: String? = null,
    val version: String? = null,
    val code: String? = null,
    val display: String? = null,
    val userSelected: Boolean? = null
)

/**
 * Period - a time period defined by a start and end date/time
 */
data class Period(
    val start: LocalDateTime? = null,
    val end: LocalDateTime? = null
)

/**
 * Annotation - a text note with author and time
 */
data class Annotation(
    val authorReference: Reference? = null,
    val authorString: String? = null,
    val time: LocalDateTime? = null,
    val text: String
)

/**
 * Attachment - data that is attached to a resource
 */
data class Attachment(
    val contentType: String? = null,
    val language: String? = null,
    val data: ByteArray? = null,
    val url: String? = null,
    val size: Int? = null,
    val hash: ByteArray? = null,
    val title: String? = null,
    val creation: LocalDateTime? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Attachment
        return contentType == other.contentType &&
                url == other.url &&
                title == other.title
    }

    override fun hashCode(): Int {
        var result = contentType?.hashCode() ?: 0
        result = 31 * result + (url?.hashCode() ?: 0)
        result = 31 * result + (title?.hashCode() ?: 0)
        return result
    }
}

/**
 * ContactDetail - contact information
 */
data class ContactDetail(
    val name: String? = null,
    val telecom: List<ContactPoint> = emptyList()
)

/**
 * Extension - additional data element
 */
data class Extension(
    val url: String,
    val value: Any? = null
)

/**
 * Meta - metadata about a resource
 */
data class Meta(
    val versionId: String? = null,
    val lastUpdated: LocalDateTime? = null,
    val source: String? = null,
    val profile: List<String> = emptyList(),
    val security: List<Coding> = emptyList(),
    val tag: List<Coding> = emptyList()
)

/**
 * Narrative - human-readable summary
 */
data class Narrative(
    val status: NarrativeStatus,
    val div: String  // XHTML content
)

enum class NarrativeStatus {
    Generated, Extensions, Additional, Empty
}
