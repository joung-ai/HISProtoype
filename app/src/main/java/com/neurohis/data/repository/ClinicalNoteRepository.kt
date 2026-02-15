package com.neurohis.data.repository

import com.neurohis.ai.MappedContent
import com.neurohis.data.local.dao.ClinicalNoteDao
import com.neurohis.data.local.entity.ClinicalNoteEntity
import com.neurohis.data.local.entity.ObservationEntity
import com.neurohis.data.local.dao.ObservationDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import java.util.UUID

@Singleton
class ClinicalNoteRepository @Inject constructor(
    private val clinicalNoteDao: ClinicalNoteDao,
    private val observationDao: ObservationDao
) {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Save or update a clinical note and its mapped data.
     * This is called by the auto-save mechanism.
     */
    suspend fun saveNote(
        encounterId: String,
        patientId: String,
        rawText: String,
        mappedContent: MappedContent,
        authorId: String,
        authorName: String = "",
        authorRole: String? = null
    ) = withContext(Dispatchers.IO) {
        val now = LocalDateTime.now()

        // 1. Save the main note entity
        val noteId = "NOTE-$encounterId" // One active note per encounter for simplicity

        // Build structured data JSON from mapped content
        val structuredData = buildMap {
            mappedContent.section?.let { put("section", it.name) }
            if (mappedContent.extractedIcdCodes.isNotEmpty()) {
                put("icdCodes", mappedContent.extractedIcdCodes.joinToString(","))
            }
        }

        val noteEntity = ClinicalNoteEntity(
            id = noteId,
            encounterId = encounterId,
            patientId = patientId,
            noteType = mappedContent.getBestSection()?.name ?: "PROGRESS_NOTE",
            title = null,
            textContent = rawText,
            structuredDataJson = try { json.encodeToString(structuredData) } catch (e: Exception) { "{}" },
            status = "DRAFT",
            authorId = authorId,
            authorName = authorName,
            authorRole = authorRole,
            createdAt = now,
            updatedAt = now,
            lastModified = now
        )

        clinicalNoteDao.insert(noteEntity)

        // 2. If vitals were extracted, save them as observations
        if (mappedContent.extractedVitals.isNotEmpty()) {
            val observations = mappedContent.extractedVitals.map { (type, vital) ->
                ObservationEntity(
                    id = UUID.randomUUID().toString(),
                    patientId = patientId,
                    encounterId = encounterId,
                    status = "PRELIMINARY",
                    category = "VITAL_SIGNS",
                    code = type.loincCode,
                    codeDisplay = type.displayName,
                    valueType = "QUANTITY",
                    valueNumber = vital.numericValue,
                    valueString = vital.value,
                    valueBoolean = null,
                    valueUnit = type.unit,
                    referenceRangeLow = null,
                    referenceRangeHigh = null,
                    interpretation = null,
                    effectiveDateTime = now,
                    issuedDateTime = now,
                    performerId = authorId,
                    performerName = null,
                    note = "Extracted from handwritten note"
                )
            }
            observationDao.insertAll(observations)
        }
    }

    suspend fun getNoteForEncounter(encounterId: String): ClinicalNoteEntity? {
        val noteId = "NOTE-$encounterId"
        return clinicalNoteDao.getNoteById(noteId)
    }

    /**
     * Sign and lock a note.
     */
    suspend fun signNote(
        encounterId: String,
        authorId: String,
        authorName: String,
        authorRole: String,
        signatureType: String = "BIOMETRIC",
        signatureId: String = UUID.randomUUID().toString(),
        signatureHash: String = "",
        signatureData: String = ""
    ) {
        val noteId = "NOTE-$encounterId"
        val now = LocalDateTime.now()

        clinicalNoteDao.signNote(
            noteId = noteId,
            signedBy = authorId,
            signerName = authorName,
            signerRole = authorRole,
            signatureType = signatureType,
            signatureId = signatureId,
            signatureHash = signatureHash,
            signatureData = signatureData,
            signedAt = now
        )
    }
}
