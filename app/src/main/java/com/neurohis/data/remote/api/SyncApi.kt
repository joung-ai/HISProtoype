package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Sync & Data Upload API endpoints
 */
interface SyncApi {

    @POST("sync/packet")
    suspend fun uploadPatientRecordPacket(
        @Body request: PatientRecordPacketRequest
    ): Response<ApiResponse<PatientRecordPacketResponse>>

    @POST("sync/verify")
    suspend fun verifySyncChecksum(
        @Body request: SyncVerifyRequest
    ): Response<ApiResponse<SyncVerifyResponse>>

    @GET("sync/status")
    suspend fun getSyncStatus(
        @Query("deviceId") deviceId: String,
        @Query("since") since: String? = null
    ): Response<ApiResponse<SyncStatusResponse>>
}
