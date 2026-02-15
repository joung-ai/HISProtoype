package com.neurohis.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import com.neurohis.philhealth.cf4.ClaimData

/**
 * Interface for the NeuroHIS Claims Receiver Backend.
 * Defines the endpoints for submitting and tracking CF4 claims.
 */
interface ClaimsApi {

    /**
     * Submits a new e-Claim to the receiver.
     * The receiver will validate structure and queue for PhilHealth submission.
     */
    @POST("api/v1/claims")
    suspend fun submitClaim(
        @Body claim: ClaimData
    ): Response<ClaimResponse>

    /**
     * Checks the status of a previously submitted claim.
     */
    @GET("api/v1/claims/{claimId}/status")
    suspend fun checkClaimStatus(
        @Path("claimId") claimId: String
    ): Response<StatusResponse>
}

data class ClaimResponse(
    val claimId: String,
    val status: String,
    val receivedAt: String
)

data class StatusResponse(
    val claimId: String,
    val status: String, // QUEUED, SUBMITTED, PAID, DENIED
    val remarks: String?
)
