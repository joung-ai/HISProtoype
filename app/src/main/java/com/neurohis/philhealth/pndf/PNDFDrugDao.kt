package com.neurohis.philhealth.pndf

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

/**
 * PNDFDrugDao: Room DAO for PNDF drug database operations.
 */
@Dao
interface PNDFDrugDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(drugs: List<PNDFDrug>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(drug: PNDFDrug)

    @Query("SELECT * FROM pndf_drugs WHERE pndfCode = :code")
    suspend fun getByCode(code: String): PNDFDrug?

    /**
     * Search by generic name (primary search).
     */
    @Query("""
        SELECT * FROM pndf_drugs
        WHERE genericName LIKE :query
        ORDER BY isEssentialDrug DESC, genericName ASC
        LIMIT 20
    """)
    suspend fun searchByGeneric(query: String): List<PNDFDrug>

    /**
     * Full-text search using FTS4 virtual table.
     * Uses @RawQuery because FTS table is created via SQL, not as Room entity.
     */
    @RawQuery
    suspend fun searchFtsRaw(query: SupportSQLiteQuery): List<PNDFDrug>

    /**
     * Search across all searchable fields (LIKE-based fallback).
     */
    @Query("""
        SELECT * FROM pndf_drugs
        WHERE searchTerms LIKE :query
        ORDER BY isEssentialDrug DESC, genericName ASC
        LIMIT 30
    """)
    suspend fun searchAll(query: String): List<PNDFDrug>
    
    /**
     * Find drugs where brand equivalents contain the search term.
     * This enables "Augmentin" → "Co-amoxiclav" lookup.
     */
    @Query("""
        SELECT * FROM pndf_drugs 
        WHERE brandEquivalents LIKE :brandQuery
        ORDER BY isEssentialDrug DESC
        LIMIT 10
    """)
    suspend fun searchByBrandEquivalent(brandQuery: String): List<PNDFDrug>
    
    /**
     * Get drugs by therapeutic category.
     */
    @Query("""
        SELECT * FROM pndf_drugs 
        WHERE therapeuticCategory = :category
        ORDER BY genericName ASC
    """)
    suspend fun getByCategory(category: String): List<PNDFDrug>
    
    /**
     * Get all therapeutic categories for filtering UI.
     */
    @Query("SELECT DISTINCT therapeuticCategory FROM pndf_drugs ORDER BY therapeuticCategory")
    suspend fun getAllCategories(): List<String>
    
    /**
     * Get essential drugs only.
     */
    @Query("SELECT * FROM pndf_drugs WHERE isEssentialDrug = 1 ORDER BY genericName")
    suspend fun getEssentialDrugs(): List<PNDFDrug>
    
    /**
     * Count total drugs in formulary (for sync status).
     */
    @Query("SELECT COUNT(*) FROM pndf_drugs")
    suspend fun getCount(): Int
    
    /**
     * Observe drug count for UI.
     */
    @Query("SELECT COUNT(*) FROM pndf_drugs")
    fun observeCount(): Flow<Int>
    
    /**
     * Clear all drugs (for re-import).
     */
    @Query("DELETE FROM pndf_drugs")
    suspend fun deleteAll()
}
