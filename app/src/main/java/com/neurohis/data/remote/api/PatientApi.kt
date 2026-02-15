package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Patient Management API endpoints
 */
interface PatientApi {

    @POST("patients")
    suspend fun createPatient(
        @Body request: PatientCreateRequest
    ): Response<ApiResponse<PatientCreateResponse>>

    @PUT("patients/{mrn}")
    suspend fun updatePatient(
        @Path("mrn") mrn: String,
        @Body request: PatientUpdateRequest
    ): Response<ApiResponse<PatientUpdateResponse>>

    @GET("patients/{mrn}")
    suspend fun getPatientDetails(
        @Path("mrn") mrn: String
    ): Response<ApiResponse<PatientDetailsResponse>>

    @POST("patients/search")
    suspend fun searchPatients(
        @Body request: PatientSearchRequest
    ): Response<ApiResponse<PatientSearchResponse>>
}
