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
}
