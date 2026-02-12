package com.neurohis.data.local.dao

import androidx.room.*
import com.neurohis.data.local.entity.PatientEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Patient operations
 */
@Dao
interface PatientDao {
    
    // ==================== QUERIES ====================
    
    @Query("SELECT * FROM patients WHERE isDeleted = 0 ORDER BY familyName, givenName")
    fun getAllPatients(): Flow<List<PatientEntity>>
    
    @Query("SELECT * FROM patients WHERE id = :id AND isDeleted = 0")
    suspend fun getPatientById(id: String): PatientEntity?
    
    @Query("SELECT * FROM patients WHERE id = :id AND isDeleted = 0")
    fun getPatientByIdFlow(id: String): Flow<PatientEntity?>
    
    @Query("SELECT * FROM patients WHERE mrn = :mrn AND isDeleted = 0")
    suspend fun getPatientByMrn(mrn: String): PatientEntity?
    
    @Query("""
        SELECT * FROM patients 
        WHERE isDeleted = 0 
        AND (givenName LIKE '%' || :query || '%' 
             OR familyName LIKE '%' || :query || '%'
             OR mrn LIKE '%' || :query || '%')
        ORDER BY familyName, givenName
        LIMIT :limit
    """)
    fun searchPatients(query: String, limit: Int = 50): Flow<List<PatientEntity>>
    
    // ==================== SYNC QUERIES ====================
    
    @Query("SELECT * FROM patients WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPendingSyncPatients(): List<PatientEntity>
    
    @Query("SELECT * FROM patients WHERE syncStatus = 'CONFLICT'")
    suspend fun getConflictPatients(): List<PatientEntity>
    
    @Query("SELECT COUNT(*) FROM patients WHERE syncStatus = 'PENDING'")
    fun getPendingSyncCount(): Flow<Int>

    @Query("UPDATE patients SET syncStatus = 'PENDING' WHERE syncStatus = 'FAILED' AND isDeleted = 0")
    suspend fun resetFailedSyncStatus()
    
    @Query("SELECT * FROM patients WHERE lastModified > :since AND isDeleted = 0")
    suspend fun getPatientsModifiedSince(since: java.time.LocalDateTime): List<PatientEntity>
    
    // ==================== MUTATIONS ====================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(patient: PatientEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(patients: List<PatientEntity>)
    
    @Update
    suspend fun update(patient: PatientEntity)
    
    @Query("""
        UPDATE patients 
        SET syncStatus = :status, 
            serverVersion = :serverVersion,
            lastSyncedAt = :syncedAt
        WHERE id = :patientId
    """)
    suspend fun updateSyncStatus(
        patientId: String, 
        status: String, 
        serverVersion: Long,
        syncedAt: java.time.LocalDateTime
    )
    
    // Soft delete
    @Query("UPDATE patients SET isDeleted = 1, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: java.time.LocalDateTime)
    
    // Hard delete (only for sync cleanup)
    @Query("DELETE FROM patients WHERE id = :id")
    suspend fun hardDelete(id: String)
    
    @Query("DELETE FROM patients WHERE isDeleted = 1 AND syncStatus = 'SYNCED'")
    suspend fun cleanupDeletedAndSynced()
}
