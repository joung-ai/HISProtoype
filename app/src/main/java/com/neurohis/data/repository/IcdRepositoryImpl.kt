package com.neurohis.data.repository

import com.neurohis.data.remote.Icd10Api
import com.neurohis.philhealth.ref.Icd10Code
import javax.inject.Inject

class IcdRepositoryImpl @Inject constructor(
    private val api: Icd10Api
) : IcdRepository {
    override suspend fun search(query: String): List<Icd10Code> {
        return try {
             api.searchDetails(query)
        } catch (e: Exception) {
             e.printStackTrace()
             emptyList()
        }
    }
}
