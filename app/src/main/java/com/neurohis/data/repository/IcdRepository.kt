package com.neurohis.data.repository

import com.neurohis.philhealth.ref.Icd10Code

interface IcdRepository {
    suspend fun search(query: String): List<Icd10Code>
}
