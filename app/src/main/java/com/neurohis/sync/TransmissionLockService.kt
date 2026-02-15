package com.neurohis.sync

import com.neurohis.data.local.dao.ClinicalNoteDao
import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.MedicationRequestDao
import com.neurohis.data.local.dao.ObservationDao
import com.neurohis.data.local.dao.AuditLogDao
import com.neurohis.data.local.entity.AuditLogEntity
import com.neurohis.security.SessionManager
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Transmission Lock Service
 *
 * Manages the transmission status and editability of clinical records
 * after they've been synced to the HIS Admin Panel.
 *
 * Key Features:
 * - Lock records after successful transmission to prevent edits
 * - Admin unlock capability with audit trail
 * - Query record editability status
 *
 * Transmission Flow:
 * 1. Record created locally → status = LOCAL
 * 2. Record queued for sync → status = PENDING_TRANSMISSION
 * 3. Record sent to server → status = TRANSMITTED
 * 4. Admin Panel confirms → status = LOCKED (cannot be edited)
 *
 * This ensures data integrity between tablet and server while allowing
 * administrative overrides when clinically necessary.
 */
@Singleton
class TransmissionLockService @Inject constructor(
    private val encounterDao: EncounterDao,
    private val clinicalNoteDao: ClinicalNoteDao,
    private val observationDao: ObservationDao,
    private val medicationRequestDao: MedicationRequestDao,
    private val auditLogDao: AuditLogDao,
    private val sessionManager: SessionManager
) {

    // ========== TRANSMISSION STATUS MANAGEMENT ==========

    /**
     * Mark an encounter and all related records as transmitted
     * Called after successful sync to server
     *
     * @param encounterId The encounter to mark as transmitted
     * @param transmittedBy User who initiated the transmission
     */
    suspend fun markAsTransmitted(encounterId: String, transmittedBy: String) {
        val now = LocalDateTime.now()

        // Lock the encounter
        encounterDao.updateTransmissionStatus(
            id = encounterId,
            status = TransmissionStatus.TRANSMITTED.name,
            transmittedAt = now,
            transmittedBy = transmittedBy,
            isEditable = false
        )

        // Lock all related clinical notes
        clinicalNoteDao.lockByEncounter(encounterId, now)

        // Lock all related observations (vitals)
        observationDao.lockByEncounter(encounterId, now)

        // Lock all related medication requests
        medicationRequestDao.lockByEncounter(encounterId, now)

        // Create audit log entry
        createAuditLog(
            action = AuditAction.TRANSMIT,
            entityType = "ENCOUNTER",
            entityId = encounterId,
            userId = transmittedBy,
            details = "Encounter and related records transmitted to server"
        )
    }

    /**
     * Mark a single record as transmitted (for non-encounter entities)
     */
    suspend fun markRecordAsTransmitted(
        entityType: String,
        entityId: String,
        transmittedBy: String
    ) {
        val now = LocalDateTime.now()

        when (entityType) {
            "CLINICAL_NOTE" -> clinicalNoteDao.updateTransmissionStatus(
                id = entityId,
                status = TransmissionStatus.TRANSMITTED.name,
                transmittedAt = now,
                isEditable = false
            )
            "OBSERVATION" -> observationDao.updateTransmissionStatus(
                id = entityId,
                status = TransmissionStatus.TRANSMITTED.name,
                transmittedAt = now,
                isEditable = false
            )
            "MEDICATION" -> medicationRequestDao.updateTransmissionStatus(
                id = entityId,
                status = TransmissionStatus.TRANSMITTED.name,
                transmittedAt = now,
                isEditable = false
            )
        }

        createAuditLog(
            action = AuditAction.TRANSMIT,
            entityType = entityType,
            entityId = entityId,
            userId = transmittedBy,
            details = "$entityType transmitted to server"
        )
    }

    // ========== EDITABILITY CHECKS ==========

    /**
     * Check if an encounter is editable
     *
     * @param encounterId The encounter to check
     * @return true if editable, false if locked
     */
    suspend fun isEncounterEditable(encounterId: String): Boolean {
        val encounter = encounterDao.getEncounterById(encounterId)
        return encounter?.let { isEditable(it.transmissionStatus, it.isEditable) } ?: true
    }

    /**
     * Check if a clinical note is editable
     */
    suspend fun isNoteEditable(noteId: String): Boolean {
        val note = clinicalNoteDao.getNoteById(noteId)
        return note?.let { isEditable(it.transmissionStatus, it.isEditable) } ?: true
    }

    /**
     * Check if an observation is editable
     */
    suspend fun isObservationEditable(observationId: String): Boolean {
        val observation = observationDao.getObservationById(observationId)
        return observation?.let { isEditable(it.transmissionStatus, it.isEditable) } ?: true
    }

    /**
     * Check if a medication request is editable
     */
    suspend fun isMedicationEditable(medicationId: String): Boolean {
        val medication = medicationRequestDao.getMedicationById(medicationId)
        return medication?.let { isEditable(it.transmissionStatus, it.isEditable) } ?: true
    }

    /**
     * Internal editability check
     */
    private fun isEditable(transmissionStatus: String?, isEditableFlag: Boolean?): Boolean {
        // If explicitly marked as not editable, respect that
        if (isEditableFlag == false) return false

        // Check transmission status
        return when (transmissionStatus) {
            TransmissionStatus.TRANSMITTED.name,
            TransmissionStatus.LOCKED.name -> false
            else -> true
        }
    }

    // ========== ADMIN UNLOCK ==========

    /**
     * Admin unlock for a transmitted encounter
     * Requires ADMIN role and creates audit trail
     *
     * @param encounterId The encounter to unlock
     * @param unlockedBy Admin user performing unlock
     * @param reason Clinical reason for unlocking
     * @return true if successful, false if permission denied
     */
    suspend fun adminUnlock(
        encounterId: String,
        unlockedBy: String,
        reason: String
    ): Boolean {
        // Verify admin permission
        if (!sessionManager.hasPermission(com.neurohis.security.Permission.SYSTEM_CONFIG)) {
            return false
        }

        val now = LocalDateTime.now()

        // Unlock encounter
        encounterDao.updateTransmissionStatus(
            id = encounterId,
            status = TransmissionStatus.UNLOCKED.name,
            transmittedAt = null,
            transmittedBy = null,
            isEditable = true
        )

        // Unlock related records
        clinicalNoteDao.unlockByEncounter(encounterId, now)
        observationDao.unlockByEncounter(encounterId, now)
        medicationRequestDao.unlockByEncounter(encounterId, now)

        // Create audit log with reason
        createAuditLog(
            action = AuditAction.ADMIN_UNLOCK,
            entityType = "ENCOUNTER",
            entityId = encounterId,
            userId = unlockedBy,
            details = "Admin unlock - Reason: $reason"
        )

        return true
    }

    // ========== QUEUE MANAGEMENT ==========

    /**
     * Queue an encounter for transmission
     */
    suspend fun queueForTransmission(encounterId: String) {
        encounterDao.updateTransmissionStatus(
            id = encounterId,
            status = TransmissionStatus.PENDING_TRANSMISSION.name,
            transmittedAt = null,
            transmittedBy = null,
            isEditable = true // Still editable until confirmed
        )
    }

    /**
     * Get all encounters pending transmission
     */
    suspend fun getPendingTransmissions(): List<String> {
        return encounterDao.getEncountersByTransmissionStatus(
            TransmissionStatus.PENDING_TRANSMISSION.name
        ).map { it.id }
    }

    /**
     * Get transmission status for an encounter
     */
    suspend fun getTransmissionStatus(encounterId: String): TransmissionStatus {
        val encounter = encounterDao.getEncounterById(encounterId)
        return encounter?.transmissionStatus?.let {
            TransmissionStatus.fromString(it)
        } ?: TransmissionStatus.LOCAL
    }

    // ========== AUDIT LOGGING ==========

    private suspend fun createAuditLog(
        action: AuditAction,
        entityType: String,
        entityId: String,
        userId: String,
        details: String
    ) {
        val auditLog = AuditLogEntity(
            id = 0, // Auto-generated
            userId = userId,
            userName = sessionManager.getCurrentUserName() ?: userId,
            userRole = sessionManager.getCurrentRole()?.name ?: "UNKNOWN",
            action = action.name,
            entityType = entityType,
            entityId = entityId,
            description = details,
            previousValue = null,
            newValue = details,
            ipAddress = null,
            deviceId = sessionManager.getDeviceId(),
            deviceInfo = "Android Tablet",
            sessionId = sessionManager.getSessionId(),
            locationId = null,
            departmentCode = null,
            timestamp = LocalDateTime.now(),
            syncStatus = "PENDING",
            syncedAt = null
        )
        auditLogDao.insert(auditLog)
    }
}

// ========== ENUMS ==========

/**
 * Transmission status for records
 */
enum class TransmissionStatus {
    LOCAL,                  // Created locally, not yet synced
    PENDING_TRANSMISSION,   // Queued for transmission
    TRANSMITTED,            // Successfully sent to server
    LOCKED,                 // Locked by admin - cannot be edited
    UNLOCKED;               // Admin unlocked for editing

    companion object {
        fun fromString(value: String): TransmissionStatus {
            return entries.find { it.name == value } ?: LOCAL
        }
    }
}

/**
 * Audit actions for transmission tracking
 */
enum class AuditAction {
    TRANSMIT,       // Record transmitted to server
    ADMIN_UNLOCK,   // Admin unlocked a locked record
    ADMIN_LOCK,     // Admin manually locked a record
    SYNC_FAILED,    // Transmission failed
    SYNC_RETRY      // Transmission retried
}
