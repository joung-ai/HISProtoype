package com.neurohis.philhealth.ref

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

/**
 * ICD-10 Australian Modification (AM) Diagnosis Codes.
 * Used for PhilHealth claims and clinical documentation.
 */
@Entity(
    tableName = "icd10_codes",
    indices = [Index(value = ["description"])]
)
data class Icd10Code(
    @PrimaryKey
    val code: String,        // e.g., "A00"
    val description: String, // e.g., "Cholera"
    val caseRateCode: String? = null // e.g., "A00" (some map to group codes)
)
