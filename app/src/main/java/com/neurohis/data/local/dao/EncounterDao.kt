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
    fun getActiveEncounters(): Flow<List<EncounterEntity>>
    
    @Query("SELECT * FROM encounters WHERE encounterClass = :encounterClass AND status IN ('ARRIVED', 'TRIAGED', 'IN_PROGRESS') AND isDeleted = 0")
    fun getActiveEncountersByClass(encounterClass: String): Flow<List<EncounterEntity>>
    
    // Sync
    @Query("SELECT * FROM encounters WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPendingSyncEncounters(): List<EncounterEntity>
    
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
}
