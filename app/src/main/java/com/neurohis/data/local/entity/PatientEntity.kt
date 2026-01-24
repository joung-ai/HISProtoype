package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Room Entity for Patient
 * 
 * Simplified FHIR-compliant schema optimized for local storage.
 * Complex nested structures are serialized as JSON.
 */
@Entity(
    tableName = "patients",
    indices = [
        Index(value = ["mrn"], unique = true),
        Index(value = ["syncStatus"]),
        Index(value = ["lastModified"])
    ]
)
data class PatientEntity(
    @PrimaryKey
    val id: String,
    
    // Primary identifier (Medical Record Number)
    val mrn: String,
    
    // Demographics
    val givenName: String,
    val familyName: String,
    val gender: String?,
    val birthDate: LocalDate?,
    
    // Contact
    val phone: String?,
    val email: String?,
    val addressLine: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    
    // Clinical
    val allergiesJson: String = "[]",  // JSON array of allergy strings
    val bloodType: String?,
    
    // Emergency Contact
    val emergencyContactName: String?,
    val emergencyContactPhone: String?,
    val emergencyContactRelation: String?,
    
    // Photo (stored as URI or base64)
    val photoUri: String?,
    
    // Status
    val isActive: Boolean = true,
    
    // Sync metadata
    val syncStatus: String = "PENDING",  // SYNCED, PENDING, CONFLICT, ERROR
    val localVersion: Long = 1,
    val serverVersion: Long = 0,
    val lastModified: LocalDateTime = LocalDateTime.now(),
    val lastSyncedAt: LocalDateTime? = null,
    val isDeleted: Boolean = false
)
