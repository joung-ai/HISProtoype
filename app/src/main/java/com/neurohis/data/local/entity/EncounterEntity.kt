package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Room Entity for Encounter
 * 
 * Represents a clinical encounter (OPD/IPD visit).
 */
@Entity(
    tableName = "encounters",
    foreignKeys = [
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["patientId"]),
        Index(value = ["status"]),
        Index(value = ["encounterClass"]),
        Index(value = ["syncStatus"]),
        Index(value = ["startDateTime"])
    ]
)
data class EncounterEntity(
    @PrimaryKey
    val id: String,
    
    // Patient reference
    val patientId: String,
    
    // Encounter details
    val status: String,  // PLANNED, ARRIVED, TRIAGED, IN_PROGRESS, FINISHED, CANCELLED
    val encounterClass: String,  // AMB (outpatient), EMER (emergency), IMP (inpatient)
    val encounterType: String?,  // Consultation, Follow-up, etc.
    
    // Chief complaint & triage
    val chiefComplaint: String?,
    val triageLevel: Int?,  // 1-5 (ESI)
    val triageNotes: String?,
    
    // Location
    val locationId: String?,
    val roomNumber: String? = null,
    val bedNumber: String?,
    val departmentCode: String?,
    
    // Timing
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime?,

    // Discharge
    val dischargeDisposition: String? = null,  // DISCHARGED_HOME, TRANSFERRED, DECEASED, etc.
    
    // Providers (JSON array of provider IDs)
    val providersJson: String = "[]",
    
    // Diagnosis codes (JSON array)
    val diagnosisCodesJson: String = "[]",
    
    // Notes (JSON containing structured sections)
    val clinicalNotesJson: String = "{}",
    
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
    val transmittedBy: String? = null,
    val isEditable: Boolean = true
)
