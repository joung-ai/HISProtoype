package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Room Entity for Service Request / Order
 * 
 * CPOE (Computerized Physician Order Entry) orders for labs, imaging, procedures.
 */
@Entity(
    tableName = "service_requests",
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
        Index(value = ["category"]),
        Index(value = ["priority"]),
        Index(value = ["authoredOn"]),
        Index(value = ["syncStatus"])
    ]
)
data class ServiceRequestEntity(
    @PrimaryKey
    val id: String,
    
    // References
    val patientId: String,
    val encounterId: String?,
    
    // Order details
    val status: String,  // DRAFT, ACTIVE, ON_HOLD, COMPLETED, CANCELLED
    val intent: String,  // ORDER, PROPOSAL, PLAN
    val priority: String,  // ROUTINE, URGENT, ASAP, STAT
    
    // What is being ordered
    val category: String,  // LABORATORY, IMAGING, PROCEDURE, CONSULTATION
    val code: String,      // CPT code
    val codeDisplay: String,
    val orderText: String?,  // Free text order description
    
    // Reason
    val reasonCode: String?,
    val reasonDisplay: String?,
    val clinicalNotes: String?,
    
    // Timing
    val authoredOn: LocalDateTime,
    val scheduledFor: LocalDateTime?,
    val performedAt: LocalDateTime?,
    
    // Requester
    val requesterId: String?,
    val requesterName: String?,
    
    // Performer (who will fulfill)
    val performerDepartment: String?,
    val performerName: String?,
    
    // Results reference
    val resultId: String?,
    val hasResults: Boolean = false,
    
    // AI suggestion metadata
    val wasAiSuggested: Boolean = false,
    val aiConfidence: Float? = null,
    
    // Sync metadata
    val syncStatus: String = "PENDING",
    val localVersion: Long = 1,
    val serverVersion: Long = 0,
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val lastSyncedAt: LocalDateTime? = null,
    val isDeleted: Boolean = false
)
