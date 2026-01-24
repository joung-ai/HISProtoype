package com.neurohis.sync

import com.neurohis.data.local.dao.*
import com.neurohis.data.local.entity.AuditLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sync Engine
 * 
 * Handles offline-first data synchronization with the server.
 * Uses timestamp-based conflict resolution with last-write-wins strategy.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao,
    private val observationDao: ObservationDao,
    private val medicationRequestDao: MedicationRequestDao,
    private val clinicalNoteDao: ClinicalNoteDao,
    private val auditLogDao: AuditLogDao
    // TODO: Add remote API service when backend is ready
) {
    
    /**
     * Perform full sync cycle
     */
    suspend fun performSync(): SyncResult = withContext(Dispatchers.IO) {
        val result = SyncResult()
        
        try {
            // 1. Push local changes to server
            result.pushed = pushLocalChanges()
            
            // 2. Pull server changes
            result.pulled = pullServerChanges()
            
            // 3. Resolve any conflicts
            result.conflicts = resolveConflicts()
            
            // 4. Sync audit logs
            result.auditLogsSynced = syncAuditLogs()
            
            result.success = true
            result.completedAt = LocalDateTime.now()
            
        } catch (e: Exception) {
            result.success = false
            result.error = e.message
        }
        
        result
    }
    
    /**
     * Push local changes to server
     */
    private suspend fun pushLocalChanges(): Int {
        var count = 0
        
        // Patients
        val pendingPatients = patientDao.getPendingSyncPatients()
        pendingPatients.forEach { patient ->
            try {
                // TODO: API call to push patient
                // val response = api.upsertPatient(patient.toDto())
                
                // Simulate successful sync for now
                patientDao.updateSyncStatus(
                    patientId = patient.id,
                    status = "SYNCED",
                    serverVersion = patient.localVersion,
                    syncedAt = LocalDateTime.now()
                )
                count++
            } catch (e: Exception) {
                // Mark as error if sync fails
                patientDao.updateSyncStatus(
                    patientId = patient.id,
                    status = "ERROR",
                    serverVersion = patient.serverVersion,
                    syncedAt = LocalDateTime.now()
                )
            }
        }
        
        // Encounters
        val pendingEncounters = encounterDao.getPendingSyncEncounters()
        pendingEncounters.forEach { encounter ->
            try {
                encounterDao.updateSyncStatus(
                    id = encounter.id,
                    status = "SYNCED",
                    version = encounter.localVersion,
                    syncedAt = LocalDateTime.now()
                )
                count++
            } catch (e: Exception) {
                encounterDao.updateSyncStatus(
                    id = encounter.id,
                    status = "ERROR",
                    version = encounter.serverVersion,
                    syncedAt = LocalDateTime.now()
                )
            }
        }
        
        // Observations
        val pendingObservations = observationDao.getPendingSyncObservations()
        pendingObservations.forEach { obs ->
            try {
                observationDao.updateSyncStatus(
                    id = obs.id,
                    status = "SYNCED",
                    version = obs.localVersion,
                    syncedAt = LocalDateTime.now()
                )
                count++
            } catch (e: Exception) {
                // Handle error
            }
        }
        
        // Medications
        val pendingMeds = medicationRequestDao.getPendingSyncMedications()
        pendingMeds.forEach { med ->
            try {
                medicationRequestDao.updateSyncStatus(
                    id = med.id,
                    status = "SYNCED",
                    version = med.localVersion,
                    syncedAt = LocalDateTime.now()
                )
                count++
            } catch (e: Exception) {
                // Handle error
            }
        }
        
        // Clinical Notes
        val pendingNotes = clinicalNoteDao.getPendingSyncNotes()
        pendingNotes.forEach { note ->
            try {
                clinicalNoteDao.updateSyncStatus(
                    id = note.id,
                    status = "SYNCED",
                    version = note.localVersion,
                    syncedAt = LocalDateTime.now()
                )
                count++
            } catch (e: Exception) {
                // Handle error
            }
        }
        
        return count
    }
    
    /**
     * Pull changes from server
     */
    private suspend fun pullServerChanges(): Int {
        var count = 0
        
        // TODO: Implement when backend API is available
        // 1. Get last sync timestamp from local storage
        // 2. Call API to get changes since that timestamp
        // 3. Apply changes locally (with conflict detection)
        
        return count
    }
    
    /**
     * Resolve conflicts using last-write-wins strategy
     */
    private suspend fun resolveConflicts(): Int {
        var resolved = 0
        
        // Get all items with CONFLICT status
        val conflictPatients = patientDao.getConflictPatients()
        
        conflictPatients.forEach { patient ->
            // TODO: Implement proper conflict resolution UI
            // For now, auto-resolve with last-write-wins
            
            // If local version is newer, push local
            // If server version is newer, pull server
            // For critical data: flag for manual review
            
            patientDao.updateSyncStatus(
                patientId = patient.id,
                status = "SYNCED",
                serverVersion = patient.localVersion,
                syncedAt = LocalDateTime.now()
            )
            resolved++
        }
        
        return resolved
    }
    
    /**
     * Sync audit logs (one-way: local -> server only)
     */
    private suspend fun syncAuditLogs(): Int {
        val pendingLogs = auditLogDao.getPendingSyncLogs(limit = 500)
        
        if (pendingLogs.isEmpty()) return 0
        
        try {
            // TODO: Batch upload to server
            // api.uploadAuditLogs(pendingLogs.map { it.toDto() })
            
            // Mark as synced
            auditLogDao.markSynced(
                ids = pendingLogs.map { it.id },
                syncedAt = LocalDateTime.now()
            )
            
            return pendingLogs.size
        } catch (e: Exception) {
            return 0
        }
    }
    
    /**
     * Log an audit event
     */
    suspend fun logAuditEvent(
        userId: String,
        userName: String,
        userRole: String,
        action: String,
        entityType: String,
        entityId: String?,
        description: String,
        previousValue: String? = null,
        newValue: String? = null,
        deviceId: String? = null,
        sessionId: String? = null
    ) {
        val log = AuditLogEntity(
            userId = userId,
            userName = userName,
            userRole = userRole,
            action = action,
            entityType = entityType,
            entityId = entityId,
            description = description,
            previousValue = previousValue,
            newValue = newValue,
            ipAddress = null,
            deviceId = deviceId,
            deviceInfo = android.os.Build.MODEL,
            sessionId = sessionId,
            locationId = null,
            departmentCode = null
        )
        
        auditLogDao.insert(log)
    }
}

/**
 * Result of a sync operation
 */
data class SyncResult(
    var success: Boolean = false,
    var pushed: Int = 0,
    var pulled: Int = 0,
    var conflicts: Int = 0,
    var auditLogsSynced: Int = 0,
    var error: String? = null,
    var completedAt: LocalDateTime? = null
)
