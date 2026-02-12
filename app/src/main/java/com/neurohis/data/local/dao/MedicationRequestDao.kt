package com.neurohis.data.local.dao

import androidx.room.*
import com.neurohis.data.local.entity.MedicationRequestEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for MedicationRequest operations
 */
@Dao
interface MedicationRequestDao {
    
    @Query("SELECT * FROM medication_requests WHERE patientId = :patientId AND isDeleted = 0 ORDER BY authoredOn DESC")
    fun getMedicationsByPatient(patientId: String): Flow<List<MedicationRequestEntity>>
    
    @Query("SELECT * FROM medication_requests WHERE patientId = :patientId AND status = 'ACTIVE' AND isDeleted = 0 ORDER BY authoredOn DESC")
    fun getActiveMedications(patientId: String): Flow<List<MedicationRequestEntity>>
    
    @Query("SELECT * FROM medication_requests WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY authoredOn DESC")
    fun getMedicationsByEncounter(encounterId: String): Flow<List<MedicationRequestEntity>>

    @Query("SELECT * FROM medication_requests WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY authoredOn DESC")
    suspend fun getMedicationsForEncounterList(encounterId: String): List<MedicationRequestEntity>
    
    @Query("SELECT * FROM medication_requests WHERE patientId = :patientId AND hasInteractions = 1 AND isDeleted = 0")
    fun getMedicationsWithInteractions(patientId: String): Flow<List<MedicationRequestEntity>>
    
    @Query("SELECT * FROM medication_requests WHERE status = 'DRAFT' AND isDeleted = 0")
    fun getDraftMedications(): Flow<List<MedicationRequestEntity>>
    
    // Sync
    @Query("SELECT * FROM medication_requests WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPendingSyncMedications(): List<MedicationRequestEntity>

    @Query("SELECT COUNT(*) FROM medication_requests WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    fun getPendingSyncCount(): Flow<Int>

    @Query("UPDATE medication_requests SET syncStatus = 'PENDING' WHERE syncStatus = 'FAILED' AND isDeleted = 0")
    suspend fun resetFailedSyncStatus()
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(medication: MedicationRequestEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(medications: List<MedicationRequestEntity>)
    
    @Update
    suspend fun update(medication: MedicationRequestEntity)
    
    @Query("UPDATE medication_requests SET syncStatus = :status, serverVersion = :version, lastSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, version: Long, syncedAt: java.time.LocalDateTime)
    
    @Query("UPDATE medication_requests SET isDeleted = 1, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: java.time.LocalDateTime)

    // ========== DASHBOARD QUERIES ==========

    /**
     * Get pending medications (orders waiting for action)
     */
    @Query("SELECT * FROM medication_requests WHERE status IN ('DRAFT', 'ACTIVE') AND isSigned = 0 AND isDeleted = 0")
    suspend fun getPendingMedications(): List<MedicationRequestEntity>

    /**
     * Count pending medications
     */
    @Query("SELECT COUNT(*) FROM medication_requests WHERE status IN ('DRAFT', 'ACTIVE') AND isSigned = 0 AND isDeleted = 0")
    suspend fun countPendingMedications(): Int

    /**
     * Get medication by ID
     */
    @Query("SELECT * FROM medication_requests WHERE id = :id AND isDeleted = 0")
    suspend fun getMedicationById(id: String): MedicationRequestEntity?

    // ========== TRANSMISSION LOCK METHODS ==========

    /**
     * Lock all medications for an encounter after transmission
     */
    @Query("""
        UPDATE medication_requests
        SET transmissionStatus = 'TRANSMITTED',
            isEditable = 0,
            lastModified = :now
        WHERE encounterId = :encounterId
    """)
    suspend fun lockByEncounter(encounterId: String, now: java.time.LocalDateTime)

    /**
     * Unlock all medications for an encounter (admin action)
     */
    @Query("""
        UPDATE medication_requests
        SET transmissionStatus = 'UNLOCKED',
            isEditable = 1,
            lastModified = :now
        WHERE encounterId = :encounterId
    """)
    suspend fun unlockByEncounter(encounterId: String, now: java.time.LocalDateTime)

    /**
     * Update transmission status for a single medication
     */
    @Query("""
        UPDATE medication_requests
        SET transmissionStatus = :status,
            transmittedAt = :transmittedAt,
            isEditable = :isEditable
        WHERE id = :id
    """)
    suspend fun updateTransmissionStatus(
        id: String,
        status: String,
        transmittedAt: java.time.LocalDateTime?,
        isEditable: Boolean
    )
}
