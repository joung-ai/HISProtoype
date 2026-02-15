package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Observations (Vitals) API endpoints
 */
interface ObservationApi {

    @POST("observations")
    suspend fun submitObservations(
        @Body request: ObservationBatchRequest
    ): Response<ApiResponse<ObservationBatchResponse>>

    @POST("observations/critical")
    suspend fun submitCriticalVitalAlert(
        @Body request: CriticalVitalAlertRequest
    ): Response<ApiResponse<CriticalVitalAlertResponse>>
}
