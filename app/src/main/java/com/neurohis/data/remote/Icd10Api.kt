package com.neurohis.data.remote

import com.neurohis.philhealth.ref.Icd10Code
import retrofit2.http.GET
import retrofit2.http.Query

interface Icd10Api {
    @GET("search")
    suspend fun searchDetails(@Query("q") query: String): List<Icd10Code>
}
