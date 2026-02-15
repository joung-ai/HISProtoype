package com.neurohis.philhealth.ref

import androidx.room.*

@Dao
interface RvsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(codes: List<RvsCode>)

    /**
     * Search RVS codes by code or description.
     */
    @Query("""
        SELECT * FROM rvs_codes 
        WHERE code LIKE :query OR description LIKE :query 
        ORDER BY code ASC 
        LIMIT 50
    """)
    suspend fun search(query: String): List<RvsCode>

    @Query("SELECT * FROM rvs_codes WHERE code = :code")
    suspend fun getByCode(code: String): RvsCode?
}
