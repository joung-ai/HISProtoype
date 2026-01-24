package com.neurohis.data.local.dao

import androidx.room.*
import com.neurohis.data.local.entity.AuditLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Audit Log operations
 * 
 * NOTE: Audit logs are append-only. No update or delete operations.
 */
@Dao
interface AuditLogDao {
    
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int = 100): Flow<List<AuditLogEntity>>
    
    @Query("SELECT * FROM audit_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    fun getLogsByUser(userId: String, limit: Int = 100): Flow<List<AuditLogEntity>>
    
    @Query("SELECT * FROM audit_logs WHERE entityType = :entityType AND entityId = :entityId ORDER BY timestamp DESC")
    fun getLogsByEntity(entityType: String, entityId: String): Flow<List<AuditLogEntity>>
    
    @Query("SELECT * FROM audit_logs WHERE action = :action ORDER BY timestamp DESC LIMIT :limit")
    fun getLogsByAction(action: String, limit: Int = 100): Flow<List<AuditLogEntity>>
    
    @Query("SELECT * FROM audit_logs WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp DESC")
    fun getLogsByDateRange(start: java.time.LocalDateTime, end: java.time.LocalDateTime): Flow<List<AuditLogEntity>>
    
    // Sync
    @Query("SELECT * FROM audit_logs WHERE syncStatus = 'PENDING' ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getPendingSyncLogs(limit: Int = 500): List<AuditLogEntity>
    
    @Query("SELECT COUNT(*) FROM audit_logs WHERE syncStatus = 'PENDING'")
    fun getPendingSyncCount(): Flow<Int>
    
    @Insert
    suspend fun insert(log: AuditLogEntity): Long
    
    @Insert
    suspend fun insertAll(logs: List<AuditLogEntity>)
    
    @Query("UPDATE audit_logs SET syncStatus = 'SYNCED', syncedAt = :syncedAt WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>, syncedAt: java.time.LocalDateTime)
    
    // Cleanup old synced logs (keep last 30 days locally)
    @Query("""
        DELETE FROM audit_logs 
        WHERE syncStatus = 'SYNCED' 
        AND timestamp < :cutoffDate
    """)
    suspend fun cleanupOldLogs(cutoffDate: java.time.LocalDateTime)
}
