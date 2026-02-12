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

    @Query("SELECT * FROM clinical_notes WHERE encounterId = :encounterId AND isDeleted = 0 ORDER BY createdAt DESC")
    suspend fun getNotesForEncounter(encounterId: String): List<ClinicalNoteEntity>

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

    @Query("SELECT COUNT(*) FROM clinical_notes WHERE syncStatus = 'PENDING' AND isDeleted = 0")
    fun getPendingSyncCount(): Flow<Int>

    @Query("UPDATE clinical_notes SET syncStatus = 'PENDING' WHERE syncStatus = 'FAILED' AND isDeleted = 0")
    suspend fun resetFailedSyncStatus()
    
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
            signerName = :signerName,
            signerRole = :signerRole,
            signatureType = :signatureType,
            signatureId = :signatureId,
            signatureHash = :signatureHash,
            signatureData = :signatureData,
            lastModified = :signedAt,
            syncStatus = 'PENDING',
            isEditable = 0
        WHERE id = :noteId
    """)
    suspend fun signNote(
        noteId: String,
        signedBy: String,
        signerName: String,
        signerRole: String,
        signatureType: String,
        signatureId: String,
        signatureHash: String,
        signatureData: String,
        signedAt: java.time.LocalDateTime
    )
    
    @Query("UPDATE clinical_notes SET syncStatus = :status, serverVersion = :version, lastSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, version: Long, syncedAt: java.time.LocalDateTime)
    
    @Query("UPDATE clinical_notes SET isDeleted = 1, lastModified = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: java.time.LocalDateTime)

    // ========== DASHBOARD QUERIES ==========

    /**
     * Get notes by status (for dashboard counts)
     */
    @Query("SELECT * FROM clinical_notes WHERE status = :status AND isDeleted = 0")
    suspend fun getNotesWithStatus(status: String): List<ClinicalNoteEntity>

    /**
     * Count notes by status
     */
    @Query("SELECT COUNT(*) FROM clinical_notes WHERE status = :status AND isDeleted = 0")
    suspend fun countNotesByStatus(status: String): Int

    // ========== TRANSMISSION LOCK METHODS ==========

    /**
     * Lock all notes for an encounter after transmission
     */
    @Query("""
        UPDATE clinical_notes
        SET transmissionStatus = 'TRANSMITTED',
            isEditable = 0,
            lastModified = :now
        WHERE encounterId = :encounterId
    """)
    suspend fun lockByEncounter(encounterId: String, now: java.time.LocalDateTime)

    /**
     * Unlock all notes for an encounter (admin action)
     */
    @Query("""
        UPDATE clinical_notes
        SET transmissionStatus = 'UNLOCKED',
            isEditable = 1,
            lastModified = :now
        WHERE encounterId = :encounterId
    """)
    suspend fun unlockByEncounter(encounterId: String, now: java.time.LocalDateTime)

    /**
     * Update transmission status for a single note
     */
    @Query("""
        UPDATE clinical_notes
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
