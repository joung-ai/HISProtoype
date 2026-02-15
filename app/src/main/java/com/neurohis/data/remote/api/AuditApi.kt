package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Audit Logging API endpoints
 */
interface AuditApi {

    @POST("audit")
    suspend fun uploadAuditLogs(
        @Body request: AuditLogBatchRequest
    ): Response<ApiResponse<AuditLogBatchResponse>>
}
