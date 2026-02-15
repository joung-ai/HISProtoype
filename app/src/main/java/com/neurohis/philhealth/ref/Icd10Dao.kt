package com.neurohis.philhealth.ref

import androidx.room.*

@Dao
interface Icd10Dao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(codes: List<Icd10Code>)

    /**
     * Search ICD-10 codes by code or description.
     */
    @Query("""
        SELECT * FROM icd10_codes 
        WHERE code LIKE :query OR description LIKE :query 
        ORDER BY code ASC 
        LIMIT 50
    """)
    suspend fun search(query: String): List<Icd10Code>

    @Query("SELECT * FROM icd10_codes WHERE code = :code")
    suspend fun getByCode(code: String): Icd10Code?
}
