package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Room Entity for Audit Trail
 * 
 * Logs every action for compliance and medico-legal purposes.
 * This table is append-only - no updates or deletes allowed.
 */
@Entity(
    tableName = "audit_logs",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["entityType", "entityId"]),
        Index(value = ["action"]),
        Index(value = ["timestamp"]),
        Index(value = ["syncStatus"])
    ]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // Who
    val userId: String,
    val userName: String,
    val userRole: String,
    
    // What
    val action: String,  // CREATE, READ, UPDATE, DELETE, SIGN, PRINT, EXPORT, LOGIN, LOGOUT
    val entityType: String,  // PATIENT, ENCOUNTER, OBSERVATION, MEDICATION, NOTE, etc.
    val entityId: String?,
    
    // Details
    val description: String,
    val previousValue: String? = null,  // JSON of previous state (for updates)
    val newValue: String? = null,  // JSON of new state (for updates)
    
    // Context
    val ipAddress: String?,
    val deviceId: String?,
    val deviceInfo: String?,
    val sessionId: String?,
    
    // Location (if relevant)
    val locationId: String?,
    val departmentCode: String?,
    
    // Timing
    val timestamp: LocalDateTime = LocalDateTime.now(),
    
    // Sync metadata
    val syncStatus: String = "PENDING",
    val syncedAt: LocalDateTime? = null
)
