package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Clinical Notes API endpoints
 */
interface ClinicalNoteApi {

    @POST("notes")
    suspend fun uploadClinicalNote(
        @Body request: ClinicalNoteUploadRequest
    ): Response<ApiResponse<ClinicalNoteUploadResponse>>

    @PUT("notes/{noteId}/sign")
    suspend fun signClinicalNote(
        @Path("noteId") noteId: String,
        @Body request: NoteSignRequest
    ): Response<ApiResponse<NoteSignResponse>>
}
