package com.neurohis.philhealth.cf4

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * PendingClaim: Room entity for offline claim queue.
 * Stores generated XML until synced with PhilHealth eClaims.
 */
@Entity(
    tableName = "pending_claims",
    indices = [androidx.room.Index(value = ["status"])]
)
data class PendingClaim(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    val patientId: String,
    val encounterId: String,
    val philHealthPin: String,
    
    // Generated XML content
    val xmlContent: String,
    
    // Claim metadata
    val claimType: ClaimType,
    val totalAmount: Double,
    
    // Sync status
    val status: ClaimStatus,
    val createdAt: LocalDateTime,
    val syncedAt: LocalDateTime?,
    val trackingNumber: String?,
    val errorMessage: String?,
    
    // Validation
    val revenueAlerts: Int,      // Count of revenue alerts
    val isValidated: Boolean
)

enum class ClaimType {
    INPATIENT,
    OUTPATIENT,
    EMERGENCY,
    KONSULTA
}

enum class ClaimStatus {
    DRAFT,
    PENDING_VALIDATION,
    VALIDATED,
    PENDING_SYNC,
    SYNCING,
    SYNCED,
    FAILED,
    REJECTED
}
