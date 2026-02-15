package com.neurohis.philhealth.pndf

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

/**
 * Hospital Formulary Entity
 *
 * Each hospital maintains their own formulary which is a subset (or superset)
 * of the national PNDF. This allows:
 *
 * 1. Hospital-specific drug availability
 * 2. Non-PNDF drugs (marked as non-reimbursable)
 * 3. Hospital-specific pricing and stock levels
 * 4. Department/ward restrictions
 *
 * Relationship:
 * - If pndfCode is set → Links to national PNDF (reimbursable)
 * - If pndfCode is null → Hospital-only drug (non-reimbursable)
 */
@Entity(
    tableName = "hospital_formulary",
    indices = [
        Index(value = ["facilityId"]),
        Index(value = ["pndfCode"]),
        Index(value = ["genericName"]),
        Index(value = ["isActive"]),
        Index(value = ["searchTerms"])
    ]
)
data class HospitalFormularyItem(
    @PrimaryKey
    val id: String,  // UUID

    // Facility identification
    val facilityId: String,  // Hospital/clinic ID
    val facilityName: String,

    // Link to national PNDF (null if hospital-only drug)
    val pndfCode: String? = null,

    // Drug identification
    val drugCode: String,  // Hospital's internal code (e.g., "MED-001")
    val genericName: String,
    val brandName: String? = null,  // Preferred brand at this hospital
    val strength: String,  // "500mg", "250mg/5ml"
    val form: String,  // "tablet", "capsule", "vial", "syrup"
    val route: String,  // "oral", "IV", "IM", "topical"

    // Classification
    val therapeuticCategory: String,
    val therapeuticSubcategory: String? = null,
    val atcCode: String? = null,

    // Reimbursement
    val isPNDFListed: Boolean,  // PhilHealth reimbursable
    val maxReimbursablePrice: Double? = null,  // From PNDF
    val hospitalPrice: Double,  // What the hospital charges
    val acquisitionCost: Double? = null,  // Hospital's purchase price

    // Stock management
    val isActive: Boolean = true,
    val isInStock: Boolean = true,
    val parLevel: Int? = null,  // Minimum stock level
    val currentStock: Int? = null,

    // Restrictions
    val requiresSpecialAuth: Boolean = false,
    val isControlled: Boolean = false,  // S2/S3 controlled
    val restrictedToDepartments: String? = null,  // JSON array of dept codes, null = all
    val prescribingNotes: String? = null,  // Special instructions

    // Supplier info
    val preferredSupplier: String? = null,
    val alternateSuppliers: String? = null,  // JSON array

    // Search optimization
    val searchTerms: String,  // Lowercase concat for search

    // Sync metadata
    val lastUpdated: LocalDateTime = LocalDateTime.now(),
    val syncStatus: String = "PENDING",
    val serverVersion: Long = 0
)

/**
 * Formulary Search Result
 */
data class FormularySearchResult(
    val item: HospitalFormularyItem,
    val matchType: FormularyMatchType,
    val isPNDFReimbursable: Boolean,
    val displayName: String,
    val priceDisplay: String,
    val stockStatus: StockStatus,
    val warnings: List<String> = emptyList()
)

enum class FormularyMatchType {
    EXACT_GENERIC,       // Exact generic name match
    EXACT_BRAND,         // Exact brand name match
    PARTIAL_MATCH,       // Partial/fuzzy match
    DRUG_CODE,           // Matched by hospital drug code
    THERAPEUTIC_CLASS    // Matched by category search
}

enum class StockStatus {
    IN_STOCK,
    LOW_STOCK,
    OUT_OF_STOCK,
    UNKNOWN
}

/**
 * Hospital Formulary Configuration
 *
 * Stores hospital-wide formulary settings
 */
@Entity(tableName = "formulary_config")
data class FormularyConfig(
    @PrimaryKey
    val facilityId: String,

    val facilityName: String,
    val formularyVersion: String,  // e.g., "2024-Q1"
    val lastSyncedAt: LocalDateTime? = null,
    val totalDrugs: Int = 0,
    val activeDrugs: Int = 0,
    val pndfDrugs: Int = 0,  // Count of PNDF-linked drugs
    val nonPndfDrugs: Int = 0,  // Count of hospital-only drugs

    // Settings
    val allowNonFormularyPrescribing: Boolean = false,
    val requireJustificationForNonPNDF: Boolean = true,
    val showPricesOnSearch: Boolean = true,
    val showStockLevels: Boolean = true,

    // Sync
    val syncStatus: String = "PENDING",
    val serverFormularyUrl: String? = null  // API endpoint for updates
)

// ==================== DAO ====================

@Dao
interface HospitalFormularyDao {

