package com.neurohis.security

import javax.inject.Inject
import javax.inject.Singleton

/**
 * PII Masking Service
 * 
 * Masks Personally Identifiable Information for non-clinical roles.
 * Ensures HIPAA compliance by showing only necessary data.
 */
@Singleton
class PiiMaskingService @Inject constructor(
    private val sessionManager: SessionManager
) {
    
    /**
     * Mask a patient name based on user permissions
     */
    suspend fun maskPatientName(fullName: String): String {
        return if (sessionManager.hasPermission(Permission.PATIENT_VIEW)) {
            fullName
        } else {
            maskName(fullName)
        }
    }
    
    /**
     * Mask MRN (Medical Record Number)
     */
    suspend fun maskMrn(mrn: String): String {
        return if (sessionManager.hasPermission(Permission.PATIENT_VIEW)) {
            mrn
        } else {
            maskIdentifier(mrn)
        }
    }
    
    /**
     * Mask phone number
     */
    fun maskPhone(phone: String?): String {
        if (phone == null) return ""
        if (phone.length < 4) return "****"
        return "*".repeat(phone.length - 4) + phone.takeLast(4)
    }
    
    /**
     * Mask email address
     */
    fun maskEmail(email: String?): String {
        if (email == null) return ""
        val parts = email.split("@")
        if (parts.size != 2) return "****@****.***"
        
        val localPart = parts[0]
        val domain = parts[1]
        
        val maskedLocal = if (localPart.length > 2) {
            localPart.first() + "*".repeat(localPart.length - 2) + localPart.last()
        } else {
            "*".repeat(localPart.length)
        }
        
        return "$maskedLocal@$domain"
    }
    
    /**
     * Mask date of birth
     */
    suspend fun maskDateOfBirth(dob: String): String {
        return if (sessionManager.hasPermission(Permission.PATIENT_VIEW)) {
            dob
        } else {
            // Show only birth year
            if (dob.length >= 4) {
                "****-**-** (${dob.take(4)})"
            } else {
                "****-**-**"
            }
        }
    }
    
    /**
     * Mask address
     */
    fun maskAddress(address: String?): String {
        if (address == null) return ""
        // Show only city/state, mask street address
        val parts = address.split(",").map { it.trim() }
        return when {
            parts.size >= 3 -> "*** ${parts.takeLast(2).joinToString(", ")}"
            parts.size == 2 -> "*** ${parts.last()}"
            else -> "*".repeat(address.length.coerceAtMost(20))
        }
    }
    
    /**
     * Mask SSN/national ID
     */
    fun maskSsn(ssn: String?): String {
        if (ssn == null) return ""
        if (ssn.length < 4) return "***-**-****"
        return "***-**-${ssn.takeLast(4)}"
    }
    
    /**
     * Mask insurance ID
     */
    fun maskInsuranceId(id: String?): String {
        if (id == null) return ""
        if (id.length <= 4) return "*".repeat(id.length)
        return "*".repeat(id.length - 4) + id.takeLast(4)
    }
    
    private fun maskName(name: String): String {
        val parts = name.split(" ")
        return parts.mapIndexed { index, part ->
            when {
                index == 0 -> part.first() + "."  // First initial
                index == parts.lastIndex -> part  // Keep last name
                else -> ""
            }
        }.filter { it.isNotEmpty() }.joinToString(" ")
    }
    
    private fun maskIdentifier(id: String): String {
        if (id.length <= 4) return "*".repeat(id.length)
        return "*".repeat(id.length - 4) + id.takeLast(4)
    }
    
    /**
     * Check if content should be redacted entirely
     */
    suspend fun shouldRedactClinicalNotes(): Boolean {
        return !sessionManager.hasPermission(Permission.NOTE_VIEW)
    }
    
    /**
     * Check if financial info should be hidden
     */
    suspend fun shouldHideFinancialInfo(): Boolean {
        return !sessionManager.hasPermission(Permission.BILLING_VIEW)
    }
}
