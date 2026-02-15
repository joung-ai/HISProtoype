package com.neurohis.data.remote.api

import com.neurohis.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Reference Data Lookup API endpoints
 */
interface ReferenceDataApi {

    @GET("ref/icd10")
    suspend fun searchIcd10Codes(
        @Query("query") query: String,
        @Query("limit") limit: Int = 10
    ): Response<ApiResponse<Icd10SearchResponse>>

    @GET("ref/pndf")
    suspend fun searchPndfDrugs(
        @Query("query") query: String,
        @Query("limit") limit: Int = 10
    ): Response<ApiResponse<PndfSearchResponse>>

    @GET("ref/rvs")
    suspend fun searchRvsCodes(
        @Query("query") query: String,
        @Query("limit") limit: Int = 10
    ): Response<ApiResponse<RvsSearchResponse>>
}
