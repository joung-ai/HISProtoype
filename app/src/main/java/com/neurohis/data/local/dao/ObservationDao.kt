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

    @Query("SELECT COUNT(*) FROM observations WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    fun getPendingSyncCount(): Flow<Int>

    @Query("UPDATE observations SET syncStatus = 'PENDING' WHERE syncStatus = 'FAILED' AND isDeleted = 0")
    suspend fun resetFailedSyncStatus()
    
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

    // ========== ADDITIONAL QUERIES FOR VITALS FLOWSHEET ==========

    /**
     * Get latest observation for an encounter (most recent vital)
     */
    @Query("SELECT * FROM observations WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY effectiveDateTime DESC LIMIT 1")
    suspend fun getLatestForEncounter(encounterId: String): ObservationEntity?

    /**
     * Get latest observation by LOINC code for an encounter
     */
    @Query("SELECT * FROM observations WHERE encounterId = :encounterId AND code = :code AND isDeleted = 0 ORDER BY effectiveDateTime DESC LIMIT 1")
    suspend fun getLatestByCode(encounterId: String, code: String): ObservationEntity?

    /**
     * Get all vitals for an encounter (for flowsheet display)
     */
    @Query("SELECT * FROM observations WHERE encounterId = :encounterId AND category = 'VITAL_SIGNS' AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    suspend fun getVitalsForEncounter(encounterId: String): List<ObservationEntity>

    /**
     * Get observation by ID
     */
    @Query("SELECT * FROM observations WHERE id = :id AND isDeleted = 0")
    suspend fun getObservationById(id: String): ObservationEntity?

    // ========== LABORATORY QUERIES ==========

    /**
     * Get all lab results (category = LABORATORY), reactive Flow
     */
    @Query("SELECT * FROM observations WHERE category = 'LABORATORY' AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    fun getAllLabResults(): Flow<List<ObservationEntity>>

    /**
     * Get lab results for an encounter
     */
    @Query("SELECT * FROM observations WHERE encounterId = :encounterId AND category = 'LABORATORY' AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    fun getLabResultsByEncounter(encounterId: String): Flow<List<ObservationEntity>>

    /**
     * Get lab results by status (PENDING, PRELIMINARY, FINAL)
     */
    @Query("SELECT * FROM observations WHERE category = 'LABORATORY' AND status = :status AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    fun getLabResultsByStatus(status: String): Flow<List<ObservationEntity>>

    /**
     * Get abnormal lab results (interpretation is HIGH, LOW, or CRITICAL)
     */
    @Query("SELECT * FROM observations WHERE category = 'LABORATORY' AND interpretation IN ('HIGH', 'LOW', 'CRITICAL') AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    fun getAbnormalLabResults(): Flow<List<ObservationEntity>>

    // ========== DASHBOARD QUERIES ==========

    /**
     * Get critical observations (interpretation = CRITICAL or HIGH)
     */
    @Query("SELECT * FROM observations WHERE interpretation IN ('CRITICAL', 'HIGH') AND isDeleted = 0 ORDER BY effectiveDateTime DESC")
    suspend fun getCriticalObservations(): List<ObservationEntity>

    /**
     * Count critical observations
     */
    @Query("SELECT COUNT(*) FROM observations WHERE interpretation IN ('CRITICAL', 'HIGH') AND isDeleted = 0")
    suspend fun countCriticalObservations(): Int

    // ========== TRANSMISSION LOCK METHODS ==========

    /**
     * Lock all observations for an encounter after transmission
     */
    @Query("""
        UPDATE observations
        SET transmissionStatus = 'TRANSMITTED',
            isEditable = 0,
            lastModified = :now
        WHERE encounterId = :encounterId
    """)
    suspend fun lockByEncounter(encounterId: String, now: java.time.LocalDateTime)

    /**
     * Unlock all observations for an encounter (admin action)
     */
    @Query("""
        UPDATE observations
        SET transmissionStatus = 'UNLOCKED',
            isEditable = 1,
            lastModified = :now
        WHERE encounterId = :encounterId
    """)
    suspend fun unlockByEncounter(encounterId: String, now: java.time.LocalDateTime)

    /**
     * Update transmission status for a single observation
     */
    @Query("""
        UPDATE observations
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
