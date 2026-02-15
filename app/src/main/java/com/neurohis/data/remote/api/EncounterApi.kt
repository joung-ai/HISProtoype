package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Encounter Management API endpoints
 */
interface EncounterApi {

    @POST("encounters")
    suspend fun createEncounter(
        @Body request: EncounterCreateRequest
    ): Response<ApiResponse<EncounterCreateResponse>>

    @PUT("encounters/{encounterId}")
    suspend fun updateEncounter(
        @Path("encounterId") encounterId: String,
        @Body request: EncounterUpdateRequest
    ): Response<ApiResponse<EncounterUpdateResponse>>

    @POST("encounters/{encounterId}/close")
    suspend fun closeEncounter(
        @Path("encounterId") encounterId: String,
        @Body request: EncounterCloseRequest
    ): Response<ApiResponse<EncounterCloseResponse>>

    @GET("encounters/{encounterId}")
    suspend fun getEncounterDetails(
        @Path("encounterId") encounterId: String
    ): Response<ApiResponse<EncounterCreateResponse>>
}
