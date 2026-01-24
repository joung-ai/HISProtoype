package com.neurohis.philhealth.konsulta

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * FPERecordDao: Room DAO for Konsulta FPE records.
 */
@Dao
interface FPERecordDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: FPERecord): Long
    
    @Update
    suspend fun update(record: FPERecord)
    
    @Delete
    suspend fun delete(record: FPERecord)
    
    @Query("SELECT * FROM fpe_records WHERE id = :id")
    suspend fun getById(id: Long): FPERecord?
    
    @Query("SELECT * FROM fpe_records WHERE patientId = :patientId ORDER BY encounterDate DESC LIMIT 1")
    suspend fun getLatestForPatient(patientId: String): FPERecord?
    
    @Query("SELECT * FROM fpe_records WHERE patientId = :patientId")
    fun observeForPatient(patientId: String): Flow<List<FPERecord>>
    
    /**
     * Get records for a specific date (for daily batch export).
     */
    @Query("SELECT * FROM fpe_records WHERE encounterDate = :date AND status = 'COMPLETE'")
    suspend fun getByDate(date: LocalDate): List<FPERecord>
    
    /**
     * Get all pending sync records.
     */
    @Query("SELECT * FROM fpe_records WHERE status IN ('COMPLETE', 'PENDING_SYNC', 'FAILED')")
    suspend fun getPendingSync(): List<FPERecord>
    
    /**
     * Mark records as synced.
     */
    @Query("""
        UPDATE fpe_records 
        SET status = 'SYNCED', 
            syncedAt = :syncedAt, 
            batchId = :batchId 
        WHERE id IN (:ids)
    """)
    suspend fun markSynced(ids: List<Long>, syncedAt: String, batchId: String)
    
    /**
     * Check if patient has existing FPE in current year.
     */
    @Query("""
        SELECT COUNT(*) > 0 FROM fpe_records 
        WHERE patientId = :patientId 
        AND strftime('%Y', encounterDate) = :year
        AND status = 'SYNCED'
    """)
    suspend fun hasValidFPE(patientId: String, year: String): Boolean
    
    /**
     * Get count of pending records.
     */
    @Query("SELECT COUNT(*) FROM fpe_records WHERE status IN ('COMPLETE', 'PENDING_SYNC')")
    fun observePendingCount(): Flow<Int>
}