    // ========== INSERT/UPDATE ==========

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HospitalFormularyItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HospitalFormularyItem>)

    @Update
    suspend fun update(item: HospitalFormularyItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: FormularyConfig)

    // ========== SEARCH ==========

    /**
     * Search formulary by generic name
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND genericName LIKE :query
        ORDER BY isPNDFListed DESC, isInStock DESC, genericName ASC
        LIMIT 30
    """)
    suspend fun searchByGeneric(facilityId: String, query: String): List<HospitalFormularyItem>

    /**
     * Search formulary by brand name
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND brandName LIKE :query
        ORDER BY isPNDFListed DESC, isInStock DESC, brandName ASC
        LIMIT 30
    """)
    suspend fun searchByBrand(facilityId: String, query: String): List<HospitalFormularyItem>

    /**
     * Full search across all fields
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND searchTerms LIKE :query
        ORDER BY isPNDFListed DESC, isInStock DESC, genericName ASC
        LIMIT 50
    """)
    suspend fun searchAll(facilityId: String, query: String): List<HospitalFormularyItem>

    /**
     * Search by drug code
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND drugCode = :code
    """)
    suspend fun getByDrugCode(facilityId: String, code: String): HospitalFormularyItem?

    /**
     * Get by PNDF code (to check if hospital stocks a PNDF drug)
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND pndfCode = :pndfCode
        AND isActive = 1
    """)
    suspend fun getByPndfCode(facilityId: String, pndfCode: String): HospitalFormularyItem?

    // ========== CATEGORY QUERIES ==========

    /**
     * Get drugs by therapeutic category
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND therapeuticCategory = :category
        ORDER BY isPNDFListed DESC, genericName ASC
    """)
    suspend fun getByCategory(facilityId: String, category: String): List<HospitalFormularyItem>

    /**
     * Get all categories for this facility
     */
    @Query("""
        SELECT DISTINCT therapeuticCategory
        FROM hospital_formulary
        WHERE facilityId = :facilityId AND isActive = 1
        ORDER BY therapeuticCategory
    """)
    suspend fun getCategories(facilityId: String): List<String>

    // ========== STOCK QUERIES ==========

    /**
     * Get low stock items
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND currentStock IS NOT NULL
        AND parLevel IS NOT NULL
        AND currentStock <= parLevel
        ORDER BY currentStock ASC
    """)
    suspend fun getLowStockItems(facilityId: String): List<HospitalFormularyItem>

    /**
     * Get out of stock items
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND isInStock = 0
        ORDER BY genericName
    """)
    suspend fun getOutOfStockItems(facilityId: String): List<HospitalFormularyItem>

    /**
     * Update stock status
     */
    @Query("""
        UPDATE hospital_formulary
        SET isInStock = :inStock, currentStock = :quantity, lastUpdated = :now
        WHERE id = :itemId
    """)
    suspend fun updateStock(itemId: String, inStock: Boolean, quantity: Int?, now: LocalDateTime)

    // ========== PNDF QUERIES ==========

    /**
     * Get all PNDF-listed drugs at this facility
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND isPNDFListed = 1
        ORDER BY genericName
    """)
    suspend fun getPNDFDrugs(facilityId: String): List<HospitalFormularyItem>

    /**
     * Get non-PNDF drugs (hospital-only)
     */
    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId
        AND isActive = 1
        AND isPNDFListed = 0
        ORDER BY genericName
    """)
    suspend fun getNonPNDFDrugs(facilityId: String): List<HospitalFormularyItem>

    // ========== CONFIG ==========

    @Query("SELECT * FROM formulary_config WHERE facilityId = :facilityId")
    suspend fun getConfig(facilityId: String): FormularyConfig?

    @Query("SELECT * FROM formulary_config WHERE facilityId = :facilityId")
    fun observeConfig(facilityId: String): Flow<FormularyConfig?>

    // ========== COUNTS ==========

    @Query("SELECT COUNT(*) FROM hospital_formulary WHERE facilityId = :facilityId AND isActive = 1")
    suspend fun getActiveCount(facilityId: String): Int

    @Query("SELECT COUNT(*) FROM hospital_formulary WHERE facilityId = :facilityId AND isActive = 1 AND isPNDFListed = 1")
    suspend fun getPNDFCount(facilityId: String): Int

    @Query("SELECT COUNT(*) FROM hospital_formulary WHERE facilityId = :facilityId AND isActive = 1")
    fun observeActiveCount(facilityId: String): Flow<Int>

    // ========== SYNC ==========

    @Query("""
        SELECT * FROM hospital_formulary
        WHERE facilityId = :facilityId AND syncStatus = 'PENDING'
    """)
    suspend fun getPendingSync(facilityId: String): List<HospitalFormularyItem>

    @Query("""
        UPDATE hospital_formulary
        SET syncStatus = :status, serverVersion = :version, lastUpdated = :now
        WHERE id = :id
    """)
    suspend fun updateSyncStatus(id: String, status: String, version: Long, now: LocalDateTime)

    // ========== DELETE ==========

    @Query("DELETE FROM hospital_formulary WHERE facilityId = :facilityId")
    suspend fun deleteAllForFacility(facilityId: String)

    @Query("UPDATE hospital_formulary SET isActive = 0, lastUpdated = :now WHERE id = :id")
    suspend fun deactivate(id: String, now: LocalDateTime)
}
