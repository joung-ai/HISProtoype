package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Billing & Claims API endpoints
 */
interface ClaimApi {

    @POST("claims/philhealth")
    suspend fun submitPhilHealthClaim(
        @Body request: PhilHealthClaimSubmitRequest
    ): Response<ApiResponse<PhilHealthClaimSubmitResponse>>

    @GET("claims/{claimId}/status")
    suspend fun getClaimStatus(
        @Path("claimId") claimId: String
    ): Response<ApiResponse<ClaimStatusResponse>>

    @POST("charges")
    suspend fun submitCharges(
        @Body request: ChargeSubmitRequest
    ): Response<ApiResponse<ChargeSubmitResponse>>
}
