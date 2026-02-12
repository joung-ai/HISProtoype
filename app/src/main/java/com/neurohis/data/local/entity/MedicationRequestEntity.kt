package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Room Entity for MedicationRequest (Prescriptions)
 */
@Entity(
    tableName = "medication_requests",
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
        Index(value = ["status"]),
        Index(value = ["medicationCode"]),
        Index(value = ["authoredOn"]),
        Index(value = ["syncStatus"])
    ]
)
data class MedicationRequestEntity(
    @PrimaryKey
    val id: String,
    
    // References
    val patientId: String,
    val encounterId: String?,
    
    // Status
    val status: String,  // ACTIVE, ON_HOLD, CANCELLED, COMPLETED, STOPPED, DRAFT
    val isSigned: Boolean = false,
    val signedAt: LocalDateTime? = null,
    val signedBy: String? = null,
    val signatureData: String? = null,

    // Cancellation tracking
    val cancellationReason: String? = null,
    val cancelledBy: String? = null,
    val cancelledAt: LocalDateTime? = null,

    val intent: String,  // PROPOSAL, PLAN, ORDER
    val priority: String?,  // ROUTINE, URGENT, ASAP, STAT
    
    // Medication
    val medicationCode: String,
    val medicationDisplay: String,
    val medicationSystem: String?,  // RxNorm, NDC, etc.
    val genericName: String? = null,
    val brandName: String? = null,

    // PNDF (Philippine National Drug Formulary) integration
    val isPNDF: Boolean = false,
    val pndfCode: String? = null,
    
    // Dosage (simplified)
    val dosageText: String?,
    val doseValue: Double?,
    val doseUnit: String?,
    val route: String?,  // ORAL, IV, IM, TOPICAL, etc.
    val frequency: String?,  // QD, BID, TID, QID, PRN
    val durationValue: Int?,
    val durationUnit: String?,  // DAY, WEEK, MONTH
    
    // Additional instructions
    val patientInstructions: String?,
    val instructions: String? = null,  // General medication instructions
    val asNeeded: Boolean = false,
    val asNeededReason: String?,
    
    // Quantity & Refills
    val dispenseQuantity: Double?,
    val dispenseUnit: String?,
    val numberOfRefills: Int?,
    
    // Prescriber
    val requesterId: String?,
    val requesterName: String?,
    
    // Timing
    val authoredOn: LocalDateTime,
    val validityStart: LocalDateTime?,
    val validityEnd: LocalDateTime?,
    
    // Reason
    val reasonCode: String?,
    val reasonDisplay: String?,
    
    // Drug interaction flags (from AI check)
    val hasInteractions: Boolean = false,
    val interactionsJson: String = "[]",
    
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
