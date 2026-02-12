package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Room Entity for Observation (Vitals, Lab Results)
 */
@Entity(
    tableName = "observations",
    foreignKeys = [
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EncounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["encounterId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["patientId"]),
        Index(value = ["encounterId"]),
        Index(value = ["code"]),
        Index(value = ["category"]),
        Index(value = ["effectiveDateTime"]),
        Index(value = ["syncStatus"])
    ]
)
data class ObservationEntity(
    @PrimaryKey
    val id: String,
    
    // References
    val patientId: String,
    val encounterId: String?,
    
    // Observation type
    val status: String,  // REGISTERED, PRELIMINARY, FINAL, AMENDED
    val category: String,  // VITAL_SIGNS, LABORATORY, IMAGING, etc.
    val code: String,  // LOINC code
    val codeSystem: String? = "LOINC",  // Code system (LOINC, SNOMED, etc.)
    val codeDisplay: String,
    
    // Value (depending on type)
    val valueType: String,  // QUANTITY, TEXT, BOOLEAN, INTEGER
    val valueNumber: Double?,
    val valueString: String?,
    val valueBoolean: Boolean?,
    val valueUnit: String?,
    
    // Reference ranges
    val referenceRangeLow: Double?,
    val referenceRangeHigh: Double?,
    
    // Interpretation
    val interpretation: String?,  // NORMAL, HIGH, LOW, CRITICAL
    
    // Timing
    val effectiveDateTime: LocalDateTime,
    val issuedDateTime: LocalDateTime?,
    
    // Performer
    val performerId: String?,
    val performerName: String?,

    // Device that captured the observation
    val deviceId: String? = null,
    
    // Notes
    val note: String?,
    
    // Sync metadata
    val syncStatus: String = "PENDING",
    val localVersion: Long = 1,
    val serverVersion: Long = 0,
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val lastSyncedAt: LocalDateTime? = null,
    val isDeleted: Boolean = false,

    // Transmission lock (Store-and-Forward)
    val transmissionStatus: String = "LOCAL",  // LOCAL, PENDING_TRANSMISSION, TRANSMITTED, LOCKED
    val transmittedAt: LocalDateTime? = null,
    val isEditable: Boolean = true
)
