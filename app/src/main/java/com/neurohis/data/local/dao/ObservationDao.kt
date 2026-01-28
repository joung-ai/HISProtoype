package com.neurohis.data.local.dao

import androidx.room.*
import com.neurohis.data.local.entity.ObservationEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Observation (Vitals/Labs) operations
 */
@Dao
interface ObservationDao {
    
    @Query("SELECT * FROM observations WHERE patientId = :patientId AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    fun getObservationsByPatient(patientId: String): Flow<List<ObservationEntity>>
    
    @Query("SELECT * FROM observations WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    fun getObservationsByEncounter(encounterId: String): Flow<List<ObservationEntity>>

    @Query("SELECT * FROM observations WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    suspend fun getObservationsForEncounterList(encounterId: String): List<ObservationEntity>
    
    @Query("SELECT * FROM observations WHERE patientId = :patientId AND category = 'VITAL_SIGNS' AND isDeleted = 0 ORDER BY effectiveDateTime DESC LIMIT :limit")
    fun getLatestVitals(patientId: String, limit: Int = 10): Flow<List<ObservationEntity>>
    
    @Query("SELECT * FROM observations WHERE patientId = :patientId AND code = :code AND isDeleted = 0 ORDER BY effectiveDateTime DESC LIMIT :limit")
    fun getObservationsByCode(patientId: String, code: String, limit: Int = 50): Flow<List<ObservationEntity>>
    
    @Query("SELECT * FROM observations WHERE patientId = :patientId AND category = 'LABORATORY' AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    fun getLabResults(patientId: String): Flow<List<ObservationEntity>>
    
    // Sync
    @Query("SELECT * FROM observations WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPendingSyncObservations(): List<ObservationEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(observation: ObservationEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(observations: List<ObservationEntity>)
    
    @Update
    suspend fun update(observation: ObservationEntity)
    
    @Query("UPDATE observations SET syncStatus = :status, serverVersion = :version, lastSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, version: Long, syncedAt: java.time.LocalDateTime)
    
    @Query("UPDATE observations SET isDeleted = 1, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: java.time.LocalDateTime)
}
