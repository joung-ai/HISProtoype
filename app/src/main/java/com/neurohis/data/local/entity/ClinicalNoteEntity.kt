package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Room Entity for Clinical Notes (Canvas/Documentation)
 * 
 * Stores both ink strokes and recognized text separately for medico-legal auditing.
 */
@Entity(
    tableName = "clinical_notes",
    indices = [
        Index(value = ["encounterId"]),
        Index(value = ["patientId"]),
        Index(value = ["authorId"]),
        Index(value = ["status"]),
        Index(value = ["syncStatus"])
    ]
)
data class ClinicalNoteEntity(
    @PrimaryKey
    val id: String,
    
    // References
    val patientId: String,
    val encounterId: String,
    
    // Note type
    val noteType: String,  // HPI, ROS, PHYSICAL_EXAM, ASSESSMENT_PLAN, PROGRESS_NOTE
    val title: String?,
    
    // Content - Dual Layer Storage
    // Layer 1: Original ink strokes (vector format for replay)
    val inkDataJson: String = "[]",  // Array of {points[], color, strokeWidth, timestamp}
    
    // Layer 2: Recognized/typed text
    val textContent: String = "",
    
    // Structured data (parsed from text/AI)
    val structuredDataJson: String = "{}",  // Section-specific structured data
    
    // Status
    val status: String = "DRAFT",  // DRAFT, PENDING_SIGNATURE, SIGNED, AMENDED, ADDENDUM
    val isSigned: Boolean = false,
    val signedAt: LocalDateTime? = null,
    val signedBy: String? = null,
    val signatureData: String? = null,  // Digital signature
    
    // Author
    val authorId: String,
    val authorName: String,
    val authorRole: String?,
    
    // Timing
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    
    // AI assistance metadata
    val aiSuggestionsJson: String = "[]",  // Suggestions that were shown
    val aiAcceptedJson: String = "[]",  // Suggestions that were accepted
    
    // Sync metadata
    val syncStatus: String = "PENDING",
    val localVersion: Long = 1,
    val serverVersion: Long = 0,
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val lastSyncedAt: LocalDateTime? = null,
    val isDeleted: Boolean = false
)
