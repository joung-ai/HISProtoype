package com.neurohis.data.local.dao

import androidx.room.*
import com.neurohis.data.local.entity.ServiceRequestEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

/**
 * Data Access Object for Service Request (Orders)
 */
@Dao
interface ServiceRequestDao {
    
    @Query("SELECT * FROM service_requests WHERE patientId = :patientId AND isDeleted = 0 ORDER BY authoredOn DESC")
    fun getOrdersByPatient(patientId: String): Flow<List<ServiceRequestEntity>>
    
    @Query("SELECT * FROM service_requests WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY authoredOn DESC")
    fun getOrdersByEncounter(encounterId: String): Flow<List<ServiceRequestEntity>>
    
    @Query("SELECT * FROM service_requests WHERE id = :id AND isDeleted = 0")
    suspend fun getOrderById(id: String): ServiceRequestEntity?
    
    @Query("SELECT * FROM service_requests WHERE status = 'ACTIVE' AND isDeleted = 0 ORDER BY priority DESC, authoredOn ASC")
    fun getActiveOrders(): Flow<List<ServiceRequestEntity>>
    
    @Query("SELECT * FROM service_requests WHERE status = 'ACTIVE' AND category = :category AND isDeleted = 0 ORDER BY priority DESC, authoredOn ASC")
    fun getActiveOrdersByCategory(category: String): Flow<List<ServiceRequestEntity>>
    
    @Query("SELECT * FROM service_requests WHERE status = 'DRAFT' AND requesterId = :requesterId AND isDeleted = 0")
    fun getDraftOrders(requesterId: String): Flow<List<ServiceRequestEntity>>
    
    @Query("SELECT * FROM service_requests WHERE hasResults = 0 AND status = 'ACTIVE' AND isDeleted = 0 ORDER BY authoredOn")
    fun getPendingResultsOrders(): Flow<List<ServiceRequestEntity>>
    
    // Stats
    @Query("SELECT COUNT(*) FROM service_requests WHERE status = 'ACTIVE' AND priority = 'STAT' AND isDeleted = 0")
    fun getStatOrderCount(): Flow<Int>
    
    // Sync
    @Query("SELECT * FROM service_requests WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPendingSyncOrders(): List<ServiceRequestEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: ServiceRequestEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<ServiceRequestEntity>)
    
    @Update
    suspend fun update(order: ServiceRequestEntity)
    
    @Query("UPDATE service_requests SET status = :status, lastModified = :now, syncStatus = 'PENDING' WHERE id = :orderId")
    suspend fun updateStatus(orderId: String, status: String, now: LocalDateTime)
    
    @Query("UPDATE service_requests SET syncStatus = :status, serverVersion = :version, lastSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, version: Long, syncedAt: LocalDateTime)
    
    @Query("UPDATE service_requests SET isDeleted = 1, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: LocalDateTime)
}

