package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Medication/Prescription API endpoints
 */
interface MedicationApi {

    @POST("medications")
    suspend fun submitPrescriptions(
        @Body request: PrescriptionSubmitRequest
    ): Response<ApiResponse<PrescriptionSubmitResponse>>

    @PUT("medications/{medicationId}")
    suspend fun updateMedication(
        @Path("medicationId") medicationId: String,
        @Body request: MedicationUpdateRequest
    ): Response<ApiResponse<MedicationUpdateResponse>>
}
