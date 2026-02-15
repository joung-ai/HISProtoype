package com.neurohis.philhealth.pndf

import com.neurohis.security.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Formulary Service
 *
 * Unified drug search that handles:
 * 1. Hospital formulary (what the hospital actually stocks)
 * 2. National PNDF lookup (for reimbursement info)
 * 3. Brand-to-generic conversion
 * 4. Non-formulary drug handling
 *
 * Search Priority:
 * 1. Hospital formulary (in-stock items first)
 * 2. National PNDF (if hospital allows non-formulary prescribing)
 * 3. Show warnings for non-PNDF drugs
 */
@Singleton
class FormularyService @Inject constructor(
    private val hospitalFormularyDao: HospitalFormularyDao,
    private val pndfDrugDao: PNDFDrugDao,
    private val sessionManager: SessionManager
) {
    /**
     * Get current facility ID from session
     */
    private fun getCurrentFacilityId(): String {
        return sessionManager.getFacilityId() ?: "DEFAULT"
    }

    /**
     * Unified drug search
     *
     * Searches both hospital formulary and national PNDF,
     * returning results with appropriate warnings and reimbursement info.
     */
    suspend fun searchDrugs(query: String): List<FormularySearchResult> {
        if (query.length < 2) return emptyList()

        val facilityId = getCurrentFacilityId()
        val searchQuery = "%${query.lowercase()}%"
        val results = mutableListOf<FormularySearchResult>()

        // 1. Search hospital formulary first
        val formularyResults = hospitalFormularyDao.searchAll(facilityId, searchQuery)

        formularyResults.forEach { item ->
            results.add(
                FormularySearchResult(
                    item = item,
                    matchType = determineMatchType(query, item),
                    isPNDFReimbursable = item.isPNDFListed,
                    displayName = formatDrugName(item),
                    priceDisplay = formatPrice(item),
                    stockStatus = getStockStatus(item),
                    warnings = generateWarnings(item)
                )
            )
        }

        // 2. Check if we should search national PNDF for drugs not in hospital formulary
        val config = hospitalFormularyDao.getConfig(facilityId)
        if (config?.allowNonFormularyPrescribing == true || results.isEmpty()) {
            // Search national PNDF for drugs hospital doesn't stock
            val pndfResults = pndfDrugDao.searchAll(searchQuery)

            pndfResults.forEach { pndfDrug ->
                // Check if this PNDF drug is already in results (hospital stocks it)
                val alreadyInResults = results.any { it.item.pndfCode == pndfDrug.pndfCode }

                if (!alreadyInResults) {
                    // Convert PNDF drug to a "virtual" formulary item for display
                    val virtualItem = pndfToFormularyItem(pndfDrug, facilityId)
                    results.add(
                        FormularySearchResult(
                            item = virtualItem,
                            matchType = FormularyMatchType.PARTIAL_MATCH,
                            isPNDFReimbursable = true,
                            displayName = "${pndfDrug.genericName} (PNDF)",
                            priceDisplay = "₱${String.format("%.2f", pndfDrug.maxReimbursablePrice)}*",
                            stockStatus = StockStatus.UNKNOWN,
                            warnings = listOf("Not in hospital formulary - may need to order")
                        )
                    )
                }
            }
        }

        // 3. Sort results: In-stock PNDF first, then in-stock non-PNDF, then out-of-stock
        return results.sortedWith(
            compareByDescending<FormularySearchResult> { it.stockStatus == StockStatus.IN_STOCK }
                .thenByDescending { it.isPNDFReimbursable }
                .thenBy { it.displayName }
        )
    }

    /**
     * Search specifically for PNDF-reimbursable drugs
     */
    suspend fun searchPNDFOnly(query: String): List<FormularySearchResult> {
        val facilityId = getCurrentFacilityId()
        val searchQuery = "%${query.lowercase()}%"

        // Get hospital's PNDF drugs that match
        val formularyResults = hospitalFormularyDao.searchAll(facilityId, searchQuery)
            .filter { it.isPNDFListed }

        return formularyResults.map { item ->
            FormularySearchResult(
                item = item,
                matchType = determineMatchType(query, item),
                isPNDFReimbursable = true,
                displayName = formatDrugName(item),
                priceDisplay = formatPrice(item),
                stockStatus = getStockStatus(item),
                warnings = generateWarnings(item)
            )
        }
    }

    /**
     * Get drug by hospital code
     */
    suspend fun getDrugByCode(drugCode: String): HospitalFormularyItem? {
        return hospitalFormularyDao.getByDrugCode(getCurrentFacilityId(), drugCode)
    }

    /**
     * Check if a PNDF drug is in the hospital formulary
     */
    suspend fun isPNDFDrugInFormulary(pndfCode: String): Boolean {
        return hospitalFormularyDao.getByPndfCode(getCurrentFacilityId(), pndfCode) != null
    }

    /**
     * Get therapeutic categories available at this hospital
     */
    suspend fun getCategories(): List<String> {
        return hospitalFormularyDao.getCategories(getCurrentFacilityId())
    }

    /**
     * Get drugs by category
     */
    suspend fun getDrugsByCategory(category: String): List<HospitalFormularyItem> {
        return hospitalFormularyDao.getByCategory(getCurrentFacilityId(), category)
    }

    /**
     * Get formulary statistics
     */
    suspend fun getFormularyStats(): FormularyStats {
        val facilityId = getCurrentFacilityId()
        val config = hospitalFormularyDao.getConfig(facilityId)
        val activeCount = hospitalFormularyDao.getActiveCount(facilityId)
        val pndfCount = hospitalFormularyDao.getPNDFCount(facilityId)
        val lowStock = hospitalFormularyDao.getLowStockItems(facilityId)
        val outOfStock = hospitalFormularyDao.getOutOfStockItems(facilityId)

        return FormularyStats(
            facilityId = facilityId,
            facilityName = config?.facilityName ?: "Unknown",
            formularyVersion = config?.formularyVersion ?: "Unknown",
            totalActiveDrugs = activeCount,
            pndfDrugs = pndfCount,
            nonPndfDrugs = activeCount - pndfCount,
            lowStockCount = lowStock.size,
            outOfStockCount = outOfStock.size,
            lastSyncedAt = config?.lastSyncedAt
        )
    }

    /**
     * Observe formulary config changes
     */
    fun observeConfig(): Flow<FormularyConfig?> {
        return hospitalFormularyDao.observeConfig(getCurrentFacilityId())
    }

    /**
     * Add a drug to the hospital formulary
     */
    suspend fun addToFormulary(
        genericName: String,
        brandName: String?,
        strength: String,
        form: String,
        route: String,
        therapeuticCategory: String,
        hospitalPrice: Double,
        pndfCode: String? = null
    ): HospitalFormularyItem {
        val facilityId = getCurrentFacilityId()
        val facilityName = hospitalFormularyDao.getConfig(facilityId)?.facilityName ?: "Unknown"

        // If PNDF code provided, get reimbursement info
        val pndfDrug = pndfCode?.let { pndfDrugDao.getByCode(it) }

        val item = HospitalFormularyItem(
            id = UUID.randomUUID().toString(),
            facilityId = facilityId,
            facilityName = facilityName,
            pndfCode = pndfCode,
            drugCode = generateDrugCode(genericName),
            genericName = genericName,
            brandName = brandName,
            strength = strength,
            form = form,
            route = route,
            therapeuticCategory = therapeuticCategory,
            isPNDFListed = pndfDrug != null,
            maxReimbursablePrice = pndfDrug?.maxReimbursablePrice,
            hospitalPrice = hospitalPrice,
            isControlled = pndfDrug?.isControlled ?: false,
            requiresSpecialAuth = pndfDrug?.requiresSpecialAuth ?: false,
            searchTerms = buildSearchTerms(genericName, brandName, therapeuticCategory)
        )

        hospitalFormularyDao.insert(item)
        return item
    }

    /**
     * Import drugs from national PNDF to hospital formulary
     */
    suspend fun importFromPNDF(pndfCodes: List<String>, hospitalPriceMultiplier: Double = 1.2) {
        val facilityId = getCurrentFacilityId()
        val facilityName = hospitalFormularyDao.getConfig(facilityId)?.facilityName ?: "Unknown"

        pndfCodes.forEach { code ->
            val pndfDrug = pndfDrugDao.getByCode(code) ?: return@forEach

            // Check if already in formulary
            if (hospitalFormularyDao.getByPndfCode(facilityId, code) != null) {
                return@forEach
            }

            // Create hospital formulary item from PNDF
            val item = HospitalFormularyItem(
                id = UUID.randomUUID().toString(),
                facilityId = facilityId,
                facilityName = facilityName,
                pndfCode = pndfDrug.pndfCode,
                drugCode = generateDrugCode(pndfDrug.genericName),
                genericName = pndfDrug.genericName,
                brandName = pndfDrug.brandEquivalents.firstOrNull(),
                strength = pndfDrug.strengthForms.firstOrNull() ?: "",
                form = extractForm(pndfDrug.strengthForms.firstOrNull() ?: ""),
                route = pndfDrug.route,
                therapeuticCategory = pndfDrug.therapeuticCategory,
                therapeuticSubcategory = pndfDrug.therapeuticSubcategory,
                atcCode = pndfDrug.atcCode,
                isPNDFListed = true,
                maxReimbursablePrice = pndfDrug.maxReimbursablePrice,
                hospitalPrice = pndfDrug.maxReimbursablePrice * hospitalPriceMultiplier,
                isControlled = pndfDrug.isControlled,
                requiresSpecialAuth = pndfDrug.requiresSpecialAuth,
                searchTerms = buildSearchTerms(
                    pndfDrug.genericName,
                    pndfDrug.brandEquivalents.firstOrNull(),
                    pndfDrug.therapeuticCategory
                )
            )

            hospitalFormularyDao.insert(item)
        }
    }

    // ==================== HELPER METHODS ====================

    private fun determineMatchType(query: String, item: HospitalFormularyItem): FormularyMatchType {
        val lowerQuery = query.lowercase()
        return when {
            item.genericName.lowercase() == lowerQuery -> FormularyMatchType.EXACT_GENERIC
            item.brandName?.lowercase() == lowerQuery -> FormularyMatchType.EXACT_BRAND
            item.drugCode.lowercase() == lowerQuery -> FormularyMatchType.DRUG_CODE
            item.genericName.lowercase().startsWith(lowerQuery) -> FormularyMatchType.EXACT_GENERIC
            else -> FormularyMatchType.PARTIAL_MATCH
        }
    }

    private fun formatDrugName(item: HospitalFormularyItem): String {
        val brand = item.brandName?.let { " ($it)" } ?: ""
        return "${item.genericName}$brand ${item.strength} ${item.form}"
    }

    private fun formatPrice(item: HospitalFormularyItem): String {
        val price = "₱${String.format("%.2f", item.hospitalPrice)}"
        return if (item.isPNDFListed) {
            "$price (PNDF)"
        } else {
            "$price"
        }
    }

    private fun getStockStatus(item: HospitalFormularyItem): StockStatus {
        return when {
            !item.isInStock -> StockStatus.OUT_OF_STOCK
            item.currentStock != null && item.parLevel != null && item.currentStock <= item.parLevel ->
                StockStatus.LOW_STOCK
            item.isInStock -> StockStatus.IN_STOCK
            else -> StockStatus.UNKNOWN
        }
    }

    private fun generateWarnings(item: HospitalFormularyItem): List<String> {
        val warnings = mutableListOf<String>()

        if (!item.isPNDFListed) {
            warnings.add("Not PhilHealth reimbursable")
        }
        if (!item.isInStock) {
            warnings.add("Out of stock")
        }
        if (item.isControlled) {
            warnings.add("Controlled substance")
        }
        if (item.requiresSpecialAuth) {
            warnings.add("Requires authorization")
        }
        if (!item.restrictedToDepartments.isNullOrEmpty()) {
            warnings.add("Department restricted")
        }

        return warnings
    }

    private fun pndfToFormularyItem(pndfDrug: PNDFDrug, facilityId: String): HospitalFormularyItem {
        return HospitalFormularyItem(
            id = "virtual_${pndfDrug.pndfCode}",
            facilityId = facilityId,
            facilityName = "PNDF Reference",
            pndfCode = pndfDrug.pndfCode,
            drugCode = pndfDrug.pndfCode,
            genericName = pndfDrug.genericName,
            brandName = pndfDrug.brandEquivalents.firstOrNull(),
            strength = pndfDrug.strengthForms.firstOrNull() ?: "",
            form = extractForm(pndfDrug.strengthForms.firstOrNull() ?: ""),
            route = pndfDrug.route,
            therapeuticCategory = pndfDrug.therapeuticCategory,
            isPNDFListed = true,
            maxReimbursablePrice = pndfDrug.maxReimbursablePrice,
            hospitalPrice = pndfDrug.maxReimbursablePrice,
            isActive = true,
            isInStock = false,  // Not in hospital stock
            searchTerms = pndfDrug.searchTerms
        )
    }

    private fun generateDrugCode(genericName: String): String {
        val prefix = genericName.take(3).uppercase()
        val timestamp = System.currentTimeMillis().toString().takeLast(6)
        return "MED-$prefix$timestamp"
    }

    private fun buildSearchTerms(generic: String, brand: String?, category: String): String {
        return listOfNotNull(generic, brand, category)
            .joinToString(" ")
            .lowercase()
    }

    private fun extractForm(strengthForm: String): String {
        val forms = listOf("tablet", "capsule", "vial", "ampule", "syrup", "suspension", "cream", "ointment", "drops")
        return forms.firstOrNull { strengthForm.lowercase().contains(it) } ?: "tablet"
    }
}

/**
 * Formulary Statistics
 */
data class FormularyStats(
    val facilityId: String,
    val facilityName: String,
    val formularyVersion: String,
    val totalActiveDrugs: Int,
    val pndfDrugs: Int,
    val nonPndfDrugs: Int,
    val lowStockCount: Int,
    val outOfStockCount: Int,
    val lastSyncedAt: LocalDateTime?
)
