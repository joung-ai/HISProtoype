package com.neurohis.data.local.dao

import androidx.room.*
import com.neurohis.data.local.entity.EncounterEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Encounter operations
 */
@Dao
interface EncounterDao {
    
    @Query("SELECT * FROM encounters WHERE isDeleted = 0 ORDER BY startDateTime DESC")
    fun getAllEncounters(): Flow<List<EncounterEntity>>
    
    @Query("SELECT * FROM encounters WHERE id = :id AND isDeleted = 0")
    suspend fun getEncounterById(id: String): EncounterEntity?
    
    @Query("SELECT * FROM encounters WHERE patientId = :patientId AND isDeleted = 0 ORDER BY startDateTime DESC")
    fun getEncountersByPatient(patientId: String): Flow<List<EncounterEntity>>
    
    @Query("SELECT * FROM encounters WHERE patientId = :patientId AND status = 'IN_PROGRESS' AND isDeleted = 0")
    suspend fun getActiveEncounter(patientId: String): EncounterEntity?
    
    @Query("SELECT * FROM encounters WHERE status IN ('ARRIVED', 'TRIAGED', 'IN_PROGRESS') AND isDeleted = 0 ORDER BY startDateTime")
    fun getActiveEncountersFlow(): Flow<List<EncounterEntity>>
    
    @Query("SELECT * FROM encounters WHERE encounterClass = :encounterClass AND status IN ('ARRIVED', 'TRIAGED', 'IN_PROGRESS') AND isDeleted = 0")
    fun getActiveEncountersByClass(encounterClass: String): Flow<List<EncounterEntity>>
    
    // Sync
    @Query("SELECT * FROM encounters WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPendingSyncEncounters(): List<EncounterEntity>

    @Query("SELECT COUNT(*) FROM encounters WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    fun getPendingSyncCount(): Flow<Int>

    @Query("UPDATE encounters SET syncStatus = 'PENDING' WHERE syncStatus = 'FAILED' AND isDeleted = 0")
    suspend fun resetFailedSyncStatus()
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(encounter: EncounterEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(encounters: List<EncounterEntity>)
    
    @Update
    suspend fun update(encounter: EncounterEntity)
    
    @Query("UPDATE encounters SET syncStatus = :status, serverVersion = :version, lastSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, version: Long, syncedAt: java.time.LocalDateTime)
    
    @Query("UPDATE encounters SET isDeleted = 1, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: java.time.LocalDateTime)

    // ========== ADDITIONAL QUERIES FOR VITALS & TRIAGE ==========

    /**
     * Get active encounters as a list (not Flow) for one-time queries
     */
    @Query("SELECT * FROM encounters WHERE status IN ('ARRIVED', 'TRIAGED', 'IN_PROGRESS') AND isDeleted = 0 ORDER BY startDateTime")
    suspend fun getActiveEncountersList(): List<EncounterEntity>

    /**
     * Get encounters by specific status
     */
    @Query("SELECT * FROM encounters WHERE status = :status AND isDeleted = 0 ORDER BY startDateTime")
    suspend fun getEncountersByStatus(status: String): List<EncounterEntity>

    /**
     * Get active encounter for a specific patient (for vitals entry)
     */
    @Query("SELECT * FROM encounters WHERE patientId = :patientId AND status IN ('ARRIVED', 'TRIAGED', 'IN_PROGRESS') AND isDeleted = 0 LIMIT 1")
    suspend fun getActiveEncounterForPatient(patientId: String): EncounterEntity?

    /**
     * Update encounter status
     */
    @Query("UPDATE encounters SET status = :status, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, now: java.time.LocalDateTime)

    /**
     * Update triage level
     */
    @Query("UPDATE encounters SET triageLevel = :level, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateTriageLevel(id: String, level: Int, now: java.time.LocalDateTime)

    // ========== TRANSMISSION LOCK METHODS ==========

    /**
     * Update transmission status for an encounter
     */
    @Query("""
        UPDATE encounters
        SET transmissionStatus = :status,
            transmittedAt = :transmittedAt,
            transmittedBy = :transmittedBy,
            isEditable = :isEditable,
            lastModified = :now
        WHERE id = :id
    """)
    suspend fun updateTransmissionStatus(
        id: String,
        status: String,
        transmittedAt: java.time.LocalDateTime?,
        transmittedBy: String?,
        isEditable: Boolean,
        now: java.time.LocalDateTime = java.time.LocalDateTime.now()
    )

    /**
     * Get encounters by transmission status
     */
    @Query("SELECT * FROM encounters WHERE transmissionStatus = :status AND isDeleted = 0")
    suspend fun getEncountersByTransmissionStatus(status: String): List<EncounterEntity>
}
