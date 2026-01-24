package com.neurohis.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Room Entity for User (Healthcare Provider)
 */
@Entity(
    tableName = "users",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["employeeId"], unique = true),
        Index(value = ["role"])
    ]
)
data class UserEntity(
    @PrimaryKey
    val id: String,
    
    // Credentials
    val username: String,
    val passwordHash: String,  // Bcrypt hash
    val employeeId: String,
    
    // Profile
    val givenName: String,
    val familyName: String,
    val title: String?,  // Dr., RN, etc.
    val specialty: String?,
    val department: String?,
    val photoUri: String?,
    
    // Contact
    val email: String?,
    val phone: String?,
    
    // Role & Permissions
    val role: String,  // ATTENDING, RESIDENT, INTERN, NURSE, ADMIN, etc.
    val permissionsJson: String = "[]",  // Array of permission codes
    
    // Biometric
    val biometricEnabled: Boolean = false,
    val biometricPublicKey: String? = null,
    
    // Digital Signature
    val signatureData: String?,  // Base64 encoded signature image
    val digitalCertificate: String?,
    
    // Status
    val isActive: Boolean = true,
    val lastLoginAt: LocalDateTime? = null,
    val passwordChangedAt: LocalDateTime? = null,
    val failedLoginAttempts: Int = 0,
    val lockedUntil: LocalDateTime? = null,
    
    // Sync
    val syncStatus: String = "PENDING",
    val lastModified: LocalDateTime = LocalDateTime.now()
)
