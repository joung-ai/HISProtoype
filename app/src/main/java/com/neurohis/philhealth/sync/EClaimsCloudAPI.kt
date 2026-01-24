package com.neurohis.philhealth.sync

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

/**
 * EClaimsCloudAPI: Retrofit interface for PhilHealth eClaims 3.0.
 */
interface EClaimsCloudAPI {

    @Multipart
    @POST("api/v3/claims/upload")
    suspend fun uploadClaim(
        @Header("Authorization") token: String,
        @Header("X-HCI-Code") hciCode: String,
        @Part("metadata") metadata: RequestBody,
        @Part encryptedXml: MultipartBody.Part
    ): Response<ClaimUploadResponse>
    
    @GET("api/v3/claims/{claimId}/status")
    suspend fun getClaimStatus(
        @Header("Authorization") token: String,
        @Path("claimId") claimId: String
    ): Response<ClaimStatusResponse>
    
    @POST("api/v3/auth/token")
    suspend fun authenticate(
        @Body credentials: AuthCredentials
    ): Response<AuthResponse>
}

data class ClaimUploadResponse(
    val success: Boolean,
    val trackingNumber: String?,
    val message: String?
)

data class ClaimStatusResponse(
    val claimId: String,
    val status: String,
    val reimbursementAmount: Double?,
    val remarks: String?
)

data class AuthCredentials(
    val hciCode: String,
    val apiKey: String
)

data class AuthResponse(
    val accessToken: String,
    val expiresIn: Long
)
