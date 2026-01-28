package com.neurohis.philhealth.cf4

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * PendingClaimDao: Room DAO for managing offline claim queue.
 */
@Dao
interface PendingClaimDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(claim: PendingClaim): Long
    
    @Update
    suspend fun update(claim: PendingClaim)
    
    @Delete
    suspend fun delete(claim: PendingClaim)
    
    @Query("SELECT * FROM pending_claims WHERE id = :id")
    suspend fun getById(id: Long): PendingClaim?
    
    @Query("SELECT * FROM pending_claims WHERE encounterId = :encounterId")
    suspend fun getByEncounterId(encounterId: String): PendingClaim?
    
    @Query("SELECT * FROM pending_claims WHERE status = :status")
    suspend fun getByStatus(status: ClaimStatus): List<PendingClaim>
    
    @Query("SELECT * FROM pending_claims WHERE status IN ('PENDING_SYNC', 'FAILED')")
    suspend fun getPendingSyncClaims(): List<PendingClaim>
    
    @Query("SELECT * FROM pending_claims ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PendingClaim>>
    
    @Query("SELECT COUNT(*) FROM pending_claims WHERE status = 'PENDING_SYNC'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM pending_claims ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLastInserted(): PendingClaim?
    
    @Query("""
        UPDATE pending_claims 
        SET status = 'SYNCED', 
            syncedAt = :syncedAt, 
            trackingNumber = :trackingNumber 
        WHERE id = :id
    """)
    suspend fun markSynced(id: Long, syncedAt: String, trackingNumber: String)
    
    @Query("""
        UPDATE pending_claims 
        SET status = 'FAILED', 
            errorMessage = :errorMessage 
        WHERE id = :id
    """)
    suspend fun markFailed(id: Long, errorMessage: String?)
    
    @Query("DELETE FROM pending_claims WHERE status = 'SYNCED' AND syncedAt < :before")
    suspend fun deleteOldSynced(before: String)
}
