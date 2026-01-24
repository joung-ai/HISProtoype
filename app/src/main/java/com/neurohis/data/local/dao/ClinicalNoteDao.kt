package com.neurohis.data.local.dao

import androidx.room.*
import com.neurohis.data.local.entity.ClinicalNoteEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Clinical Notes operations
 */
@Dao
interface ClinicalNoteDao {
    
    @Query("SELECT * FROM clinical_notes WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun getNotesByEncounter(encounterId: String): Flow<List<ClinicalNoteEntity>>
    
    @Query("SELECT * FROM clinical_notes WHERE patientId = :patientId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun getNotesByPatient(patientId: String): Flow<List<ClinicalNoteEntity>>
    
    @Query("SELECT * FROM clinical_notes WHERE id = :id AND isDeleted = 0")
    suspend fun getNoteById(id: String): ClinicalNoteEntity?
    
    @Query("SELECT * FROM clinical_notes WHERE encounterId = :encounterId AND noteType = :noteType AND isDeleted = 0 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getNoteByType(encounterId: String, noteType: String): ClinicalNoteEntity?
    
    @Query("SELECT * FROM clinical_notes WHERE status = 'PENDING_SIGNATURE' AND authorId = :authorId AND isDeleted = 0")
    fun getUnsignedNotes(authorId: String): Flow<List<ClinicalNoteEntity>>
    
    @Query("SELECT * FROM clinical_notes WHERE status = 'DRAFT' AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getDraftNotes(): Flow<List<ClinicalNoteEntity>>
    
    // Sync
    @Query("SELECT * FROM clinical_notes WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    suspend fun getPendingSyncNotes(): List<ClinicalNoteEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: ClinicalNoteEntity): Long
    
    @Update
    suspend fun update(note: ClinicalNoteEntity)
    
    @Query("""
        UPDATE clinical_notes 
        SET textContent = :text, 
            inkDataJson = :inkData,
            updatedAt = :now,
            lastModified = :now,
            syncStatus = 'PENDING'
        WHERE id = :noteId
    """)
    suspend fun updateContent(
        noteId: String, 
        text: String, 
        inkData: String, 
        now: java.time.LocalDateTime
    )
    
    @Query("""
        UPDATE clinical_notes 
        SET status = 'SIGNED',
            isSigned = 1,
            signedAt = :signedAt,
            signedBy = :signedBy,
            signatureData = :signature,
            lastModified = :signedAt,
            syncStatus = 'PENDING'
        WHERE id = :noteId
    """)
    suspend fun signNote(
        noteId: String, 
        signedBy: String,
        signedAt: java.time.LocalDateTime,
        signature: String
    )
    
    @Query("UPDATE clinical_notes SET syncStatus = :status, serverVersion = :version, lastSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, version: Long, syncedAt: java.time.LocalDateTime)
    
    @Query("UPDATE clinical_notes SET isDeleted = 1, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: java.time.LocalDateTime)
}
